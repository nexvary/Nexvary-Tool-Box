package com.nexvary.smartcleaner;

/** Process-local grant. Lifecycle transitions are serialized by the main looper. */
public final class SessionGuard {
    public static volatile boolean unlocked;
    static final String TIMEOUT = "background_seconds";
    static final int LEGACY_SECONDS = 30;
    static final int NEW_SECONDS = 30 * 60;
    private int started;
    private long deadline = -1;

    static int seconds(int value) {
        switch (value) {
            case 300:
            case 600:
            case NEW_SECONDS:
            case 7200:
                return value;
            default:
                return LEGACY_SECONDS;
        }
    }

    void start(long now) {
        if (started == 0) check(now);
        deadline = -1;
        started++;
    }

    long stop(long now, boolean changingConfiguration, int timeoutSeconds) {
        if (started == 0 || --started > 0 || changingConfiguration || !unlocked) return -1;
        long delay = seconds(timeoutSeconds) * 1000L;
        deadline = now + delay;
        return delay;
    }

    void check(long now) {
        if (started == 0 && deadline >= 0 && now >= deadline) {
            unlocked = false;
            deadline = -1;
        }
    }
}
