package com.nexvary.smartcleaner;

import android.content.Context;
import android.content.SharedPreferences;

/** A restart hint only. Never persist picker URIs or replay a destructive operation. */
final class ScanRecovery {
    private static final String KEY="interruptedMediaScan";
    private static SharedPreferences preferences(Context c) {
        return c.getSharedPreferences("scan161",Context.MODE_PRIVATE);
    }
    static void begin(Context c) {
        preferences(c).edit().putBoolean(KEY,true).apply();
    }
    static boolean pending(Context c) { return preferences(c).getBoolean(KEY,false); }
    static void clear(Context c) { preferences(c).edit().remove(KEY).apply(); }
}
