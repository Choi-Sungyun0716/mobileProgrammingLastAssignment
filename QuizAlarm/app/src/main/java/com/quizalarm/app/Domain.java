package com.quizalarm.app;

import android.content.Context;

import java.util.Calendar;

public class Domain {
    public static final String HISTORY = "history";
    public static final String TOEIC = "toeic";
    public static final String LICENSE = "license";

    private Domain() {
    }

    public static String label(Context context, String domain) {
        if (TOEIC.equals(domain)) {
            return context.getString(R.string.toeic);
        }
        if (LICENSE.equals(domain)) {
            return context.getString(R.string.license);
        }
        return context.getString(R.string.history);
    }
}
