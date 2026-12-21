package com.nexvary.smartcleaner;
import android.app.*;
import android.content.*;
import android.content.res.Configuration;
import android.view.*;
import android.widget.*;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.*;
import java.util.*;
import org.junit.*;
import static org.junit.Assert.*;

/** Android view measurement, not an interactive pass or a physical device test. */
public class MatrixTest {
 final Instrumentation test=InstrumentationRegistry.getInstrumentation();
 final Context ctx=test.getTargetContext();
 @Test public void measure()throws Exception{
    File evidence=new File(ctx.getFilesDir(),"matrix.csv");
    try(PrintWriter out=new PrintWriter(evidence)){
        out.println("lang,widthDp,orientation,font,theme,scope,measuredWidthPx,measuredHeightPx,direction");
        for(String lang:new String[]{"ar","en"})for(int w:new int[]{320,360,412,600})
        for(boolean landscape:new boolean[]{false,true})for(float scale:new float[]{1,1.25f,1.3f,1.5f,1.75f,2})
        for(boolean dark:new boolean[]{false,true}){
            Configuration cfg=new Configuration(ctx.getResources().getConfiguration());
            cfg.fontScale=scale;cfg.setLocale(new Locale(lang));
            cfg.screenWidthDp=w;cfg.screenHeightDp=landscape?300:800;
            cfg.orientation=landscape?Configuration.ORIENTATION_LANDSCAPE:Configuration.ORIENTATION_PORTRAIT;
            cfg.uiMode=(cfg.uiMode&~Configuration.UI_MODE_NIGHT_MASK)|(dark?Configuration.UI_MODE_NIGHT_YES:Configuration.UI_MODE_NIGHT_NO);
            Context local=new ContextThemeWrapper(ctx.createConfigurationContext(cfg),R.style.Theme_NexvarySmartCleaner);
            test.runOnMainSync(()->{
                View page=LayoutInflater.from(local).inflate(R.layout.activity_all_in_one_hub,null);
                LinearLayout tabs=page.findViewById(R.id.tabBar);
                for(int i=0;i<5;i++)tabs.addView(AllInOneHubActivity.tabLabel(local,i),new LinearLayout.LayoutParams(0,-1,1));
                page.setLayoutDirection(cfg.getLayoutDirection());UiPolish.styleTree(page);
                int width=UiPolish.dp(page,w),height=UiPolish.dp(page,cfg.screenHeightDp);
                page.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(height,View.MeasureSpec.EXACTLY));
                page.layout(0,0,width,height);
                View search=page.findViewById(R.id.toolSearch);
                for(int i=0;i<5;i++){
                    TextView b=(TextView)tabs.getChildAt(i);
                    assertTrue(b.getWidth()>=UiPolish.dp(b,48));assertTrue(b.getHeight()>=UiPolish.dp(b,48));
                    assertTrue(lang+" "+w+" "+b.getText(),b.getLayout().getEllipsisCount(0)==0&&b.getLayout().getLineWidth(0)<=b.getWidth()+1);
                    assertEquals(i==0?0:Integer.signum(b.getLeft()-tabs.getChildAt(i-1).getLeft()),i==0?0:lang.equals("ar")?-1:1);
                }
                out.println(lang+","+w+","+(landscape?"landscape":"portrait")+","+scale+","+(dark?"night":"day")+",search + five tab labels,"+search.getWidth()+","+search.getHeight()+","+page.getLayoutDirection());
                out.flush();
                assertTrue(search.getHeight()>=UiPolish.dp(page,48));assertTrue(search.getWidth()>0&&search.getWidth()<=width);
                assertEquals(lang.equals("ar")?1:0,page.getLayoutDirection());
            });
        }
    }
 }
 @Test public void deleteConfirmation()throws Exception{
    assertFalse(PasscodeStore.configured(ctx));assertTrue(ctx.getPackageName().endsWith(".internal"));
    File sample=File.createTempFile("sample-",".bin",ctx.getExternalFilesDir(null));
    byte[] data=new byte[]{42,22,11};java.nio.file.Files.write(sample.toPath(),data);
    SessionGuard.unlocked=true;
    AppFileShredderActivity a=(AppFileShredderActivity)test.startActivitySync(new Intent(ctx,AppFileShredderActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    try{
        test.runOnMainSync(()->{
            for(int i=0;i<a.list.getChildCount();i++){
                TextView v=(TextView)a.list.getChildAt(i);
                if(v.getText().toString().startsWith(sample.getName())){assertTrue(v.performLongClick());return;}
            }
            fail("No sample");
        });
        test.waitForIdleSync();
        assertArrayEquals(data,java.nio.file.Files.readAllBytes(sample.toPath()));
        UiAutomation ui=test.getUiAutomation();
        android.accessibilityservice.AccessibilityServiceInfo info=ui.getServiceInfo();
        info.flags|=android.accessibilityservice.AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS;
        ui.setServiceInfo(info);
        boolean cancelled=false;
        for(int attempt=0;attempt<60&&!cancelled;attempt++){
            android.os.SystemClock.sleep(250);
            android.view.accessibility.AccessibilityNodeInfo window=ui.getRootInActiveWindow();
            if(window==null||!ctx.getPackageName().contentEquals(window.getPackageName()))continue;
            if(window.findAccessibilityNodeInfosByText(sample.getName()).isEmpty())continue;
            for(android.view.accessibility.AccessibilityNodeInfo button:window.findAccessibilityNodeInfosByViewId("android:id/button2")){
                cancelled=button.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK);
                break;
            }
        }
        assertTrue("Cancel on the synthetic confirmation dialog",cancelled);
        test.waitForIdleSync();
        new JourneyTest().waitFor("dialog dismissed",a::hasWindowFocus);
        assertFalse(a.isFinishing());assertArrayEquals(data,java.nio.file.Files.readAllBytes(sample.toPath()));
    }finally{test.runOnMainSync(a::finish);sample.delete();}
 }
}
