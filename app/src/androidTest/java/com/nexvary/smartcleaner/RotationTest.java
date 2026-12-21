package com.nexvary.smartcleaner;

import android.app.*;
import android.content.*;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.os.Bundle;
import android.widget.*;
import org.junit.*;
import static org.junit.Assert.*;

public class RotationTest {
 @Test public void rotateAndCancel(){
    JourneyTest lab=new JourneyTest();lab.setup();
    AllInOneHubActivity a=lab.open(AllInOneHubActivity.class,null);
    int old=a.getResources().getConfiguration().orientation;
    int target=old==Configuration.ORIENTATION_PORTRAIT?ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE:ActivityInfo.SCREEN_ORIENTATION_PORTRAIT;
    try{
        AllInOneHubActivity rotated=lab.follow(AllInOneHubActivity.class,()->{
            a.select(3);((EditText)a.findViewById(R.id.toolSearch)).setText("PDF");
            a.setRequestedOrientation(target);
        });
        assertEquals(3,rotated.tab);
        assertNotEquals(old,rotated.getResources().getConfiguration().orientation);
        assertEquals("PDF",((EditText)rotated.findViewById(R.id.toolSearch)).getText().toString());
        lab.test.runOnMainSync(()->{
            rotated.onActivityResult(7700,Activity.RESULT_CANCELED,null);
            assertEquals(3,rotated.tab);rotated.finish();
        });
    }finally{lab.cleanup();}
 }
}
