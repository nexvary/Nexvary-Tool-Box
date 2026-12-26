package com.nexvary.smartcleaner;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/** Snapshot counters. Provider errors do not imply a known count of missing files. */
public final class ScanCoverage {
    private final long start = System.nanoTime();
    ScanControl control;
    volatile long found, processed;
    volatile int phase;
    volatile long phaseStart, visualDone, visualTotal;

    long estimateSeconds(long elapsed) {
        int current=phase;
        long done=current==1?processed:visualDone;
        long total=current==1?found:visualTotal;
        long millis=elapsed-phaseStart;
        if (current==0 || done<3 || done>=total || millis<1000) return -1;
        return (long)Math.ceil((double)millis*(total-done)/done/1000);
    }
    void beginPhase(int next) {
        phaseStart=control==null?0:control.elapsedMillis();
        phase=next;
    }
    private final Set<MediaItem> incomplete = new HashSet<>();
    public long discovered, scanned, permissionDenied, failed, skipped, unknownSize, durationMillis;
    public long excluded, protectedCopies;
    public boolean cancelled;

    boolean interrupted() {
        if (control != null ? control.stopped() : Thread.currentThread().isInterrupted()) cancelled = true;
        return cancelled;
    }

    void error(Exception error) {
        if (error instanceof SecurityException) permissionDenied++;
        else failed++;
    }

    void incomplete(MediaItem item) {
        if (incomplete.add(item) && scanned > 0) scanned--;
    }

    void finish() {
        interrupted();
        durationMillis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
        incomplete.clear();
    }

    public boolean partial() {
        return cancelled || failed > 0 || permissionDenied > 0 || skipped > 0 || scanned < discovered;
    }

    public int percent() {
        return discovered == 0 ? 0 : (int) (100.0 * scanned / discovered);
    }
}
