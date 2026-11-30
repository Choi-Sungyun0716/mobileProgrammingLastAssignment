package com.quizalarm.app;

import java.util.ArrayList;
import java.util.List;

public class NoteRecord {
    public long sessionId;
    public long firedAt;
    public String domain = "";
    public int hour;
    public int minute;
    public String status = QuizSession.ONGOING;
    public List<NoteItem> items = new ArrayList<>();

    public int wrongQuestionCount() {
        int count = 0;
        for (NoteItem item : items) {
            if (item.wrongCount > 0) {
                count++;
            }
        }
        return count;
    }

    public static class NoteItem {
        public Question question;
        public int wrongCount;
        public boolean answeredCorrectly;
        public List<NoteAttempt> attempts = new ArrayList<>();
    }

    public static class NoteAttempt {
        public int round;
        public int selectedIndex;
        public boolean correct;
    }
}
