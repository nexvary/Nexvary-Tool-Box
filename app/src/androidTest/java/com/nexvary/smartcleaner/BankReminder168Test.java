package com.nexvary.smartcleaner;

import android.content.SharedPreferences;
import android.os.SystemClock;
import org.junit.Test;
import static org.junit.Assert.*;

public class BankReminder168Test {
    @Test public void countdownAndRestartStayIndependentOfAppLock()throws Exception{
        JourneyTest lab=new JourneyTest();
        lab.setup();
        SharedPreferences p=lab.c.getSharedPreferences(SafeSessionStore.P,0);
        int lock=lab.c.getSharedPreferences("nexvary_lock",0).getInt(SessionGuard.TIMEOUT,-1);
        SafeSessionActivity page=lab.open(SafeSessionActivity.class,null);
        try{
            lab.test.runOnMainSync(()->{
                p.edit().clear().putInt("minutes",5).apply();
                SafeSessionStore.set(lab.c,true);
                page.refresh();
                assertTrue(page.state.getText().toString().equals(page.getString(R.string.safe_session_on)));
                assertTrue(((android.widget.TextView)page.findViewById(R.id.checks168)).length()>0);
            });
            long first=SafeSessionStore.left(lab.c);
            assertTrue(first>0&&first<=300000);
            SystemClock.sleep(1150);
            assertTrue(SafeSessionStore.left(lab.c)<=first-1000);
            p.edit().putInt("minutes",60).apply();
            assertTrue(SafeSessionStore.left(lab.c)<first);
            p.edit().putInt("boot",-1).apply();
            lab.waitFor("expired timer",()->page.getString(R.string.safe_session_off).contentEquals(page.state.getText()));
            assertFalse(SafeSessionStore.on(lab.c));
            assertEquals(lock,lab.c.getSharedPreferences("nexvary_lock",0).getInt(SessionGuard.TIMEOUT,-1));
        }finally{
            lab.close(page);
            p.edit().clear().apply();
            lab.cleanup();
        }
    }
}
