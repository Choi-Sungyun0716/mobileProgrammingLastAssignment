package com.quizalarm.app;

import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.GridLayout;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class WrongNoteActivity extends AppCompatActivity {
    private static final String[] WEEK = {"", "일", "월", "화", "수", "목", "금", "토"};
    private static final int TYPE_SESSION = 1;
    private static final int TYPE_QUESTION = 2;

    private AppDatabase database;
    private NoteAdapter adapter;
    private RecyclerView noteList;
    private TextView emptyText;
    private TextView headerTitle;
    private TextView monthTitle;
    private GridLayout dayGrid;
    private View calendarScroll;
    private View dayPanel;
    private TextView deleteDayButton;
    private TextView undatedButton;
    private TextView deleteAllButton;
    private final Set<Long> expanded = new HashSet<>();
    private final Calendar month = Calendar.getInstance();
    private Calendar selectedDay;
    private boolean showingDay;
    private boolean undated;
    private boolean expandFirst = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_wrong_note);
        database = AppDatabase.getInstance(this);
        month.set(Calendar.DAY_OF_MONTH, 1);
        month.set(Calendar.HOUR_OF_DAY, 0);
        month.set(Calendar.MINUTE, 0);
        month.set(Calendar.SECOND, 0);
        month.set(Calendar.MILLISECOND, 0);

        headerTitle = findViewById(R.id.headerTitle);
        monthTitle = findViewById(R.id.monthTitle);
        dayGrid = findViewById(R.id.dayGrid);
        calendarScroll = findViewById(R.id.calendarScroll);
        dayPanel = findViewById(R.id.dayPanel);
        deleteDayButton = findViewById(R.id.deleteDayButton);
        undatedButton = findViewById(R.id.undatedButton);
        deleteAllButton = findViewById(R.id.deleteAllButton);
        emptyText = findViewById(R.id.emptyText);
        noteList = findViewById(R.id.noteList);
        noteList.setLayoutManager(new LinearLayoutManager(this));
        adapter = new NoteAdapter();
        noteList.setAdapter(adapter);

        findViewById(R.id.backButton).setOnClickListener(v -> {
            if (showingDay) {
                showCalendar();
            } else {
                finish();
            }
        });
        findViewById(R.id.prevMonth).setOnClickListener(v -> shiftMonth(-1));
        findViewById(R.id.nextMonth).setOnClickListener(v -> shiftMonth(1));
        undatedButton.setOnClickListener(v -> openUndated());
        deleteAllButton.setOnClickListener(v -> confirmDeleteAll());
        deleteDayButton.setOnClickListener(v -> confirmDeleteDay());
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (showingDay) {
                    showCalendar();
                } else {
                    finish();
                }
            }
        });
        showCalendar();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (showingDay) {
            reload();
        } else {
            renderCalendar();
        }
    }

    private void shiftMonth(int amount) {
        month.add(Calendar.MONTH, amount);
        renderCalendar();
    }

    private void showCalendar() {
        showingDay = false;
        headerTitle.setText(R.string.wrong_note);
        dayPanel.setVisibility(View.GONE);
        calendarScroll.setVisibility(View.VISIBLE);
        renderCalendar();
    }

    private void renderCalendar() {
        Set<String> notedDays = database.getNoteDateKeys();
        boolean hasUndated = database.hasUndatedNotes();
        undatedButton.setVisibility(hasUndated ? View.VISIBLE : View.GONE);
        deleteAllButton.setVisibility(notedDays.isEmpty() && !hasUndated ? View.GONE : View.VISIBLE);
        monthTitle.setText(String.format(Locale.KOREA, "%d년 %d월",
                month.get(Calendar.YEAR), month.get(Calendar.MONTH) + 1));

        dayGrid.removeAllViews();
        int index = 0;
        for (int i = 1; i <= 7; i++) {
            TextView label = new TextView(this);
            label.setText(WEEK[i]);
            label.setGravity(Gravity.CENTER);
            label.setTextSize(12);
            label.setTextColor(i == Calendar.SUNDAY ? getColor(R.color.red) : getColor(R.color.muted));
            dayGrid.addView(label, cellParams(index++));
        }

        Calendar cursor = (Calendar) month.clone();
        int leading = cursor.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY;
        int days = cursor.getActualMaximum(Calendar.DAY_OF_MONTH);
        for (int i = 0; i < leading; i++) {
            dayGrid.addView(new View(this), cellParams(index++));
        }
        Calendar today = Calendar.getInstance();
        for (int day = 1; day <= days; day++) {
            cursor.set(Calendar.DAY_OF_MONTH, day);
            String key = dateKey(cursor);
            boolean hasNote = notedDays.contains(key);
            boolean isToday = sameDay(cursor, today);
            TextView cell = new TextView(this);
            cell.setText(String.valueOf(day));
            cell.setGravity(Gravity.CENTER);
            cell.setTextSize(15);
            cell.setTextColor(getColor(hasNote ? R.color.navy : R.color.ink));
            if (hasNote) {
                cell.setTypeface(cell.getTypeface(), android.graphics.Typeface.BOLD);
                cell.setBackground(circle(getColor(R.color.blue_soft), isToday ? getColor(R.color.blue) : 0));
            } else if (isToday) {
                cell.setBackground(circle(0, getColor(R.color.blue)));
            }
            Calendar picked = (Calendar) cursor.clone();
            cell.setOnClickListener(v -> openDay(picked));
            dayGrid.addView(cell, cellParams(index++));
        }
    }

    private GridLayout.LayoutParams cellParams(int index) {
        GridLayout.LayoutParams params = new GridLayout.LayoutParams();
        params.width = 0;
        params.height = dp(44);
        params.columnSpec = GridLayout.spec(index % 7, 1, 1f);
        params.rowSpec = GridLayout.spec(index / 7);
        params.setGravity(Gravity.FILL);
        return params;
    }

    private GradientDrawable circle(int fill, int stroke) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.OVAL);
        drawable.setColor(fill);
        if (stroke != 0) {
            drawable.setStroke(dp(1), stroke);
        }
        return drawable;
    }

    private void openDay(Calendar day) {
        undated = false;
        selectedDay = (Calendar) day.clone();
        selectedDay.set(Calendar.HOUR_OF_DAY, 0);
        selectedDay.set(Calendar.MINUTE, 0);
        selectedDay.set(Calendar.SECOND, 0);
        selectedDay.set(Calendar.MILLISECOND, 0);
        showingDay = true;
        expandFirst = true;
        expanded.clear();
        headerTitle.setText(dateLabel(selectedDay.getTimeInMillis()));
        calendarScroll.setVisibility(View.GONE);
        dayPanel.setVisibility(View.VISIBLE);
        reload();
    }

    private void openUndated() {
        undated = true;
        selectedDay = null;
        showingDay = true;
        expandFirst = true;
        expanded.clear();
        headerTitle.setText("날짜 없는 기록");
        calendarScroll.setVisibility(View.GONE);
        dayPanel.setVisibility(View.VISIBLE);
        reload();
    }

    private void reload() {
        List<NoteRecord> records;
        if (undated) {
            records = database.getNoteRecords(0L, null);
        } else {
            long start = selectedDay.getTimeInMillis();
            Calendar next = (Calendar) selectedDay.clone();
            next.add(Calendar.DAY_OF_MONTH, 1);
            records = database.getNoteRecords(start, next.getTimeInMillis());
        }
        if (expandFirst && !records.isEmpty()) {
            expanded.add(records.get(0).sessionId);
            expandFirst = false;
        }
        adapter.submit(buildRows(records));
        boolean empty = records.isEmpty();
        emptyText.setVisibility(empty ? View.VISIBLE : View.GONE);
        noteList.setVisibility(empty ? View.GONE : View.VISIBLE);
        deleteDayButton.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private List<Row> buildRows(List<NoteRecord> records) {
        List<Row> rows = new ArrayList<>();
        for (NoteRecord record : records) {
            Row session = new Row();
            session.type = TYPE_SESSION;
            session.record = record;
            rows.add(session);
            if (expanded.contains(record.sessionId)) {
                for (NoteRecord.NoteItem item : record.items) {
                    Row question = new Row();
                    question.type = TYPE_QUESTION;
                    question.item = item;
                    rows.add(question);
                }
            }
        }
        return rows;
    }

    private void confirmDeleteSession(NoteRecord record) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.note_delete_session_title)
                .setMessage(R.string.note_delete_session_message)
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    database.deleteNoteSession(record.sessionId);
                    expanded.remove(record.sessionId);
                    reload();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void confirmDeleteDay() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.note_delete_day)
                .setMessage(R.string.note_delete_day_message)
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    if (undated) {
                        database.deleteUndatedNotes();
                    } else {
                        Calendar next = (Calendar) selectedDay.clone();
                        next.add(Calendar.DAY_OF_MONTH, 1);
                        database.deleteNotesBetween(selectedDay.getTimeInMillis(), next.getTimeInMillis());
                    }
                    expanded.clear();
                    showCalendar();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void confirmDeleteAll() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.note_delete_all)
                .setMessage(R.string.note_delete_all_message)
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    database.deleteAllNotes();
                    expanded.clear();
                    renderCalendar();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private String dateLabel(long firedAt) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(firedAt);
        return String.format(Locale.KOREA, "%d년 %d월 %d일 (%s)",
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH) + 1,
                calendar.get(Calendar.DAY_OF_MONTH),
                WEEK[calendar.get(Calendar.DAY_OF_WEEK)]);
    }

    private String dateKey(Calendar calendar) {
        return String.format(Locale.KOREA, "%04d-%02d-%02d",
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH) + 1,
                calendar.get(Calendar.DAY_OF_MONTH));
    }

    private boolean sameDay(Calendar left, Calendar right) {
        return left.get(Calendar.YEAR) == right.get(Calendar.YEAR)
                && left.get(Calendar.MONTH) == right.get(Calendar.MONTH)
                && left.get(Calendar.DAY_OF_MONTH) == right.get(Calendar.DAY_OF_MONTH);
    }

    private String firedTime(long firedAt) {
        if (firedAt <= 0) {
            return "시각 없음";
        }
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(firedAt);
        return String.format(Locale.KOREA, "%02d:%02d",
                calendar.get(Calendar.HOUR_OF_DAY),
                calendar.get(Calendar.MINUTE));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void showDetail(NoteRecord.NoteItem item) {
        Question question = item.question;
        String[] choices = question.choices();
        StringBuilder text = new StringBuilder();
        String prompt = question.prompt == null || question.prompt.isEmpty()
                ? getString(R.string.note_missing)
                : question.prompt;
        text.append(prompt).append("\n\n");
        for (int i = 0; i < choices.length; i++) {
            text.append(i + 1).append(". ").append(choices[i]);
            if (i == question.answerIndex && question.prompt != null && !question.prompt.isEmpty()) {
                text.append("  (정답)");
            }
            text.append('\n');
        }
        text.append("\n틀린 횟수: ").append(item.wrongCount).append('\n');
        if (item.attempts.isEmpty()) {
            text.append("아직 풀지 않았습니다.");
        } else {
            text.append(item.answeredCorrectly ? "최종 결과: 맞춤\n" : "최종 결과: 아직 못 맞춤\n");
            for (NoteRecord.NoteAttempt attempt : item.attempts) {
                String picked = "알 수 없음";
                if (attempt.selectedIndex >= 0 && attempt.selectedIndex < choices.length) {
                    picked = choices[attempt.selectedIndex];
                }
                text.append(attempt.round)
                        .append("라운드: ")
                        .append(picked)
                        .append(attempt.correct ? " · 정답\n" : " · 오답\n");
            }
        }
        TextView body = new TextView(this);
        body.setText(text.toString());
        body.setTextColor(getColor(R.color.ink));
        body.setTextSize(15);
        int pad = dp(20);
        body.setPadding(pad, pad, pad, pad);
        android.widget.ScrollView scroll = new android.widget.ScrollView(this);
        scroll.addView(body);
        new AlertDialog.Builder(this)
                .setTitle(R.string.note_detail)
                .setView(scroll)
                .setPositiveButton(R.string.confirm, null)
                .show();
    }

    private static class Row {
        int type;
        NoteRecord record;
        NoteRecord.NoteItem item;
    }

    private class NoteAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        private final List<Row> rows = new ArrayList<>();

        void submit(List<Row> next) {
            rows.clear();
            rows.addAll(next);
            notifyDataSetChanged();
        }

        @Override
        public int getItemViewType(int position) {
            return rows.get(position).type;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater inflater = LayoutInflater.from(parent.getContext());
            if (viewType == TYPE_SESSION) {
                return new SessionHolder(inflater.inflate(R.layout.item_note_session, parent, false));
            }
            return new QuestionHolder(inflater.inflate(R.layout.item_note_question, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            Row row = rows.get(position);
            if (holder instanceof SessionHolder) {
                bindSession((SessionHolder) holder, row.record);
            } else if (holder instanceof QuestionHolder) {
                bindQuestion((QuestionHolder) holder, row.item);
            }
        }

        @Override
        public int getItemCount() {
            return rows.size();
        }
    }

    private void bindSession(SessionHolder holder, NoteRecord record) {
        holder.timeText.setText(firedTime(record.firedAt));
        String status = QuizSession.PASSED.equals(record.status) ? "알람 해제" : "진행 중";
        holder.metaText.setText(String.format(Locale.KOREA,
                "%s · 설정 %02d:%02d · %d문제 · 틀린 문제 %d · %s",
                Domain.label(this, record.domain),
                record.hour,
                record.minute,
                record.items.size(),
                record.wrongQuestionCount(),
                status));
        boolean open = expanded.contains(record.sessionId);
        holder.toggleText.setText(open ? R.string.hide_questions : R.string.show_questions);
        holder.itemView.setOnClickListener(v -> {
            if (open) {
                expanded.remove(record.sessionId);
            } else {
                expanded.add(record.sessionId);
            }
            reload();
        });
        holder.deleteText.setOnClickListener(v -> confirmDeleteSession(record));
    }

    private void bindQuestion(QuestionHolder holder, NoteRecord.NoteItem item) {
        String prompt = item.question.prompt == null || item.question.prompt.isEmpty()
                ? getString(R.string.note_missing)
                : item.question.prompt;
        holder.promptText.setText(prompt);
        if (item.attempts.isEmpty()) {
            holder.resultText.setText("아직 안 풀음");
            holder.resultText.setTextColor(getColor(R.color.muted));
        } else if (item.wrongCount > 0 && item.answeredCorrectly) {
            holder.resultText.setText(item.wrongCount + "번 틀림 · 최종 맞춤");
            holder.resultText.setTextColor(getColor(R.color.amber));
        } else if (item.wrongCount > 0) {
            holder.resultText.setText(item.wrongCount + "번 틀림");
            holder.resultText.setTextColor(getColor(R.color.red));
        } else {
            holder.resultText.setText("맞춤");
            holder.resultText.setTextColor(getColor(R.color.green));
        }
        holder.itemView.setOnClickListener(v -> showDetail(item));
    }

    private static class SessionHolder extends RecyclerView.ViewHolder {
        final TextView timeText;
        final TextView metaText;
        final TextView toggleText;
        final TextView deleteText;

        SessionHolder(View view) {
            super(view);
            timeText = view.findViewById(R.id.timeText);
            metaText = view.findViewById(R.id.metaText);
            toggleText = view.findViewById(R.id.toggleText);
            deleteText = view.findViewById(R.id.deleteText);
        }
    }

    private static class QuestionHolder extends RecyclerView.ViewHolder {
        final TextView promptText;
        final TextView resultText;

        QuestionHolder(View view) {
            super(view);
            promptText = view.findViewById(R.id.promptText);
            resultText = view.findViewById(R.id.resultText);
        }
    }
}
