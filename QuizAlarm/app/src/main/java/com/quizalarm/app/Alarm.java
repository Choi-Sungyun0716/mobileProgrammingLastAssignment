package com.quizalarm.app;

import android.content.Context;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class Alarm {
    public static final String ONCE = "once";
    public static final String DAILY = "daily";
    public static final String DAYS = "days";

    public long id = -1;
    public int hour = 7;
    public int minute = 0;
    public boolean enabled = true;
    public String soundUri = "";
    public String domain = Domain.HISTORY;
    public int questionCount = 10;
    public int targetAccuracy = 80;
    public String repeatType = DAILY;
    public String repeatDays = "";

    public String timeText() {
        return String.format(java.util.Locale.KOREA, "%02d:%02d", hour, minute);
    }

    public String repeatLabel(Context context) {
        if (DAILY.equals(repeatType)) {
            return context.getString(R.string.daily);
        }
        if (ONCE.equals(repeatType)) {
            return context.getString(R.string.once);
        }
        String[] names = {"", "일", "월", "화", "수", "목", "금", "토"};
        List<Integer> days = parseDays(repeatDays);
        if (days.isEmpty()) {
            return context.getString(R.string.weekdays);
        }
        StringBuilder builder = new StringBuilder();
        int[] order = {
                Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY,
                Calendar.THURSDAY, Calendar.FRIDAY, Calendar.SATURDAY, Calendar.SUNDAY
        };
        for (int day : order) {
            if (!days.contains(day)) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append(" · ");
            }
            builder.append(names[day]);
        }
        return builder.toString();
    }

    public static List<Integer> parseDays(String csv) {
        List<Integer> days = new ArrayList<>();
        if (csv == null || csv.trim().isEmpty()) {
            return days;
        }
        for (String part : csv.split(",")) {
            if (!part.trim().isEmpty()) {
                days.add(Integer.parseInt(part.trim()));
            }
        }
        return days;
    }

    public static String joinDays(List<Integer> days) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < days.size(); i++) {
            if (i > 0) {
                builder.append(',');
            }
            builder.append(days.get(i));
        }
        return builder.toString();
    }
}
