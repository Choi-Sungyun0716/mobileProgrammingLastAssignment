package com.quizalarm.app;

import android.content.Context;

public class Domain {
    public static final String HISTORY = "history";
    public static final String TOEIC = "toeic";
    public static final String LICENSE = "license";
    public static final String ENGINEER = "engineer";

    private Domain() {
    }

    public static String label(Context context, String domain) {
        if (TOEIC.equals(domain)) {
            return context.getString(R.string.toeic);
        }
        if (LICENSE.equals(domain)) {
            return context.getString(R.string.license);
        }
        if (ENGINEER.equals(domain)) {
            return context.getString(R.string.engineer);
        }
        return context.getString(R.string.history);
    }
}
