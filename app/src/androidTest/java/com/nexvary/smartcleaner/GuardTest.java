package com.nexvary.smartcleaner;
import android.app.*;
import android.content.*;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.*;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.*;
import java.util.*;
import java.nio.file.Files;
import org.junit.*;
import static org.junit.Assert.*;

public class GuardTest {
 final Instrumentation test=InstrumentationRegistry.getInstrumentation();
 final Context c=test.getTargetContext();
 @Before public void isolated(){
    assertTrue(c.getPackageName().endsWith(".internal"));assertFalse(PasscodeStore.configured(c));
    SessionGuard.unlocked=true;
 }
 @Test public void syntheticDelete()throws Exception{
    File file=File.createTempFile("synthetic-", ".tmp",c.getExternalFilesDir(null));
    byte[] data=new byte[]{3,1,4,1,5};Files.write(file.toPath(),data);
    AppFileShredderActivity a=(AppFileShredderActivity)test.startActivitySync(new Intent(c,AppFileShredderActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    try{
        test.runOnMainSync(()->{
            for(int i=0;i<a.list.getChildCount();i++){
                TextView row=(TextView)a.list.getChildAt(i);
                if(row.getText().toString().startsWith(file.getName())){assertTrue(row.performLongClick());return;}
            }
            fail();
        });
        test.waitForIdleSync();
        UiAutomation ui=test.getUiAutomation();android.accessibilityservice.AccessibilityServiceInfo info=ui.getServiceInfo();
        info.flags|=android.accessibilityservice.AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS;ui.setServiceInfo(info);
        boolean clicked=false;
        for(int n=0;n<30&&!clicked;n++){
            SystemClock.sleep(300);
            AccessibilityNodeInfo window=ui.getRootInActiveWindow();
            if(window==null||!c.getPackageName().contentEquals(window.getPackageName()))continue;
            if(window.findAccessibilityNodeInfosByText(file.getName()).isEmpty())continue;
            for(AccessibilityNodeInfo b:window.findAccessibilityNodeInfosByViewId("android:id/button1")){
                assertArrayEquals(data,Files.readAllBytes(file.toPath()));
                clicked=b.performAction(AccessibilityNodeInfo.ACTION_CLICK);break;
            }
        }
        assertTrue("Missing file confirmation",clicked);
        for(int i=0;i<50&&file.exists();i++)SystemClock.sleep(200);
        assertFalse("Confirmed synthetic sample still exists",file.exists());
    }finally{test.runOnMainSync(a::finish);file.delete();}
 }
 @Test public void exitLocks(){
    Activity a=test.startActivitySync(new Intent(c,AllInOneHubActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    test.runOnMainSync(()->{a.findViewById(R.id.options).performClick();assertTrue(((AllInOneHubActivity)a).options.findViewById(R.id.hubExit).performClick());});
    test.waitForIdleSync();assertFalse(SessionGuard.unlocked);assertTrue(a.isFinishing());
 }
 @Test public void homeBackLocks(){
    Activity a=test.startActivitySync(new Intent(c,AllInOneHubActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    test.runOnMainSync(a::onBackPressed);test.waitForIdleSync();
    assertFalse(SessionGuard.unlocked);assertTrue(a.isFinishing());
 }
 @Test public void linkRequiresUnlock(){
    SessionGuard.unlocked=false;
    Instrumentation.ActivityMonitor m=test.addMonitor(LockActivity.class.getName(),null,false);
    c.startActivity(new Intent(c,LinkScannerActivity.class).setAction(Intent.ACTION_SEND).setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT,"https://example.invalid/").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    Activity a=test.waitForMonitorWithTimeout(m,30000);test.removeMonitor(m);assertNotNull(a);
    assertFalse(SessionGuard.unlocked);test.runOnMainSync(a::finishAffinity);
 }
 @Test public void shareRequiresUnlock(){
    SessionGuard.unlocked=false;
    Instrumentation.ActivityMonitor m=test.addMonitor(LockActivity.class.getName(),null,false);
    c.startActivity(new Intent(c,ScamMessageActivity.class).setAction(Intent.ACTION_SEND).setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT,"lab-only").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    Activity a=test.waitForMonitorWithTimeout(m,30000);test.removeMonitor(m);assertNotNull(a);
    assertFalse(SessionGuard.unlocked);test.runOnMainSync(a::finishAffinity);
 }
}
