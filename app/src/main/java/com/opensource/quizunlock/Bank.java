package com.opensource.quizunlock;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class Bank {
    public static class Question {
        public int grade;
        public String subject;
        public String text;
        public String explanation;
        public List<String> options = new ArrayList<>();
        public int answer;
    }

    private final List<Question> items = new ArrayList<>();

    public Bank(Context c) {
        try {
            InputStream is = c.getAssets().open("questions.json");
            byte[] buf = new byte[is.available()];
            is.read(buf);
            is.close();
            JSONObject root = new JSONObject(new String(buf, StandardCharsets.UTF_8));
            JSONArray arr = root.getJSONArray("questions");
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Question q = new Question();
                q.grade = o.getInt("grade");
                q.subject = o.getString("subject");
                q.text = o.getString("text");
                q.explanation = o.optString("explanation", "");
                JSONArray opts = o.getJSONArray("options");
                for (int j = 0; j < opts.length(); j++) q.options.add(opts.getString(j));
                q.answer = o.getInt("answer");
                items.add(q);
            }
        } catch (Exception ignored) { }
    }

    public Question random(int grade, String subject) {
        List<Question> pool = new ArrayList<>();
        for (Question q : items) if (q.grade == grade && q.subject.equals(subject)) pool.add(q);
        if (pool.isEmpty()) pool = items;
        if (pool.isEmpty()) return null;
        return pool.get(new Random().nextInt(pool.size()));
    }
}
