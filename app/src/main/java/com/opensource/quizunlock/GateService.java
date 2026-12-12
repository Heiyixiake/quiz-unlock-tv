package com.opensource.quizunlock;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

public class GateService extends Service {
    public static final String ACTION_START = "com.opensource.quizunlock.START";
    public static final String ACTION_RESTORE = "com.opensource.quizunlock.RESTORE";
    public static final String ACTION_STOP = "com.opensource.quizunlock.STOP";
    public static final String TICK = "com.opensource.quizunlock.TICK";
    public static final String PENDING = "quizPending";
    public static final String ACTIVE = "active";
    public static final String DEADLINE = "deadline";
    private static final String CHANNEL = "gate";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            SharedPreferences p = getSharedPreferences("prefs", Context.MODE_PRIVATE);
            long deadline = p.getLong(DEADLINE, 0L);
            long left = deadline <= 0 ? 0 : (deadline - System.currentTimeMillis()) / 1000;
            if (!p.getBoolean(ACTIVE, false) || left <= 0) {
                p.edit().putBoolean(ACTIVE, false).putBoolean(PENDING, true).apply();
                openQuiz();
                stopSelf();
                return;
            }
            Intent i = new Intent(TICK);
            i.putExtra("seconds", left);
            sendBroadcast(i);
            handler.postDelayed(this, 1000);
        }
    };

    @Override public void onCreate() {
        super.onCreate();
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm != null && Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Session", NotificationManager.IMPORTANCE_LOW));
        }
    }

    private void openQuiz() {
        SharedPreferences p = getSharedPreferences("prefs", Context.MODE_PRIVATE);
        Intent qi = new Intent(this, QuizActivity.class);
        qi.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        qi.putExtra("minutes", p.getInt("minutes", 5));
        qi.putExtra("grade", p.getInt("grade", 3));
        qi.putExtra("subject", p.getString("subject", "math"));
        qi.putExtra("mode", 0);
        try { startActivity(qi); } catch (Exception ignored) { }
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? ACTION_RESTORE : intent.getAction();
        SharedPreferences p = getSharedPreferences("prefs", Context.MODE_PRIVATE);
        if (ACTION_STOP.equals(action)) {
            p.edit().putBoolean(ACTIVE, false).putBoolean(PENDING, false).apply();
            handler.removeCallbacks(ticker);
            stopForeground(true);
            stopSelf();
            return START_NOT_STICKY;
        }
        if (ACTION_RESTORE.equals(action) && p.getBoolean(PENDING, false)) {
            handler.removeCallbacks(ticker);
            startGateForeground();
            openQuiz();
            stopSelf();
            return START_NOT_STICKY;
        }
        if (ACTION_START.equals(action)) {
            int minutes = Math.max(1, Math.min(120, p.getInt("minutes", 5)));
            p.edit().putBoolean(ACTIVE, true).putBoolean(PENDING, false)
                    .putLong(DEADLINE, System.currentTimeMillis() + minutes * 60_000L).apply();
        }
        if (!p.getBoolean(ACTIVE, false) || p.getLong(DEADLINE, 0L) <= 0) {
            stopSelf();
            return START_NOT_STICKY;
        }
        handler.removeCallbacks(ticker);
        handler.post(ticker);
        startGateForeground();
        return START_STICKY;
    }

    private void startGateForeground() {
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(1, notification(), android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            } else {
                startForeground(1, notification());
            }
        } catch (Exception ignored) { }
    }

    private Notification notification() {
        Intent open = new Intent(this, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL) : new Notification.Builder(this);
        return builder
                .setContentTitle("QuizUnlock TV")
                .setContentText("Session running")
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setContentIntent(pi)
                .build();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
    @Override public void onDestroy() { handler.removeCallbacks(ticker); super.onDestroy(); }
}
