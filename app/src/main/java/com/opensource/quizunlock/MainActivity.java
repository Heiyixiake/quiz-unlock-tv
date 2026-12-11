package com.opensource.quizunlock;

import android.Manifest;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.*;
import android.app.Activity;

public class MainActivity extends Activity {
    private TextView status;
    private Spinner gradeSpinner, subjectSpinner;
    private EditText minutesEdit;
    private SharedPreferences prefs;

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            if (GateService.TICK.equals(i.getAction())) {
                long s = i.getLongExtra("seconds", 0);
                status.setText("Time left: " + (s / 60) + "m " + (s % 60) + "s");
            }
        }
    };

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences("prefs", MODE_PRIVATE);
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = 32;
        root.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText("QuizUnlock TV");
        title.setTextSize(28);
        root.addView(title);

        status = new TextView(this);
        status.setText("Stopped");
        status.setTextSize(20);
        root.addView(status);

        gradeSpinner = new Spinner(this);
        gradeSpinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                new String[]{"Grade 1","Grade 2","Grade 3","Grade 4","Grade 5","Grade 6","Grade 7","Grade 8"}));
        gradeSpinner.setSelection(Math.max(0, Math.min(7, prefs.getInt("grade", 3) - 1)));
        root.addView(gradeSpinner);

        subjectSpinner = new Spinner(this);
        subjectSpinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                new String[]{"math","ela","science"}));
        root.addView(subjectSpinner);

        minutesEdit = new EditText(this);
        minutesEdit.setHint("Minutes (1-120)");
        minutesEdit.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        minutesEdit.setText(String.valueOf(prefs.getInt("minutes", 5)));
        root.addView(minutesEdit);

        Button start = new Button(this);
        start.setText("Start session");
        start.setOnClickListener(v -> {
            int minutes = parseInt(minutesEdit.getText().toString(), 5);
            prefs.edit().putInt("minutes", minutes)
                    .putInt("grade", gradeSpinner.getSelectedItemPosition() + 1)
                    .putString("subject", subjectSpinner.getSelectedItem().toString()).apply();
            Intent gi = new Intent(this, GateService.class).setAction(GateService.ACTION_START);
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(gi); else startService(gi);
            status.setText("Session running");
        });
        root.addView(start);

        Button stop = new Button(this);
        stop.setText("Stop session");
        stop.setOnClickListener(v -> askPin());
        root.addView(stop);

        TextView hint = new TextView(this);
        hint.setText("Parent PIN: 1234 (change in source or prefs)");
        hint.setTextSize(12);
        root.addView(hint);

        setContentView(root);
        registerReceiver(receiver, new IntentFilter(GateService.TICK));
    }

    private void askPin() {
        EditText pin = new EditText(this);
        pin.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        new AlertDialog.Builder(this)
                .setTitle("Parent PIN")
                .setView(pin)
                .setPositiveButton("Stop", (d, w) -> {
                    if ("1234".equals(pin.getText().toString())) {
                        startService(new Intent(this, GateService.class).setAction(GateService.ACTION_STOP));
                        status.setText("Stopped");
                    } else Toast.makeText(this, "Wrong PIN", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private static int parseInt(String s, int fallback) {
        try { return Math.max(1, Math.min(120, Integer.parseInt(s))); } catch (Exception e) { return fallback; }
    }

    @Override protected void onDestroy() {
        try { unregisterReceiver(receiver); } catch (Exception ignored) { }
        super.onDestroy();
    }
}
