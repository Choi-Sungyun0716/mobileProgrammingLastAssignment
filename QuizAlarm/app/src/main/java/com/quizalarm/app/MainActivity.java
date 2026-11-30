package com.quizalarm.app;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class MainActivity extends AppCompatActivity {
    private AppDatabase database;
    private AlarmAdapter adapter;
    private TextView emptyText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        database = AppDatabase.getInstance(this);
        emptyText = findViewById(R.id.emptyText);
        RecyclerView list = findViewById(R.id.alarmList);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new AlarmAdapter(new AlarmAdapter.Listener() {
            @Override
            public void onClick(Alarm alarm) {
                openEdit(alarm.id);
            }

            @Override
            public void onToggle(Alarm alarm, boolean enabled) {
                alarm.enabled = enabled;
                database.updateAlarm(alarm);
                if (enabled && !AlarmScheduler.canScheduleExact(MainActivity.this)) {
                    AlarmScheduler.openExactAlarmSettings(MainActivity.this);
                }
                AlarmScheduler.schedule(MainActivity.this, alarm);
                reload();
            }

            @Override
            public void onLongClick(Alarm alarm) {
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle(R.string.fire_now_title)
                        .setMessage(R.string.fire_now_message)
                        .setPositiveButton(R.string.fire_now, (dialog, which) ->
                                AlarmReceiver.startAlarm(MainActivity.this, alarm.id))
                        .setNegativeButton(R.string.cancel, null)
                        .show();
            }
        });
        list.setAdapter(adapter);
        findViewById(R.id.addButton).setOnClickListener(v -> openEdit(-1));
        findViewById(R.id.noteButton).setOnClickListener(v ->
                startActivity(new Intent(this, WrongNoteActivity.class)));
        requestNotificationPermission();
    }

    @Override
    protected void onResume() {
        super.onResume();
        AlarmScheduler.rescheduleAll(this);
        reload();
        QuizSession session = database.getAnyOngoingSession();
        if (session != null && database.getAlarm(session.alarmId) != null) {
            AlarmReceiver.startAlarm(this, session.alarmId);
        }
    }

    private void reload() {
        List<Alarm> alarms = database.getAlarms();
        adapter.submit(alarms);
        emptyText.setVisibility(alarms.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void openEdit(long alarmId) {
        Intent intent = new Intent(this, AlarmEditActivity.class);
        if (alarmId >= 0) {
            intent.putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId);
        }
        startActivity(intent);
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT < 33) {
            return;
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 10);
        }
    }
}
