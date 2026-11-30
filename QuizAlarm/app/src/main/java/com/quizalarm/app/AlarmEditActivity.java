package com.quizalarm.app;

import android.content.Intent;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButtonToggleGroup;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class AlarmEditActivity extends AppCompatActivity {
    private static final int[] DAY_IDS = {
            R.id.dayMon, R.id.dayTue, R.id.dayWed, R.id.dayThu, R.id.dayFri, R.id.daySat, R.id.daySun
    };
    private static final int[] DAY_VALUES = {
            Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY,
            Calendar.THURSDAY, Calendar.FRIDAY, Calendar.SATURDAY, Calendar.SUNDAY
    };

    private final ActivityResultLauncher<Intent> ringtoneLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() != RESULT_OK || result.getData() == null) {
                    return;
                }
                Uri uri = readPickedUri(result.getData());
                if (uri != null) {
                    soundUri = uri.toString();
                    renderSound();
                }
            });

    private AppDatabase database;
    private Alarm alarm = new Alarm();
    private String soundUri = "";
    private String domain = Domain.HISTORY;
    private String repeatType = Alarm.DAILY;
    private int hour = 7;
    private int minute = 0;
    private int questionCount = 10;
    private int targetAccuracy = 80;

    private TextView periodText;
    private TextView timeText;
    private TextView soundValue;
    private TextView countValue;
    private TextView accuracyValue;
    private TextView hintText;
    private MaterialButtonToggleGroup domainGroupTop;
    private MaterialButtonToggleGroup domainGroupBottom;
    private MaterialButtonToggleGroup repeatGroup;
    private MaterialButtonToggleGroup dayGroup;
    private boolean domainSync;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_alarm_edit);
        database = AppDatabase.getInstance(this);
        bindViews();
        loadAlarm();
        render();
        wireEvents();
    }

    private void bindViews() {
        periodText = findViewById(R.id.periodText);
        timeText = findViewById(R.id.timeText);
        soundValue = findViewById(R.id.soundValue);
        countValue = findViewById(R.id.countValue);
        accuracyValue = findViewById(R.id.accuracyValue);
        hintText = findViewById(R.id.hintText);
        domainGroupTop = findViewById(R.id.domainGroupTop);
        domainGroupBottom = findViewById(R.id.domainGroupBottom);
        repeatGroup = findViewById(R.id.repeatGroup);
        dayGroup = findViewById(R.id.dayGroup);
    }

    private void loadAlarm() {
        long alarmId = getIntent().getLongExtra(AlarmReceiver.EXTRA_ALARM_ID, -1);
        if (alarmId < 0) {
            alarm = new Alarm();
            soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM).toString();
        } else {
            Alarm loaded = database.getAlarm(alarmId);
            alarm = loaded == null ? new Alarm() : loaded;
            soundUri = alarm.soundUri;
        }
        hour = alarm.hour;
        minute = alarm.minute;
        domain = alarm.domain;
        repeatType = alarm.repeatType;
        questionCount = Math.max(1, Math.min(20, alarm.questionCount));
        targetAccuracy = Math.max(10, Math.min(100, (alarm.targetAccuracy / 10) * 10));
        if (targetAccuracy < 10) {
            targetAccuracy = 10;
        }
    }

    private void render() {
        renderTime();
        renderSound();
        countValue.setText(String.valueOf(questionCount));
        accuracyValue.setText(targetAccuracy + "%");
        SeekBar countSeek = findViewById(R.id.countSeek);
        SeekBar accuracySeek = findViewById(R.id.accuracySeek);
        countSeek.setProgress(questionCount - 1);
        accuracySeek.setProgress(targetAccuracy / 10 - 1);

        domainSync = true;
        domainGroupTop.clearChecked();
        domainGroupBottom.clearChecked();
        if (Domain.TOEIC.equals(domain)) {
            domainGroupTop.check(R.id.domainToeic);
        } else if (Domain.LICENSE.equals(domain)) {
            domainGroupBottom.check(R.id.domainLicense);
        } else if (Domain.ENGINEER.equals(domain)) {
            domainGroupBottom.check(R.id.domainEngineer);
        } else {
            domainGroupTop.check(R.id.domainHistory);
        }
        domainSync = false;
        if (Alarm.ONCE.equals(repeatType)) {
            repeatGroup.check(R.id.repeatOnce);
        } else if (Alarm.DAYS.equals(repeatType)) {
            repeatGroup.check(R.id.repeatDays);
        } else {
            repeatGroup.check(R.id.repeatDaily);
        }
        List<Integer> savedDays = Alarm.parseDays(alarm.repeatDays);
        for (int i = 0; i < DAY_VALUES.length; i++) {
            if (savedDays.contains(DAY_VALUES[i])) {
                dayGroup.check(DAY_IDS[i]);
            }
        }
        dayGroup.setVisibility(Alarm.DAYS.equals(repeatType) ? View.VISIBLE : View.GONE);
        findViewById(R.id.deleteButton).setVisibility(alarm.id >= 0 ? View.VISIBLE : View.GONE);
        updateHint();
    }

    private void wireEvents() {
        findViewById(R.id.backButton).setOnClickListener(v -> finish());
        timeText.setOnClickListener(v -> new android.app.TimePickerDialog(
                this,
                (view, pickedHour, pickedMinute) -> {
                    hour = pickedHour;
                    minute = pickedMinute;
                    renderTime();
                },
                hour,
                minute,
                true).show());
        findViewById(R.id.soundRow).setOnClickListener(v -> pickSound());
        domainGroupTop.addOnButtonCheckedListener(this::onDomainChecked);
        domainGroupBottom.addOnButtonCheckedListener(this::onDomainChecked);
        repeatGroup.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) {
                return;
            }
            if (checkedId == R.id.repeatOnce) {
                repeatType = Alarm.ONCE;
            } else if (checkedId == R.id.repeatDays) {
                repeatType = Alarm.DAYS;
            } else {
                repeatType = Alarm.DAILY;
            }
            dayGroup.setVisibility(Alarm.DAYS.equals(repeatType) ? View.VISIBLE : View.GONE);
        });
        SeekBar countSeek = findViewById(R.id.countSeek);
        countSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                questionCount = progress + 1;
                countValue.setText(String.valueOf(questionCount));
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });
        SeekBar accuracySeek = findViewById(R.id.accuracySeek);
        accuracySeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                targetAccuracy = (progress + 1) * 10;
                accuracyValue.setText(targetAccuracy + "%");
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });
        findViewById(R.id.saveButton).setOnClickListener(v -> save());
        findViewById(R.id.deleteButton).setOnClickListener(v -> confirmDelete());
    }

    private void onDomainChecked(MaterialButtonToggleGroup source, int checkedId, boolean isChecked) {
        if (domainSync) {
            return;
        }
        if (!isChecked) {
            if (domainGroupTop.getCheckedButtonId() == View.NO_ID
                    && domainGroupBottom.getCheckedButtonId() == View.NO_ID) {
                domainSync = true;
                source.check(checkedId);
                domainSync = false;
            }
            return;
        }
        domainSync = true;
        if (source == domainGroupTop) {
            domainGroupBottom.clearChecked();
        } else {
            domainGroupTop.clearChecked();
        }
        domainSync = false;
        if (checkedId == R.id.domainToeic) {
            domain = Domain.TOEIC;
        } else if (checkedId == R.id.domainLicense) {
            domain = Domain.LICENSE;
        } else if (checkedId == R.id.domainEngineer) {
            domain = Domain.ENGINEER;
        } else {
            domain = Domain.HISTORY;
        }
        updateHint();
    }

    private void renderTime() {
        periodText.setText(hour < 12 ? R.string.am_label : R.string.pm_label);
        timeText.setText(String.format(Locale.KOREA, "%02d:%02d", hour, minute));
    }

    private void renderSound() {
        Uri uri = currentSound();
        Ringtone ringtone = RingtoneManager.getRingtone(this, uri);
        soundValue.setText(ringtone == null ? "기본 알람" : ringtone.getTitle(this));
    }

    private Uri currentSound() {
        if (soundUri != null && !soundUri.isEmpty()) {
            return Uri.parse(soundUri);
        }
        Uri fallback = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
        return fallback == null ? Uri.EMPTY : fallback;
    }

    private void pickSound() {
        Intent intent = new Intent(RingtoneManager.ACTION_RINGTONE_PICKER);
        intent.putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM);
        intent.putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true);
        intent.putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false);
        intent.putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, currentSound());
        ringtoneLauncher.launch(intent);
    }

    private Uri readPickedUri(Intent data) {
        if (Build.VERSION.SDK_INT >= 33) {
            return data.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri.class);
        }
        return data.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI);
    }

    private void updateHint() {
        int available = database.countQuestions(domain);
        hintText.setText("이 도메인 연습 문제 " + available + "개. 더 많이 고르면 보유한 문제만 출제됩니다.");
    }

    private void save() {
        List<Integer> days = selectedDays();
        if (Alarm.DAYS.equals(repeatType) && days.isEmpty()) {
            Toast.makeText(this, R.string.pick_day, Toast.LENGTH_SHORT).show();
            return;
        }
        alarm.hour = hour;
        alarm.minute = minute;
        alarm.soundUri = currentSound().toString();
        alarm.domain = domain;
        alarm.questionCount = questionCount;
        alarm.targetAccuracy = targetAccuracy;
        alarm.repeatType = repeatType;
        alarm.repeatDays = Alarm.joinDays(days);
        if (alarm.id < 0) {
            alarm.enabled = true;
            database.insertAlarm(alarm);
        } else {
            database.updateAlarm(alarm);
        }
        int available = database.countQuestions(domain);
        if (questionCount > available) {
            Toast.makeText(this, "보유한 " + available + "문제만 출제됩니다.", Toast.LENGTH_LONG).show();
        }
        if (alarm.enabled && !AlarmScheduler.canScheduleExact(this)) {
            Toast.makeText(this, R.string.exact_alarm_needed, Toast.LENGTH_LONG).show();
            AlarmScheduler.openExactAlarmSettings(this);
        }
        AlarmScheduler.schedule(this, alarm);
        finish();
    }

    private List<Integer> selectedDays() {
        List<Integer> checked = dayGroup.getCheckedButtonIds();
        List<Integer> days = new ArrayList<>();
        for (int i = 0; i < DAY_IDS.length; i++) {
            if (checked.contains(DAY_IDS[i])) {
                days.add(DAY_VALUES[i]);
            }
        }
        return days;
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_title)
                .setMessage(R.string.delete_message)
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    AlarmScheduler.cancel(this, alarm.id);
                    database.deleteAlarm(alarm.id);
                    finish();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
