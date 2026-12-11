package com.opensource.quizunlock;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent intent) {
        SharedPreferences p = c.getSharedPreferences("prefs", Context.MODE_PRIVATE);
        boolean needGate = p.getBoolean("quizPending", false) || p.getBoolean("active", false);
        if (!needGate) return;
        Intent gi = new Intent(c, GateService.class).setAction(GateService.ACTION_RESTORE);
        try {
            if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(gi); else c.startService(gi);
        } catch (Exception ignored) { }
    }
}
