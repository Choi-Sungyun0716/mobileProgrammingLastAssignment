package com.quizalarm.app;

import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;

import android.content.res.ColorStateList;

public class QuizActivity extends AppCompatActivity {
    private AppDatabase database;
    private Alarm alarm;
    private QuizSession session;
    private Question currentQuestion;
    private int selectedIndex = -1;

    private TextView domainChip;
    private TextView roundText;
    private ProgressBar roundProgress;
    private TextView questionText;
    private TextView footerText;
    private TextView resultTitle;
    private TextView percentText;
    private TextView targetText;
    private TextView statsText;
    private TextView noteText;
    private MaterialButton actionButton;
    private MaterialButton[] options;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quiz);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        database = AppDatabase.getInstance(this);
        bindViews();
        actionButton.setOnClickListener(v -> onAction());
        for (int i = 0; i < options.length; i++) {
            int index = i;
            options[i].setOnClickListener(v -> {
                selectedIndex = index;
                renderOptions();
            });
        }
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (session != null && QuizSession.PASSED.equals(session.status)) {
                    finish();
                } else {
                    Toast.makeText(QuizActivity.this, R.string.need_accuracy, Toast.LENGTH_SHORT).show();
                }
            }
        });
        loadSession();
    }

    @Override
    protected void onNewIntent(android.content.Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        selectedIndex = -1;
        loadSession();
    }

    private void bindViews() {
        domainChip = findViewById(R.id.domainChip);
        roundText = findViewById(R.id.roundText);
        roundProgress = findViewById(R.id.roundProgress);
        questionText = findViewById(R.id.questionText);
        footerText = findViewById(R.id.footerText);
        resultTitle = findViewById(R.id.resultTitle);
        percentText = findViewById(R.id.percentText);
        targetText = findViewById(R.id.targetText);
        statsText = findViewById(R.id.statsText);
        noteText = findViewById(R.id.noteText);
        actionButton = findViewById(R.id.actionButton);
        options = new MaterialButton[]{
                findViewById(R.id.option0),
                findViewById(R.id.option1),
                findViewById(R.id.option2),
                findViewById(R.id.option3)
        };
    }

    private void loadSession() {
        long alarmId = getIntent().getLongExtra(AlarmReceiver.EXTRA_ALARM_ID, -1);
        alarm = alarmId < 0 ? null : database.getAlarm(alarmId);
        if (alarm == null) {
            finish();
            return;
        }
        session = database.getOngoingSession(alarm.id);
        if (session == null) {
            int available = database.countQuestions(alarm.domain);
            if (available == 0) {
                Toast.makeText(this, R.string.no_questions, Toast.LENGTH_SHORT).show();
                AlarmSoundService.stop(this);
                finish();
                return;
            }
            if (alarm.questionCount > available) {
                Toast.makeText(this, "보유한 " + available + "문제만 출제됩니다.", Toast.LENGTH_LONG).show();
            }
            session = database.createSession(alarm);
        }
        if (session == null) {
            AlarmSoundService.stop(this);
            finish();
            return;
        }
        android.widget.ScrollView scroll = findViewById(R.id.contentScroll);
        if (scroll != null) {
            scroll.scrollTo(0, 0);
        }
        showCurrent();
    }

    private void showCurrent() {
        android.widget.ScrollView scroll = findViewById(R.id.contentScroll);
        if (scroll != null) {
            scroll.scrollTo(0, 0);
        }
        if (QuizSession.PHASE_RESULT.equals(session.phase)) {
            showResult();
        } else {
            showQuestion();
        }
    }

    private void showQuestion() {
        setQuizVisible(true);
        if (session.queueIds.isEmpty() || session.queueIndex >= session.queueIds.size()) {
            showResult();
            return;
        }
        long questionId = session.queueIds.get(session.queueIndex);
        currentQuestion = database.getQuestion(questionId);
        if (currentQuestion == null) {
            return;
        }
        domainChip.setText(Domain.label(this, alarm.domain));
        roundText.setText(session.round + "라운드 · " + (session.queueIndex + 1) + "/" + session.queueIds.size());
        roundProgress.setMax(session.queueIds.size());
        roundProgress.setProgress(session.queueIndex + 1);
        questionText.setText(currentQuestion.prompt);
        String[] choices = currentQuestion.choices();
        for (int i = 0; i < options.length; i++) {
            options[i].setText(choices[i]);
        }
        footerText.setText("맞힌 " + session.correctIds.size() + "문제 · 처음 "
                + session.originalIds.size() + "문제 기준");
        actionButton.setText(R.string.next);
        actionButton.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(this, R.color.blue)));
        renderOptions();
    }

    private void showResult() {
        setQuizVisible(false);
        int percent = session.accuracyPercent();
        boolean passed = QuizSession.PASSED.equals(session.status);
        int wrong = session.originalIds.size() - session.correctIds.size();
        resultTitle.setText(session.round + "라운드 결과");
        percentText.setText(percent + "%");
        percentText.setTextColor(ContextCompat.getColor(this, passed ? R.color.green : R.color.red));
        targetText.setText("목표 " + alarm.targetAccuracy + "%");
        statsText.setText("맞힌 " + session.correctIds.size()
                + "    틀린 " + wrong
                + "    기준 " + session.originalIds.size());
        if (passed) {
            noteText.setText("목표 정답률에 도달했습니다.\n알람이 해제되었습니다.");
            actionButton.setText(R.string.confirm);
            actionButton.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(this, R.color.green)));
        } else {
            noteText.setText("틀린 " + wrong + "문제가 다음 라운드에 나옵니다.\n"
                    + "이미 맞힌 문제는 다시 나오지 않습니다.\n"
                    + "정답률은 처음 " + session.originalIds.size() + "문제를 기준으로 계산합니다.");
            actionButton.setText(R.string.retry_wrong);
            actionButton.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(this, R.color.amber)));
        }
    }

    private void onAction() {
        if (session == null) {
            return;
        }
        if (QuizSession.PASSED.equals(session.status)) {
            finish();
            return;
        }
        if (QuizSession.PHASE_RESULT.equals(session.phase)) {
            session.round += 1;
            session.phase = QuizSession.PHASE_QUIZ;
            session.queueIndex = 0;
            selectedIndex = -1;
            database.updateSession(session);
            showQuestion();
            return;
        }
        submitAnswer();
    }

    private void submitAnswer() {
        if (selectedIndex < 0) {
            Toast.makeText(this, R.string.pick_choice, Toast.LENGTH_SHORT).show();
            return;
        }
        if (currentQuestion == null) {
            return;
        }
        boolean correct = selectedIndex == currentQuestion.answerIndex;
        database.insertAttempt(session.id, session.round, currentQuestion.id, selectedIndex, correct);
        if (correct && !session.correctIds.contains(currentQuestion.id)) {
            session.correctIds.add(currentQuestion.id);
        }
        session.queueIndex++;
        selectedIndex = -1;
        if (session.queueIndex < session.queueIds.size()) {
            database.updateSession(session);
            showQuestion();
            return;
        }
        finishRound();
    }

    private void finishRound() {
        // 정답률 = 현재까지 맞힌 문제 수 / 처음에 뽑은 문제 수
        int percent = session.accuracyPercent();
        session.phase = QuizSession.PHASE_RESULT;
        session.queueIds = session.wrongIds();
        session.queueIndex = 0;
        if (percent >= alarm.targetAccuracy) {
            session.status = QuizSession.PASSED;
            AlarmSoundService.stop(this);
        }
        database.updateSession(session);
        showResult();
    }

    private void renderOptions() {
        int selectedBg = ContextCompat.getColor(this, R.color.blue_soft);
        int white = ContextCompat.getColor(this, R.color.white);
        int blue = ContextCompat.getColor(this, R.color.blue);
        int line = ContextCompat.getColor(this, R.color.line);
        int navy = ContextCompat.getColor(this, R.color.navy);
        int ink = ContextCompat.getColor(this, R.color.ink);
        for (int i = 0; i < options.length; i++) {
            boolean selected = i == selectedIndex;
            options[i].setBackgroundTintList(ColorStateList.valueOf(selected ? selectedBg : white));
            options[i].setStrokeColor(ColorStateList.valueOf(selected ? blue : line));
            options[i].setStrokeWidth(dp(selected ? 2 : 1));
            options[i].setTextColor(selected ? navy : ink);
        }
    }

    private void setQuizVisible(boolean quiz) {
        int quizVisibility = quiz ? View.VISIBLE : View.GONE;
        int resultVisibility = quiz ? View.GONE : View.VISIBLE;
        domainChip.setVisibility(quizVisibility);
        roundText.setVisibility(quizVisibility);
        roundProgress.setVisibility(quizVisibility);
        questionText.setVisibility(quizVisibility);
        footerText.setVisibility(quizVisibility);
        for (MaterialButton option : options) {
            option.setVisibility(quizVisibility);
        }
        resultTitle.setVisibility(resultVisibility);
        percentText.setVisibility(resultVisibility);
        targetText.setVisibility(resultVisibility);
        statsText.setVisibility(resultVisibility);
        noteText.setVisibility(resultVisibility);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
