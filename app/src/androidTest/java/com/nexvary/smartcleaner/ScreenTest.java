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
 void capture(Activity a,String name)throws Exception{
    test.waitForIdleSync();
    Bitmap[] buf=new Bitmap[1];
    test.runOnMainSync(()->{
        View v=a.getWindow().getDecorView();
        buf[0]=Bitmap.createBitmap(v.getWidth(),v.getHeight(),Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(buf[0]));
    });
    File dir=new File(ctx.getFilesDir(),"lab/"+a.getResources().getConfiguration().getLocales().get(0).getLanguage());dir.mkdirs();
    try(OutputStream out=new FileOutputStream(new File(dir,name+".png"))){
        assertTrue(buf[0].compress(Bitmap.CompressFormat.PNG,95,out));
    }
    buf[0].recycle();
 }
 @Test public void upgrade155()throws Exception{
    SharedPreferences p=ctx.getSharedPreferences("file_hub",0);
    org.junit.Assume.assumeTrue(new File(ctx.getFilesDir(),"vault/upgrade155.nxv").isFile());
    assertTrue(p.getBoolean("frequency",false));assertFalse(FileHubStore.fav(ctx).isEmpty());
    ByteArrayOutputStream out=new ByteArrayOutputStream();
    assertEquals("قبل.pdf",VaultCrypto.store().load(new File(ctx.getFilesDir(),"vault/upgrade155.nxv"),out)[0]);
    assertArrayEquals(new byte[]{1,5,5},out.toByteArray());
 }
 @Test public void screens()throws Exception{
    assertFalse(PasscodeStore.configured(ctx));
    SharedPreferences p=ctx.getSharedPreferences("file_hub",0);
    String prev=p.getString("ui_language","");boolean frequency=p.getBoolean("frequency",false);
    try{
    for(String lang:new String[]{"ar","en"}){
        p.edit().putString("ui_language",lang).putBoolean("frequency",false).commit();
        AllInOneHubActivity a=(AllInOneHubActivity)open(AllInOneHubActivity.class);
        assertEquals(lang,a.getResources().getConfiguration().getLocales().get(0).getLanguage());
        for(int i=0;i<5;i++){
            int index=i;
            test.runOnMainSync(()->((LinearLayout)a.findViewById(R.id.tabBar)).getChildAt(index).performClick());
            assertEquals(i,a.tab);capture(a,ToolRegistry.EN[i]);
        }
        test.runOnMainSync(()->((EditText)a.findViewById(R.id.toolSearch)).setText("PDF"));
        capture(a,"Search");
        test.runOnMainSync(()->{a.onBackPressed();assertEquals(4,a.tab);a.onBackPressed();assertEquals(0,a.tab);a.finish();});
        for(Class<?> cls:new Class<?>[]{FileVaultActivity.class,LocalBackupActivity.class,VirusScanActivity.class,UniversalFileHubActivity.class}){
            Activity x=open(cls);capture(x,cls.getSimpleName());test.runOnMainSync(x::finish);
        }
        File png=new File(ctx.getFilesDir(),"sample.png");
        try(OutputStream out=new FileOutputStream(png)){BitmapFactory.decodeResource(ctx.getResources(),R.drawable.ic_images_emerald).compress(Bitmap.CompressFormat.PNG,100,out);}
        SessionGuard.unlocked=true;
        Activity editor=test.startActivitySync(new Intent(ctx,ImageToolsActivity.class).setData(android.net.Uri.fromFile(png)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        capture(editor,"ImageToolsActivity");test.runOnMainSync(editor::finish);
    }
    }finally{p.edit().putString("ui_language",prev).putBoolean("frequency",frequency).commit();}
 }
 @Test public void routes()throws Exception{
    SharedPreferences p=ctx.getSharedPreferences("file_hub",0);
    String prev=p.getString("ui_language","");boolean frequency=p.getBoolean("frequency",false);
    class Monitor extends Instrumentation.ActivityMonitor {
        Intent last;
        @Override public Instrumentation.ActivityResult onStartActivity(Intent i){
            last=i;return new Instrumentation.ActivityResult(Activity.RESULT_CANCELED,null);
        }
    }
    try{
    for(String lang:new String[]{"ar","en"}){
        p.edit().putString("ui_language",lang).putBoolean("frequency",false).commit();
        AllInOneHubActivity a=(AllInOneHubActivity)open(AllInOneHubActivity.class);
        Monitor m=new Monitor();test.addMonitor(m);
        try{
            for(boolean search:new boolean[]{false,true})for(ToolRegistry.Tool t:ToolRegistry.ALL){
                test.runOnMainSync(()->{
                    if(search)((EditText)a.findViewById(R.id.toolSearch)).setText(t.label(lang.equals("ar")));
                    else if(a.tab!=t.tab)a.select(t.tab);
                    TextView b=a.findViewById(R.id.toolResults).findViewWithTag(t.id);
                    assertNotNull(t.id,b);assertTrue(b.isShown());
                    assertTrue(b.getText().toString().contains(t.label(lang.equals("ar"))));
                    m.last=null;assertTrue(b.performClick());assertNotNull(t.id,m.last);
                    if(t.mime.isEmpty())assertEquals(t.target.getName(),m.last.getComponent().getClassName());
                    else assertEquals(Intent.ACTION_OPEN_DOCUMENT,m.last.getAction());
                });
            }
        }finally{test.removeMonitor(m);test.runOnMainSync(a::finish);}
    }
    }finally{p.edit().putString("ui_language",prev).putBoolean("frequency",frequency).commit();}
 }
 @Test public void imageDestination(){
    AllInOneHubActivity a=(AllInOneHubActivity)open(AllInOneHubActivity.class);
    Instrumentation.ActivityMonitor m=test.addMonitor(ImageProActivity.class.getName(),null,false);
    test.runOnMainSync(()->{a.select(2);a.findViewById(R.id.toolResults).findViewWithTag("image_pro").performClick();});
    Activity dest=test.waitForMonitorWithTimeout(m,30000);test.removeMonitor(m);
    assertTrue(dest instanceof ImageProActivity);test.runOnMainSync(()->{dest.finish();a.finish();});
 }
}
