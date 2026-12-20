package com.nexvary.smartcleaner;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public class HashDatabase {
    private static final String PREF = "local_hash_db";
    private static final String KEY = "malicious_sha256";
    private final SharedPreferences sp;

    public HashDatabase(Context context) {
        sp = context.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    public Set<String> all() {
        return new HashSet<>(sp.getStringSet(KEY, new HashSet<>()));
    }

    public int size() { return all().size(); }

    public boolean contains(String hash) {
        if (hash == null) return false;
        return all().contains(hash.trim().toLowerCase(Locale.ROOT));
    }

    public int importText(String text) {
        Set<String> set = all();
        int before = set.size();
        if (text != null) {
            for (String line : text.split("\\R")) {
                String s = line.trim().toLowerCase(Locale.ROOT);
                if (s.matches("[0-9a-f]{64}")) set.add(s);
            }
        }
        sp.edit().putStringSet(KEY, set).apply();
        return set.size() - before;
    }

    public void clear() { sp.edit().remove(KEY).apply(); }
}
