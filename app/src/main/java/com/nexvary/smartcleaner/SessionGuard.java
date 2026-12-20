package com.nexvary.smartcleaner;
public final class SessionGuard {
    private SessionGuard(){}
    public static volatile boolean unlocked = false;
}