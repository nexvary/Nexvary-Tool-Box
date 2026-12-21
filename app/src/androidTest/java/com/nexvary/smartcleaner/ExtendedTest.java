package com.nexvary.smartcleaner;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.SystemClock;
import java.io.*;
import java.util.*;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.*;
import static org.junit.Assert.*;

public final class ExtendedTest {
 final Instrumentation test=InstrumentationRegistry.getInstrumentation();
 final Context c=test.getTargetContext();
 @Before public void isolated(){
    assertTrue(c.getPackageName().endsWith(".internal"));assertFalse(PasscodeStore.configured(c));
 }
 @Test public void largeDocument()throws Exception{
    StringBuilder text=new StringBuilder("BEGIN-701 ");
    while(text.length()<100000)text.append("alpha beta 01234567 ");
    text.append(" MIDDLE-802 ");
    while(text.length()<200001)text.append("abc def 1234567890 ");
    text.append(" END-903");
    File output=new File(c.getCacheDir(),"large-lab.pdf");
    if(output.exists())assertTrue(output.delete());
    long start=SystemClock.elapsedRealtime();
    int pages=TextPages.write(new ByteArrayInputStream(text.toString().getBytes("UTF-8")),output);
    try(PrintWriter w=new PrintWriter(new File(c.getFilesDir(),"lab-pdf.txt"))){
        w.println("UTF16="+text.length()+" pages="+pages+" ms="+(SystemClock.elapsedRealtime()-start)+" bytes="+output.length());
    }
    assertTrue(pages>20);assertEquals(pages,PdfTools.pageCount(c,Uri.fromFile(output)));
 }
 @Test public void qrButton()throws Exception{
    SessionGuard.unlocked=true;
    QrGeneratorActivity a=(QrGeneratorActivity)test.startActivitySync(new Intent(c,QrGeneratorActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    try{
        String value="مستند عربي 2026";
        test.runOnMainSync(()->{a.input.setText(value);a.findViewById(R.id.generateQr).performClick();});
        Bitmap[] bmp=new Bitmap[1];
        for(int i=0;i<100&&bmp[0]==null;i++){SystemClock.sleep(200);test.runOnMainSync(()->bmp[0]=a.bitmap);}
        assertNotNull(bmp[0]);int[] pixels=new int[900*900];bmp[0].getPixels(pixels,0,900,0,0,900,900);
        assertEquals(value,QrPixels.read(pixels,900,900).getText());
        test.runOnMainSync(()->a.input.setText("changed"));assertNull(a.bitmap);
    }finally{test.runOnMainSync(a::finish);}
 }
 @Test public void appSettings()throws Exception{
    SessionGuard.unlocked=true;
    LocalBackupActivity a=(LocalBackupActivity)test.startActivitySync(new Intent(c,LocalBackupActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    SharedPreferences prefs=a.prefs;
    boolean hadFrequency=prefs.contains("frequency"), old=prefs.getBoolean("frequency",false);
    Set<String> previous=prefs.contains("fav")?new HashSet<>(prefs.getStringSet("fav",null)):null;
    try{
        Map<String,Object> input=new HashMap<>();input.put("fav",new HashSet<>(Arrays.asList("simulation","بحث.pdf")));input.put("frequency",true);
        var key=VaultCrypto.key("NEXVARY_SETTINGS_1");
        Map<String,Object> restored=BackupCodec.decode(BackupCodec.encode(input,key),key);
        test.runOnMainSync(()->a.apply(restored));
        for(int i=0;i<100&&!input.get("fav").equals(prefs.getStringSet("fav",null));i++)SystemClock.sleep(100);
        assertTrue(prefs.getBoolean("frequency",false));assertEquals(input.get("fav"),prefs.getStringSet("fav",null));
    }finally{SharedPreferences.Editor clean=prefs.edit().remove("frequency").remove("fav");if(previous!=null)clean.putStringSet("fav",previous);if(hadFrequency)clean.putBoolean("frequency",old);clean.commit();test.runOnMainSync(a::finish);}
 }
 @Test public void sessionTimeout()throws Exception{
    SessionGuard.unlocked=true;
    Activity a=test.startActivitySync(new Intent(c,AllInOneHubActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    test.runOnMainSync(()->a.moveTaskToBack(true));test.waitForIdleSync();
    SystemClock.sleep(34000);assertFalse(SessionGuard.unlocked);
    test.runOnMainSync(a::finish);
 }
}
