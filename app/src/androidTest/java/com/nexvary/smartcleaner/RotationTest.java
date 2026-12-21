package com.nexvary.smartcleaner;

import android.app.UiAutomation;
import android.app.Activity;
import android.widget.EditText;
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry;
import androidx.test.runner.lifecycle.Stage;
import org.junit.Test;
import static org.junit.Assert.*;

/** Rotate the emulated display, then observe the replacement activity in RESUMED state. */
public class RotationTest {
    @Test public void rotateAndCancel(){
        JourneyTest lab=new JourneyTest();lab.setup();
        UiAutomation ui=lab.test.getUiAutomation();
        AllInOneHubActivity[] next={null};
        try{
            assertTrue(ui.setRotation(UiAutomation.ROTATION_FREEZE_0));
            lab.test.waitForIdleSync();
            AllInOneHubActivity a=lab.open(AllInOneHubActivity.class,null);
            lab.waitFor("focus before rotation",a::hasWindowFocus);
            int old=a.getResources().getConfiguration().orientation;
            lab.test.runOnMainSync(()->{
                a.select(3);
                ((EditText)a.findViewById(R.id.toolSearch)).setText("PDF");
            });
            assertTrue(ui.setRotation(UiAutomation.ROTATION_FREEZE_90));
            lab.waitFor("changed orientation and resumed replacement",()->{
                for(Activity v:ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)){
                    if(v!=a && v instanceof AllInOneHubActivity && v.getResources().getConfiguration().orientation!=old){
                        next[0]=(AllInOneHubActivity)v;return true;
                    }
                }
                return false;
            });
            lab.test.runOnMainSync(()->{
                AllInOneHubActivity rotated=next[0];
                assertEquals(3,rotated.tab);
                assertNotEquals(old,rotated.getResources().getConfiguration().orientation);
                assertEquals("PDF",((EditText)rotated.findViewById(R.id.toolSearch)).getText().toString());
                rotated.onActivityResult(7700,Activity.RESULT_CANCELED,null);
                assertEquals(3,rotated.tab);rotated.finish();
            });
        }finally{
            ui.setRotation(UiAutomation.ROTATION_FREEZE_0);
            ui.setRotation(UiAutomation.ROTATION_UNFREEZE);
            lab.test.waitForIdleSync();lab.cleanup();
        }
    }
}
