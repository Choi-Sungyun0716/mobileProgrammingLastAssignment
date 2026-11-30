package com.quizalarm.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import androidx.core.content.ContextCompat;

public class AlarmReceiver extends BroadcastReceiver {
    public static final String ACTION_ALARM = "com.quizalarm.app.ALARM";
    public static final String EXTRA_ALARM_ID = "alarmId";

    public static void startAlarm(Context context, long alarmId) {
        Intent service = new Intent(context, AlarmSoundService.class);
        service.setAction(AlarmSoundService.ACTION_START);
        service.putExtra(EXTRA_ALARM_ID, alarmId);
        try {
            ContextCompat.startForegroundService(context, service);
        } catch (Exception ignored) {
        }

        Intent quiz = new Intent(context, QuizActivity.class);
        quiz.putExtra(EXTRA_ALARM_ID, alarmId);
        quiz.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        try {
            context.startActivity(quiz);
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) {
            return;
        }
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            AlarmScheduler.rescheduleAll(context);
            return;
        }
        long alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1);
        if (alarmId < 0) {
            return;
        }
        AppDatabase database = AppDatabase.getInstance(context);
        Alarm alarm = database.getAlarm(alarmId);
        if (alarm == null || !alarm.enabled) {
            return;
        }
        if (Alarm.ONCE.equals(alarm.repeatType)) {
            alarm.enabled = false;
            database.updateAlarm(alarm);
            AlarmScheduler.cancel(context, alarmId);
        } else {
            AlarmScheduler.schedule(context, alarm);
        }
        startAlarm(context, alarmId);
    }
}
