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
import android.os.SystemClock;

public class GateService extends Service {
    public static final String ACTION_START = "com.opensource.quizunlock.START";
    public static final String ACTION_STOP = "com.opensource.quizunlock.STOP";
    public static final String TICK = "com.opensource.quizunlock.TICK";
    private static final String CHANNEL = "gate";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private long deadline;
    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            long left = (deadline - SystemClock.elapsedRealtime()) / 1000;
            if (left <= 0) {
                SharedPreferences p = getSharedPreferences("prefs", Context.MODE_PRIVATE);
                Intent qi = new Intent(GateService.this, QuizActivity.class);
                qi.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                qi.putExtra("minutes", p.getInt("minutes", 5));
                qi.putExtra("grade", p.getInt("grade", 3));
                qi.putExtra("subject", p.getString("subject", "math"));
                qi.putExtra("mode", 0);
                startActivity(qi);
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
        if (nm != null) {
            nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Session", NotificationManager.IMPORTANCE_LOW));
        }
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? ACTION_STOP : intent.getAction();
        if (ACTION_START.equals(action)) {
            SharedPreferences p = getSharedPreferences("prefs", Context.MODE_PRIVATE);
            long minutes = Math.max(1, Math.min(120, p.getInt("minutes", 5)));
            deadline = SystemClock.elapsedRealtime() + minutes * 60_000L;
            handler.removeCallbacks(ticker);
            handler.post(ticker);
            startForeground(1, notification());
        } else {
            handler.removeCallbacks(ticker);
            stopForeground(true);
            stopSelf();
        }
        return START_STICKY;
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
