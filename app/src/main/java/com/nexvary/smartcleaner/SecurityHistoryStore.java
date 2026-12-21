package com.nexvary.smartcleaner;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class SecurityHistoryStore {
    private static final String PREF = "security_history";
    private static final String KEY = "runs";
    private final SharedPreferences sp;

    public SecurityHistoryStore(Context c) { sp = c.getSharedPreferences(PREF, Context.MODE_PRIVATE); }

    public void add(int scanned, int high, int review) {
        try {
            JSONArray old = new JSONArray(sp.getString(KEY, "[]"));
            JSONArray next = new JSONArray();
            JSONObject now = new JSONObject();
            now.put("time", System.currentTimeMillis());
            now.put("scanned", scanned);
            now.put("high", high);
            now.put("review", review);
            next.put(now);
            for (int i = 0; i < old.length() && i < 19; i++) next.put(old.getJSONObject(i));
            sp.edit().putString(KEY, next.toString()).apply();
        } catch (Exception ignored) { }
    }

    public List<String> lines() {
        List<String> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(sp.getString(KEY, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                String when = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                        .format(new Date(o.optLong("time", 0)));
                out.add(when + " • " + o.optInt("scanned") + " scanned • " +
                        o.optInt("high") + " high • " + o.optInt("review") + " review");
            }
        } catch (Exception ignored) { }
        return out;
    }
}
