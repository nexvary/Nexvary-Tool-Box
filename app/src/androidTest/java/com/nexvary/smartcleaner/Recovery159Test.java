package com.nexvary.smartcleaner;

import android.app.*;
import android.content.*;
import android.os.Build;
import android.view.View;
import android.widget.*;
import org.junit.Test;
import static org.junit.Assert.*;

/** Last group on a fresh CI emulator. Only provisions a new synthetic internal profile. */
public class Recovery159Test {
    @Test public void cancelRecovery()throws Exception{
        org.junit.Assume.assumeTrue("recovery159".equals(androidx.test.platform.app.InstrumentationRegistry.getArguments().getString("labGroup")));
        Flow159Test h=new Flow159Test();
        JourneyTest lab=h.lab;
        Context c=h.c;
        lab.setup();
        assertTrue(Build.FINGERPRINT.contains("generic")||Build.HARDWARE.startsWith("ranchu")||Build.MODEL.contains("sdk"));
        String pin=Integer.toString(10000000+new java.security.SecureRandom().nextInt(90000000));
        PasscodeStore.setup(c,pin);
        SessionGuard.unlocked=false;
        LockActivity a=(LockActivity)h.i.startActivitySync(new Intent(c,LockActivity.class).setAction(Intent.ACTION_MAIN).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        try{
            lab.waitFor("locked",a::hasWindowFocus);
            assertEquals(View.VISIBLE,a.findViewById(R.id.lockForgot).getVisibility());
            h.click(a,R.id.lockForgot);
            h.dialogNegative();
            lab.waitFor("cancel",a::hasWindowFocus);
            assertFalse(SessionGuard.unlocked);
            assertTrue(PasscodeStore.configured(c));
            AllInOneHubActivity home=lab.follow(AllInOneHubActivity.class,()->{
                ((EditText)a.findViewById(R.id.lockPin)).setText(pin);
                assertTrue(a.findViewById(R.id.lockPrimary).performClick());
            });
            try{assertTrue(SessionGuard.unlocked);}
            finally{h.i.runOnMainSync(home::finishAffinity);}
        }finally{if(!a.isDestroyed())h.i.runOnMainSync(a::finish);lab.cleanup();}
    }
}
