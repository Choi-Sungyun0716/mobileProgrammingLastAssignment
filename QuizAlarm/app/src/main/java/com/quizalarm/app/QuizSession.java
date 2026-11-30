package com.quizalarm.app;

import java.util.ArrayList;
import java.util.List;

public class QuizSession {
    public static final String ONGOING = "ongoing";
    public static final String PASSED = "passed";
    public static final String PHASE_QUIZ = "quiz";
    public static final String PHASE_RESULT = "result";

    public long id;
    public long alarmId;
    public int round = 1;
    public List<Long> originalIds = new ArrayList<>();
    public List<Long> correctIds = new ArrayList<>();
    public List<Long> queueIds = new ArrayList<>();
    public int queueIndex;
    public String status = ONGOING;
    public String phase = PHASE_QUIZ;
    public long firedAt;
    public String domain = "";
    public int hour;
    public int minute;

    public int accuracyPercent() {
        if (originalIds.isEmpty()) {
            return 0;
        }
        return correctIds.size() * 100 / originalIds.size();
    }

    public List<Long> wrongIds() {
        List<Long> wrong = new ArrayList<>();
        for (Long id : originalIds) {
            if (!correctIds.contains(id)) {
                wrong.add(id);
            }
        }
        return wrong;
    }

    public static List<Long> parseIds(String csv) {
        List<Long> ids = new ArrayList<>();
        if (csv == null || csv.trim().isEmpty()) {
            return ids;
        }
        for (String part : csv.split(",")) {
            if (!part.trim().isEmpty()) {
                ids.add(Long.parseLong(part.trim()));
            }
        }
        return ids;
    }

    public static String joinIds(List<Long> ids) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < ids.size(); i++) {
            if (i > 0) {
                builder.append(',');
            }
            builder.append(ids.get(i));
        }
        return builder.toString();
    }
}
