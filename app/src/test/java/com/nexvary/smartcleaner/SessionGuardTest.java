package com.nexvary.smartcleaner;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

public final class SessionGuardTest {
    private final SessionGuard session = new SessionGuard();

    @Before public void foreground() {
        SessionGuard.unlocked = true;
        session.start(0);
    }

    @After public void clear() {
        SessionGuard.unlocked = false;
    }

    @Test public void freshIntervalOnEveryDeparture() {
        for (int seconds : new int[]{30,300,600,1800,7200}) {
            long duration = seconds * 1000L;
            assertEquals(duration, session.stop(10,false,seconds));
            session.start(10 + duration - 1);
            assertTrue(SessionGuard.unlocked);
            session.stop(10 + duration,false,seconds);
            session.check(10 + duration + 1);
            assertTrue(SessionGuard.unlocked);
            session.start(10 + 2 * duration);
            assertFalse(SessionGuard.unlocked);
            SessionGuard.unlocked = true;
        }
    }

    @Test public void rotationAndActivityTransitions() {
        session.start(20);
        assertEquals(-1,session.stop(30,false,30));
        session.check(60000);
        assertTrue(SessionGuard.unlocked);
        assertEquals(-1,session.stop(60001,true,30));
        session.start(120000);
        assertTrue(SessionGuard.unlocked);
    }

    @Test public void malformedTimeoutKeepsLegacyProtection() {
        assertEquals(30000,session.stop(1,false,Integer.MAX_VALUE));
        session.check(30000);
        assertTrue(SessionGuard.unlocked);
        session.check(30001);
        assertFalse(SessionGuard.unlocked);
    }

    @Test public void manualLockSurvivesResume() {
        SessionGuard.unlocked = false;
        session.stop(0,false,300);
        session.start(1);
        assertFalse(SessionGuard.unlocked);
    }
}
