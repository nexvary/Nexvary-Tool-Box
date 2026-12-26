package com.nexvary.smartcleaner;

import android.content.ContentResolver;
import android.database.ContentObserver;
import android.net.Uri;

/** No persistent listener. Concurrent mutations require a fresh scan before cleanup. */
final class ScanWatch extends ContentObserver implements AutoCloseable {
    private final ContentResolver resolver;
    private boolean registered;
    private volatile boolean changed;

    ScanWatch(ContentResolver resolver,boolean media) {
        super(null);
        this.resolver=resolver;
        if (media) {
            try {
                resolver.registerContentObserver(Uri.parse("content://media"),true,this);
                registered=true;
            } catch (RuntimeException unavailable) {
                // Providers without notifications still require live preflight verification.
            }
        }
    }

    @Override public void onChange(boolean selfChange) { changed=true; }

    void protect(ScanResult result) {
        if (changed) {
            result.mediaChanged=true;
            result.readOnly=true;
        }
    }

    @Override public void close() {
        if (registered) {
            try { resolver.unregisterContentObserver(this); }
            catch (RuntimeException ignored) { }
        }
    }
}
