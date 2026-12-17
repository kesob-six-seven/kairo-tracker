package com.kairo.studytracker;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import androidx.core.app.NotificationCompat;

public class FocusTimerService extends Service {
    public static final String CHANNEL_LIVE = "kairo_focus_live";
    public static final String CHANNEL_ALERTS = "kairo_focus_alerts";
    public static final int LIVE_NOTIF_ID = 4101;
    public static final int DONE_NOTIF_ID = 4102;

    public static final String ACTION_START = "com.kairo.studytracker.ACTION_START";
    public static final String ACTION_PAUSE = "com.kairo.studytracker.ACTION_PAUSE";
    public static final String ACTION_COMPLETE = "com.kairo.studytracker.ACTION_COMPLETE";
    public static final String ACTION_STOP = "com.kairo.studytracker.ACTION_STOP";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable completionRunnable = null;

    @Override
    public void onCreate() {
        super.onCreate();
        createChannels();
    }

    private void createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm == null) return;

            NotificationChannel live = new NotificationChannel(
                CHANNEL_LIVE,
                "Focus Timer (Live)",
                NotificationManager.IMPORTANCE_LOW
            );
            live.setDescription("Shows your active Pomodoro or Stopwatch timer on the lock screen and notification shade.");
            live.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            live.setShowBadge(false);
            nm.createNotificationChannel(live);

            NotificationChannel alerts = new NotificationChannel(
                CHANNEL_ALERTS,
                "Focus Session Alerts",
                NotificationManager.IMPORTANCE_HIGH
            );
            alerts.setDescription("Alerts when a Focus Pomodoro finishes.");
            alerts.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            nm.createNotificationChannel(alerts);
        }
    }

    private PendingIntent openAppIntent() {
        Intent launch = new Intent(this, MainActivity.class);
        launch.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        return PendingIntent.getActivity(this, 0, launch, flags);
    }

    private void cancelCompletionTimer() {
        if (completionRunnable != null) {
            handler.removeCallbacks(completionRunnable);
            completionRunnable = null;
        }
    }

    private void postCompletionNotification(String title, String body) {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm == null) return;
        Notification done = new NotificationCompat.Builder(this, CHANNEL_ALERTS)
            .setSmallIcon(getApplicationInfo().icon)
            .setContentTitle(title != null ? title : "Focus Session Complete")
            .setContentText(body != null ? body : "Your Kairo focus session is complete.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent())
            .build();
        nm.notify(DONE_NOTIF_ID, done);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null || intent.getAction() == null) {
            return START_NOT_STICKY;
        }
        String action = intent.getAction();
        cancelCompletionTimer();

        if (ACTION_START.equals(action)) {
            String mode = intent.getStringExtra("mode");
            boolean isPomodoro = !"stopwatch".equals(mode);
            long remainingMs = Math.max(0L, intent.getLongExtra("remainingMs", 25L * 60L * 1000L));
            long elapsedMs = Math.max(0L, intent.getLongExtra("elapsedMs", 0L));
            String note = intent.getStringExtra("note");
            long now = System.currentTimeMillis();
            long chronoWhen = isPomodoro ? (now + remainingMs) : (now - elapsedMs);

            NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_LIVE)
                .setSmallIcon(getApplicationInfo().icon)
                .setContentTitle(isPomodoro ? "Kairo Pomodoro · Focusing" : "Kairo Stopwatch · Recording")
                .setContentText(note != null && !note.isEmpty() ? note : "Recording focus session in background")
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(true)
                .setWhen(chronoWhen)
                .setUsesChronometer(true)
                .setCategory(NotificationCompat.CATEGORY_PROGRESS)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setContentIntent(openAppIntent());

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                builder.setChronometerCountDown(isPomodoro);
            }

            Notification notif = builder.build();
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(LIVE_NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            } else {
                startForeground(LIVE_NOTIF_ID, notif);
            }

            if (isPomodoro && remainingMs > 0) {
                final String doneBody = (note != null && !note.isEmpty())
                    ? ("Completed: " + note)
                    : "Pomodoro complete! Open Kairo to view your updated graph.";
                completionRunnable = () -> {
                    postCompletionNotification("Kairo Focus Complete", doneBody);
                    stopForeground(true);
                    stopSelf();
                };
                handler.postDelayed(completionRunnable, remainingMs);
            }
            return START_STICKY;
        }

        if (ACTION_PAUSE.equals(action)) {
            String mode = intent.getStringExtra("mode");
            boolean isPomodoro = !"stopwatch".equals(mode);
            String formatted = intent.getStringExtra("formatted");
            Notification notif = new NotificationCompat.Builder(this, CHANNEL_LIVE)
                .setSmallIcon(getApplicationInfo().icon)
                .setContentTitle((isPomodoro ? "Kairo Pomodoro" : "Kairo Stopwatch") + " · Paused")
                .setContentText((formatted != null ? formatted + " — " : "") + "Tap to resume or finish")
                .setOngoing(false)
                .setOnlyAlertOnce(true)
                .setUsesChronometer(false)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setContentIntent(openAppIntent())
                .build();
            stopForeground(false);
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm != null) nm.notify(LIVE_NOTIF_ID, notif);
            return START_NOT_STICKY;
        }

        if (ACTION_COMPLETE.equals(action)) {
            String title = intent.getStringExtra("title");
            String body = intent.getStringExtra("body");
            stopForeground(true);
            postCompletionNotification(title, body);
            stopSelf();
            return START_NOT_STICKY;
        }

        if (ACTION_STOP.equals(action)) {
            stopForeground(true);
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm != null) nm.cancel(LIVE_NOTIF_ID);
            stopSelf();
            return START_NOT_STICKY;
        }

        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        cancelCompletionTimer();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
