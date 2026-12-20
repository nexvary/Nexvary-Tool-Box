package com.nexvary.smartcleaner;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.*;
import org.junit.*;
import static org.junit.Assert.*;

/** Run only on a blank disposable emulator. Exercise a synthetic authenticated session. */
public class ScreenTest {
 final Instrumentation test=InstrumentationRegistry.getInstrumentation();
 final Context ctx=test.getTargetContext();
 Activity open(Class<?> cls){
    SessionGuard.unlocked=true;
    return test.startActivitySync(new Intent(ctx,cls).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
 }
 void capture(Activity a)throws Exception{
    test.waitForIdleSync();
    Bitmap[] buf=new Bitmap[1];
    test.runOnMainSync(()->{
        View v=a.getWindow().getDecorView();
        buf[0]=Bitmap.createBitmap(v.getWidth(),v.getHeight(),Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(buf[0]));
    });
    File dir=new File(ctx.getFilesDir(),"lab");dir.mkdirs();
    try(OutputStream out=new FileOutputStream(new File(dir,a.getClass().getSimpleName()+".png"))){
        assertTrue(buf[0].compress(Bitmap.CompressFormat.PNG,95,out));
    }
    buf[0].recycle();
 }
 @Test public void screens()throws Exception{
    assertFalse(PasscodeStore.configured(ctx));
    for(Class<?> cls:new Class<?>[]{AllInOneHubActivity.class,DocumentLabActivity.class,FileVaultActivity.class,
        LocalBackupActivity.class,ImageToolboxHubActivity.class,SafetyHubActivity.class,AboutActivity.class,
        AppFileShredderActivity.class,AdvancedToolsActivity.class}){
        Activity a=open(cls);
        try{capture(a);}finally{test.runOnMainSync(a::finish);}
    }
 }
 @Test public void imageDestination(){
    assertFalse(PasscodeStore.configured(ctx));
    Activity hub=open(AllInOneHubActivity.class);
    Instrumentation.ActivityMonitor monitor=test.addMonitor(ImageToolboxHubActivity.class.getName(),null,false);
    test.runOnMainSync(()->hub.findViewById(R.id.hubImage).performClick());
    Activity dest=test.waitForMonitorWithTimeout(monitor,30000);test.removeMonitor(monitor);
    assertNotNull(dest);assertTrue(dest instanceof ImageToolboxHubActivity);
    test.runOnMainSync(()->{dest.finish();hub.finish();});
 }
}
