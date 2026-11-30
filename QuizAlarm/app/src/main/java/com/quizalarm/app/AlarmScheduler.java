package com.quizalarm.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

import java.util.Calendar;
import java.util.List;

public class AlarmScheduler {
    private AlarmScheduler() {
    }

    public static boolean canScheduleExact(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return true;
        }
        AlarmManager manager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        return manager != null && manager.canScheduleExactAlarms();
    }

    public static void openExactAlarmSettings(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return;
        }
        Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
        intent.setData(Uri.parse("package:" + context.getPackageName()));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(intent);
    }

    public static void rescheduleAll(Context context) {
        for (Alarm alarm : AppDatabase.getInstance(context).getEnabledAlarms()) {
            schedule(context, alarm);
        }
    }

    public static void schedule(Context context, Alarm alarm) {
        cancel(context, alarm.id);
        if (!alarm.enabled) {
            return;
        }
        long when = nextTrigger(alarm);
        if (when < 0) {
            return;
        }
        AlarmManager manager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (manager == null) {
            return;
        }
        PendingIntent pending = pendingIntent(context, alarm.id);
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !manager.canScheduleExactAlarms()) {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pending);
            } else {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pending);
            }
        } catch (SecurityException ex) {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pending);
        }
    }

    public static void cancel(Context context, long alarmId) {
        AlarmManager manager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (manager == null) {
            return;
        }
        PendingIntent pending = pendingIntent(context, alarmId);
        manager.cancel(pending);
        pending.cancel();
    }

    static long nextTrigger(Alarm alarm) {
        if (Alarm.DAYS.equals(alarm.repeatType)) {
            List<Integer> days = Alarm.parseDays(alarm.repeatDays);
            if (days.isEmpty()) {
                return -1;
            }
            for (int add = 0; add < 8; add++) {
                Calendar candidate = atTime(alarm.hour, alarm.minute);
                candidate.add(Calendar.DATE, add);
                if (candidate.getTimeInMillis() <= System.currentTimeMillis()) {
                    continue;
                }
                if (days.contains(candidate.get(Calendar.DAY_OF_WEEK))) {
                    return candidate.getTimeInMillis();
                }
            }
            return -1;
        }
        Calendar candidate = atTime(alarm.hour, alarm.minute);
        if (candidate.getTimeInMillis() <= System.currentTimeMillis()) {
            candidate.add(Calendar.DATE, 1);
        }
        return candidate.getTimeInMillis();
    }

    private static Calendar atTime(int hour, int minute) {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, hour);
        calendar.set(Calendar.MINUTE, minute);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        return calendar;
    }

    private static PendingIntent pendingIntent(Context context, long alarmId) {
        Intent intent = new Intent(context, AlarmReceiver.class);
        intent.setAction(AlarmReceiver.ACTION_ALARM);
        intent.setData(Uri.parse("quizalarm://alarm/" + alarmId));
        intent.putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(context, (int) alarmId, intent, flags);
    }
}
