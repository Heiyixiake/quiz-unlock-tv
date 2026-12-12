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
                if (status != null) status.setText("Time left: " + (s / 60) + "m " + (s % 60) + "s");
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
        stop.setOnClickListener(v -> askPin("Parent PIN", () -> {
            startService(new Intent(this, GateService.class).setAction(GateService.ACTION_STOP));
            refreshStatus();
        }));
        root.addView(stop);

        Button setPin = new Button(this);
        setPin.setText("Set parent PIN");
        setPin.setOnClickListener(v -> askNewPin());
        root.addView(setPin);

        TextView hint = new TextView(this);
        hint.setText("Parent PIN protects Stop and PIN changes.");
        hint.setTextSize(12);
        root.addView(hint);

        setContentView(root);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(receiver, new IntentFilter(GateService.TICK), Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(receiver, new IntentFilter(GateService.TICK));
        }
        refreshStatus();
    }

    @Override protected void onResume() {
        super.onResume();
        refreshStatus();
        if (prefs.getBoolean(GateService.PENDING, false)) openQuiz();
    }

    private void openQuiz() {
        Intent qi = new Intent(this, QuizActivity.class);
        qi.putExtra("minutes", prefs.getInt("minutes", 5));
        qi.putExtra("grade", prefs.getInt("grade", 3));
        qi.putExtra("subject", prefs.getString("subject", "math"));
        qi.putExtra("mode", 0);
        startActivity(qi);
    }

    private void refreshStatus() {
        if (prefs.getBoolean(GateService.PENDING, false)) { status.setText("Quiz required"); return; }
        if (prefs.getBoolean(GateService.ACTIVE, false)) {
            long left = (prefs.getLong(GateService.DEADLINE, 0L) - System.currentTimeMillis()) / 1000;
            if (left > 0) { status.setText("Time left: " + (left / 60) + "m " + (left % 60) + "s"); return; }
        }
        status.setText("Stopped");
    }

    private void askPin(String title, final Runnable onMatch) {
        EditText pin = new EditText(this);
        pin.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        new AlertDialog.Builder(this).setTitle(title).setView(pin)
            .setPositiveButton("OK", (d, w) -> {
                if (prefs.getString("pin", "1234").equals(pin.getText().toString())) onMatch.run();
                else Toast.makeText(this, "Wrong PIN", Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton("Cancel", null).show();
    }

    private void askNewPin() {
        askPin("Current PIN", () -> {
            EditText pin = new EditText(this);
            pin.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
            new AlertDialog.Builder(this).setTitle("New PIN").setView(pin)
                .setPositiveButton("Save", (d, w) -> {
                    String value = pin.getText().toString();
                    if (value.length() < 4) { Toast.makeText(this, "Use at least 4 digits", Toast.LENGTH_SHORT).show(); return; }
                    prefs.edit().putString("pin", value).apply();
                    Toast.makeText(this, "PIN updated", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null).show();
        });
    }

    private static int parseInt(String s, int fallback) {
        try { return Math.max(1, Math.min(120, Integer.parseInt(s))); } catch (Exception e) { return fallback; }
    }

    @Override protected void onDestroy() {
        try { unregisterReceiver(receiver); } catch (Exception ignored) { }
        super.onDestroy();
    }
}
