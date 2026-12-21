package com.nexvary.smartcleaner;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.view.*;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.*;
import java.io.*;
import static org.junit.Assert.*;
public class ZoomTest {
 @Test public void enlarged()throws Exception{
    Instrumentation test=InstrumentationRegistry.getInstrumentation();
    Context c=test.getTargetContext();
    assertFalse(PasscodeStore.configured(c));
    org.junit.Assume.assumeTrue(c.getResources().getConfiguration().fontScale>=1.95f);
    SessionGuard.unlocked=true;
    Activity a=test.startActivitySync(new Intent(c,AllInOneHubActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    test.waitForIdleSync();Bitmap[] bitmap=new Bitmap[1];
    test.runOnMainSync(()->{
        View v=a.getWindow().getDecorView();
        android.widget.TextView title=a.findViewById(R.id.tabTitle);
        assertEquals(1,title.getLineCount());
        bitmap[0]=Bitmap.createBitmap(v.getWidth(),v.getHeight(),Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(bitmap[0]));a.finish();
    });
    try(OutputStream out=c.openFileOutput("zoom.png",0)){bitmap[0].compress(Bitmap.CompressFormat.PNG,100,out);}
 }
}
