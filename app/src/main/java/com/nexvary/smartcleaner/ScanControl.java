package com.nexvary.smartcleaner;

/** Cooperative pauses happen between items, never inside a DB transaction. */
final class ScanControl {
    private volatile boolean paused, cancelled;
    private volatile Thread worker;
    private long pauseAt, pausedTime;
    private final long start = System.nanoTime();

    synchronized void attach() {
        worker = Thread.currentThread();
        if (cancelled) worker.interrupt();
    }
    synchronized void detach() { worker = null; }
    boolean paused() { return paused; }
    boolean cancelled() { return cancelled; }

    synchronized void pause(boolean value) {
        if (paused == value) return;
        if (value) pauseAt = System.nanoTime();
        else pausedTime += System.nanoTime() - pauseAt;
        paused = value;
        notifyAll();
    }
    synchronized void cancel() {
        cancelled = true;
        if (worker != null) worker.interrupt();
        notifyAll();
    }
    synchronized long elapsedMillis() {
        return ((paused ? pauseAt : System.nanoTime()) - start - pausedTime) / 1000000L;
    }
    boolean stopped() {
        if (paused) synchronized (this) {
            while (paused && !cancelled) {
                try { wait(); }
                catch (InterruptedException stop) {
                    Thread.currentThread().interrupt();
                    return true;
                }
            }
        }
        return cancelled || Thread.currentThread().isInterrupted();
    }
}
