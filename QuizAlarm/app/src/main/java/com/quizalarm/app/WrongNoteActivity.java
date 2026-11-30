package com.quizalarm.app;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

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
    private static final int TYPE_DATE = 0;
    private static final int TYPE_SESSION = 1;
    private static final int TYPE_QUESTION = 2;

    private AppDatabase database;
    private NoteAdapter adapter;
    private RecyclerView noteList;
    private TextView emptyText;
    private final Set<Long> expanded = new HashSet<>();
    private boolean expandFirst = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_wrong_note);
        database = AppDatabase.getInstance(this);
        emptyText = findViewById(R.id.emptyText);
        noteList = findViewById(R.id.noteList);
        noteList.setLayoutManager(new LinearLayoutManager(this));
        adapter = new NoteAdapter();
        noteList.setAdapter(adapter);
        findViewById(R.id.backButton).setOnClickListener(v -> finish());
    }

    @Override
    protected void onResume() {
        super.onResume();
        reload();
    }

    private void reload() {
        List<NoteRecord> records = database.getNoteRecords();
        if (expandFirst && !records.isEmpty()) {
            expanded.add(records.get(0).sessionId);
            expandFirst = false;
        }
        int position = 0;
        int offset = 0;
        RecyclerView.LayoutManager layoutManager = noteList.getLayoutManager();
        if (layoutManager instanceof LinearLayoutManager) {
            LinearLayoutManager linear = (LinearLayoutManager) layoutManager;
            position = linear.findFirstVisibleItemPosition();
            View child = noteList.getChildAt(0);
            offset = child == null ? 0 : child.getTop();
        }
        adapter.submit(buildRows(records));
        emptyText.setVisibility(records.isEmpty() ? View.VISIBLE : View.GONE);
        if (layoutManager instanceof LinearLayoutManager && position > 0) {
            ((LinearLayoutManager) layoutManager).scrollToPositionWithOffset(position, offset);
        }
    }

    private List<Row> buildRows(List<NoteRecord> records) {
        List<Row> rows = new ArrayList<>();
        String previousDate = null;
        for (NoteRecord record : records) {
            String date = dateLabel(record.firedAt);
            if (!date.equals(previousDate)) {
                Row header = new Row();
                header.type = TYPE_DATE;
                header.date = date;
                rows.add(header);
                previousDate = date;
            }
            Row session = new Row();
            session.type = TYPE_SESSION;
            session.record = record;
            rows.add(session);
            if (expanded.contains(record.sessionId)) {
                for (NoteRecord.NoteItem item : record.items) {
                    Row question = new Row();
                    question.type = TYPE_QUESTION;
                    question.record = record;
                    question.item = item;
                    rows.add(question);
                }
            }
        }
        return rows;
    }

    private String dateLabel(long firedAt) {
        if (firedAt <= 0) {
            return "날짜 없음";
        }
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(firedAt);
        return String.format(Locale.KOREA, "%d년 %d월 %d일 (%s)",
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH) + 1,
                calendar.get(Calendar.DAY_OF_MONTH),
                WEEK[calendar.get(Calendar.DAY_OF_WEEK)]);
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
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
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
        String date;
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
            if (viewType == TYPE_DATE) {
                return new DateHolder(inflater.inflate(R.layout.item_note_date, parent, false));
            }
            if (viewType == TYPE_SESSION) {
                return new SessionHolder(inflater.inflate(R.layout.item_note_session, parent, false));
            }
            return new QuestionHolder(inflater.inflate(R.layout.item_note_question, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            Row row = rows.get(position);
            if (holder instanceof DateHolder) {
                ((DateHolder) holder).dateText.setText(row.date);
            } else if (holder instanceof SessionHolder) {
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

    private static class DateHolder extends RecyclerView.ViewHolder {
        final TextView dateText;

        DateHolder(View view) {
            super(view);
            dateText = view.findViewById(R.id.dateText);
        }
    }

    private static class SessionHolder extends RecyclerView.ViewHolder {
        final TextView timeText;
        final TextView metaText;
        final TextView toggleText;

        SessionHolder(View view) {
            super(view);
            timeText = view.findViewById(R.id.timeText);
            metaText = view.findViewById(R.id.metaText);
            toggleText = view.findViewById(R.id.toggleText);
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
