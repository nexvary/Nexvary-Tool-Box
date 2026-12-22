package com.nexvary.smartcleaner;

import android.app.UiAutomation;
import android.content.res.Configuration;
import android.os.SystemClock;
import android.app.Activity;
import android.widget.EditText;
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry;
import androidx.test.runner.lifecycle.Stage;
import org.junit.Test;
import static org.junit.Assert.*;

/** Rotate the emulated display, then observe the replacement activity in RESUMED state. */
public class RepeatRotation158Test {
    @Test public void rotateAndCancel(){
        JourneyTest lab=new JourneyTest();lab.setup();
        UiAutomation ui=lab.test.getUiAutomation();
        AllInOneHubActivity[] next={null};
        try{
            assertTrue(ui.setRotation(UiAutomation.ROTATION_FREEZE_0));
            lab.test.waitForIdleSync();
            AllInOneHubActivity a=lab.open(AllInOneHubActivity.class,null);
            lab.waitFor("focus before rotation",a::hasWindowFocus);
            for(int iteration=0;iteration<50;iteration++){
                final AllInOneHubActivity current=iteration==0?a:next[0];
                // A resumed window may still be finishing its display transition on API 36.
                lab.test.waitForIdleSync();
                SystemClock.sleep(500);
                int old=current.getResources().getConfiguration().orientation;
                lab.test.runOnMainSync(()->{
                    current.select(3);
                    ((EditText)current.findViewById(R.id.toolSearch)).setText("PDF");
                });
                int target=old==Configuration.ORIENTATION_PORTRAIT
                    ?UiAutomation.ROTATION_FREEZE_90:UiAutomation.ROTATION_FREEZE_0;
                assertTrue(ui.setRotation(target));
                int[] polls={0};
                lab.waitFor("changed orientation and resumed replacement at "+iteration,()->{
                    for(Activity v:ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)){
                        if(v!=current && v instanceof AllInOneHubActivity && v.getResources().getConfiguration().orientation!=old){
                            next[0]=(AllInOneHubActivity)v;return true;
                        }
                    }
                    // Reissue only a pending display request. Never count a request as a transition.
                    if(++polls[0]%25==0 && !current.isDestroyed()
                        && current.getResources().getConfiguration().orientation==old){
                        assertTrue(ui.setRotation(target));
                    }
                    return false;
                });
                lab.test.runOnMainSync(()->{
                    AllInOneHubActivity rotated=next[0];
                    assertEquals(3,rotated.tab);
                    assertNotEquals(old,rotated.getResources().getConfiguration().orientation);
                    assertEquals("PDF",((EditText)rotated.findViewById(R.id.toolSearch)).getText().toString());
                    rotated.onActivityResult(7700,Activity.RESULT_CANCELED,null);
                    assertEquals(3,rotated.tab);
                });
                lab.waitFor("focus returned",next[0]::hasWindowFocus);
            }
            lab.test.runOnMainSync(next[0]::finish);
        }finally{
            ui.setRotation(UiAutomation.ROTATION_FREEZE_0);
            ui.setRotation(UiAutomation.ROTATION_UNFREEZE);
            lab.test.waitForIdleSync();lab.cleanup();
        }
    }
}
