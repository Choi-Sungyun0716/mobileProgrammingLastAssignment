package com.quizalarm.app;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

public class AlarmSoundService extends android.app.Service {
    public static final String ACTION_START = "com.quizalarm.app.START";
    public static final String ACTION_STOP = "com.quizalarm.app.STOP";
    private static final int NOTIFICATION_ID = 1001;

    private MediaPlayer player;
    private PowerManager.WakeLock wakeLock;
    private long playingAlarmId = -1;
    private boolean inForeground;

    public static void stop(Context context) {
        Intent intent = new Intent(context, AlarmSoundService.class);
        intent.setAction(ACTION_STOP);
        try {
            context.startService(intent);
        } catch (Exception ignored) {
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null || ACTION_STOP.equals(intent.getAction())) {
            shutdown();
            return START_NOT_STICKY;
        }
        long alarmId = intent.getLongExtra(AlarmReceiver.EXTRA_ALARM_ID, -1);
        if (!startInForeground(alarmId)) {
            stopSelf();
            return START_NOT_STICKY;
        }
        boolean alreadyPlaying = false;
        try {
            alreadyPlaying = player != null && player.isPlaying() && playingAlarmId == alarmId;
        } catch (Exception ignored) {
        }
        if (alreadyPlaying) {
            return START_STICKY;
        }
        playingAlarmId = alarmId;
        acquireWakeLock();
        play(alarmId);
        return START_STICKY;
    }

    private boolean startInForeground(long alarmId) {
        Intent quiz = new Intent(this, QuizActivity.class);
        quiz.putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId);
        quiz.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pending = PendingIntent.getActivity(
                this,
                (int) alarmId,
                quiz,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, QuizApp.CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_alarm)
                .setContentTitle(getString(R.string.app_name))
                .setContentText(getString(R.string.notification_text))
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setOngoing(true)
                .setContentIntent(pending)
                .setFullScreenIntent(pending, true)
                .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE);
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                        NOTIFICATION_ID,
                        builder.build(),
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
            } else {
                startForeground(NOTIFICATION_ID, builder.build());
            }
            inForeground = true;
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private void play(long alarmId) {
        releasePlayer();
        Alarm alarm = AppDatabase.getInstance(this).getAlarm(alarmId);
        Uri uri = android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_ALARM);
        if (alarm != null && alarm.soundUri != null && !alarm.soundUri.isEmpty()) {
            uri = Uri.parse(alarm.soundUri);
        }
        if (!startPlayer(uri)) {
            startPlayer(android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_ALARM));
        }
    }

    private boolean startPlayer(Uri uri) {
        try {
            player = new MediaPlayer();
            player.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build());
            player.setDataSource(this, uri);
            player.setLooping(true);
            player.prepare();
            player.start();
            return true;
        } catch (Exception ex) {
            releasePlayer();
            return false;
        }
    }

    private void acquireWakeLock() {
        if (wakeLock != null && wakeLock.isHeld()) {
            return;
        }
        PowerManager powerManager = (PowerManager) getSystemService(POWER_SERVICE);
        if (powerManager == null) {
            return;
        }
        wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "quizalarm:alarm");
        wakeLock.setReferenceCounted(false);
        wakeLock.acquire(10 * 60 * 1000L);
    }

    private void shutdown() {
        releasePlayer();
        if (wakeLock != null && wakeLock.isHeld()) {
            wakeLock.release();
        }
        if (inForeground) {
            stopForeground(STOP_FOREGROUND_REMOVE);
            inForeground = false;
        }
        stopSelf();
    }

    private void releasePlayer() {
        if (player == null) {
            return;
        }
        try {
            player.stop();
        } catch (Exception ignored) {
        }
        player.release();
        player = null;
    }

    @Override
    public void onDestroy() {
        releasePlayer();
        if (wakeLock != null && wakeLock.isHeld()) {
            wakeLock.release();
        }
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
