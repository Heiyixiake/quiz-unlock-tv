package com.opensource.quizunlock;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.*;
import android.app.Activity;

public class QuizActivity extends Activity {
    private Bank bank;
    private Bank.Question current;
    private int index, correct;
    private int grade, minutes, mode;
    private String subject;
    private LinearLayout root;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        grade = getIntent().getIntExtra("grade", 3);
        subject = getIntent().getStringExtra("subject");
        if (subject == null) subject = "math";
        minutes = getIntent().getIntExtra("minutes", 5);
        mode = getIntent().getIntExtra("mode", 0);
        bank = new Bank(this);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(32, 32, 32, 32);
        setContentView(root);
        if (mode == 2) showFlashcard(); else showQuestion();
    }

    private void showFlashcard() {
        root.removeAllViews();
        current = bank.random(grade, subject);
        TextView t = new TextView(this);
        t.setText("Study card\n\n" + (current == null ? "" : current.text));
        t.setTextSize(22);
        root.addView(t);
        Button go = new Button(this);
        go.setText("Take the quiz");
        go.setOnClickListener(v -> { index = 0; correct = 0; showQuestion(); });
        root.addView(go);
    }

    private void showQuestion() {
        if (mode == 1 && index >= 5) { finishRound(); return; }
        root.removeAllViews();
        current = bank.random(grade, subject);
        if (current == null) { finish(); return; }
        TextView head = new TextView(this);
        head.setText(mode == 1 ? "Question " + (index + 1) + " of 5" : "Time is up");
        head.setTextSize(18);
        root.addView(head);
        TextView text = new TextView(this);
        text.setText(current.text);
        text.setTextSize(24);
        root.addView(text);
        for (String option : current.options) {
            Button btn = new Button(this);
            btn.setText(option);
            btn.setOnClickListener(v -> {
                boolean ok = current.options.indexOf(option) == current.answer;
                if (ok) correct++;
                index++;
                if (mode == 1 && index < 5) showQuestion(); else showResult(ok);
            });
            root.addView(btn);
        }
    }

    private void showResult(boolean lastOk) {
        root.removeAllViews();
        boolean pass = mode == 1 ? correct >= 3 : lastOk;
        TextView t = new TextView(this);
        t.setText(pass ? "Correct! Session extended by " + minutes + " minutes." :
                "Not quite. Correct answer: " + (current == null ? "" : current.options.get(current.answer)) +
                "\n" + (current == null ? "" : current.explanation));
        t.setTextSize(22);
        root.addView(t);
        Button done = new Button(this);
        done.setText(pass ? "Continue watching" : "Try again");
        done.setOnClickListener(v -> {
            if (pass) {
                SharedPreferences p = getSharedPreferences("prefs", Context.MODE_PRIVATE);
                p.edit().putInt("minutes", minutes).apply();
                startService(new Intent(this, GateService.class).setAction(GateService.ACTION_START));
                finish();
            } else { index = 0; correct = 0; showQuestion(); }
        });
        root.addView(done);
    }

    private void finishRound() { showResult(correct >= 3); }
}
