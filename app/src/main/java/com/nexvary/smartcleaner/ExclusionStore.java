package com.nexvary.smartcleaner;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public final class ExclusionStore {
    private static final String PREF = "nexvary_exclusions", KEY = "uris";
    private static Set<String> lastUris;
    private static final Set<String> identities = new HashSet<>();
    private ExclusionStore() {}

    private static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    public static boolean isExcluded(Context context, MediaItem item) {
        return isExcluded(context, item.uri);
    }

    public static synchronized boolean isExcluded(Context context, Uri uri) {
        Set<String> raw = preferences(context).getStringSet(KEY, Collections.emptySet());
        if (raw != lastUris) {
            identities.clear();
            for (String value : raw) identities.add(FileIdentity.key(Uri.parse(value)));
            lastUris = raw;
        }
        if (identities.isEmpty()) return false;
        String key = FileIdentity.key(uri);
        return identities.contains(key) || identities.contains(FileIdentity.legacyKey(key));
    }

    public static synchronized void toggle(Context context, MediaItem item) {
        SharedPreferences prefs = preferences(context);
        Set<String> raw = new HashSet<>(prefs.getStringSet(KEY, Collections.emptySet()));
        String key = FileIdentity.key(item);
        String legacy = FileIdentity.legacyKey(key);
        if (!raw.removeIf(value -> {
            String stored = FileIdentity.key(Uri.parse(value));
            return key.equals(stored) || legacy.equals(stored);
        })) raw.add(item.uri.toString());
        prefs.edit().putStringSet(KEY, raw).apply();
        lastUris = null;
    }
}
