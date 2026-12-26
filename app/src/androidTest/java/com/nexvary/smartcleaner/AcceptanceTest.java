package com.nexvary.smartcleaner;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import org.junit.*;
import static org.junit.Assert.*;
import androidx.test.platform.app.InstrumentationRegistry;

/** Exercises callbacks with files in a disposable profile, including negative cases. */
public class AcceptanceTest {
 final JourneyTest lab=new JourneyTest();
 final Context c=lab.c;
 @Before public void before(){lab.setup();}
 @After public void after(){lab.cleanup();}
 @Test public void backupRejectionAndPreview() throws Exception {
    File f=new File(c.getCacheDir(),"synthetic.nvb");
    byte[] original=BackupCodec.encode(Collections.singletonMap("frequency",true),VaultCrypto.key("unrelated-test-alias"));
    for(String locale:new String[]{"ar","en"}){
        lab.language(locale);
        LocalBackupActivity a=lab.open(LocalBackupActivity.class,null);
        Map<String,?> saved=a.prefs.getAll();
        for(int i=0;i<3;i++){
            int code=i==2?5:4;
            try(OutputStream stream=new FileOutputStream(f)){
                stream.write(i==2?"{\"fav\":[],\"test\":true}".getBytes("UTF-8"):i==1?Arrays.copyOf(original,12):original);
            }
            lab.test.runOnMainSync(()->a.onActivityResult(code,Activity.RESULT_OK,new Intent().setData(Uri.fromFile(f))));
            String expected=code==5?a.getString(R.string.legacy_note)+" · 2":Issue158.report(a,new IOException());
            lab.waitFor("preview or rejection",()->a.status.getText().toString().equals(expected));
            assertEquals(saved,a.prefs.getAll());
        }
        lab.close(a);
    }
 }
 @Test public void readers()throws Exception{
    File txt=new File(c.getCacheDir(),"book.txt"),epub=new File(c.getCacheDir(),"book.epub");
    String value="نص محلي 123";
    try(PrintWriter writer=new PrintWriter(txt)){writer.print(value);}
    try(ZipOutputStream z=new ZipOutputStream(new FileOutputStream(epub))){
        z.putNextEntry(new ZipEntry("mimetype"));z.write("application/epub+zip".getBytes());z.closeEntry();
        z.putNextEntry(new ZipEntry("OEBPS/chapter.xhtml"));z.write(("<html><body>"+value+"</body></html>").getBytes("UTF-8"));z.closeEntry();
    }
    for(String locale:new String[]{"ar","en"}){
        lab.language(locale);
        TextReaderActivity a=lab.open(TextReaderActivity.class,Uri.fromFile(txt));
        lab.waitFor("TXT",()->a.body.getText().toString().contains(value));lab.close(a);
        EpubReaderActivity b=lab.open(EpubReaderActivity.class,Uri.fromFile(epub));
        lab.waitFor("EPUB",()->((TextView)b.findViewById(R.id.officeBody)).getText().toString().contains(value));lab.close(b);
    }
 }
 @Test public void apkSignals(){
    assertEquals(0,new HashDatabase(c).size());
    ApkRiskScanner engine=new ApkRiskScanner(c);
    ApkRiskResult result=engine.scan(new MediaItem(Uri.fromFile(new File(c.getApplicationInfo().sourceDir)),"test.apk",0,0,"",""));
    assertTrue(result.reasons.contains(c.getString(R.string.risk_empty)));
    assertFalse("SAFE".equals(result.verdict));
    ApkRiskResult bad=engine.scan(new MediaItem(Uri.fromFile(new File(c.getCacheDir(),"missing.apk")),"missing.apk",0,0,"",""));
    assertEquals("UNKNOWN",bad.verdict);assertTrue(bad.reasons.contains(c.getString(R.string.risk_unknown)));
 }
 @Test public void scanHandoff()throws Exception{
    for(String lang:new String[]{"ar","en"}){
        lab.language(lang);
        Uri picture=lab.sample("camera.png","image/png",null);
        DocumentScannerActivity scanner=lab.fromCard(DocumentScannerActivity.class,"document_scanner",null);
        ImageToolsActivity editor=lab.follow(ImageToolsActivity.class,()->{
            scanner.captureUri=picture;
            scanner.onActivityResult(8701,Activity.RESULT_OK,null);
        });
        assertEquals(picture,editor.uri);assertTrue(scanner.isFinishing());
        lab.test.runOnMainSync(()->editor.findViewById(R.id.saveJpeg).performClick());
        assertTrue(editor.isFinishing());
        assertTrue(editor.status.getText().toString().contains(".jpg"));
    }
 }
 @Test public void settingsFileRoundTrip()throws Exception{
    for(String lang:new String[]{"ar","en"}){
        lab.language(lang);
        LocalBackupActivity a=lab.open(LocalBackupActivity.class,null);
        File f=new File(c.getCacheDir(),"prefs-"+lang+"-"+java.util.UUID.randomUUID()+".nvb");
        boolean old=a.prefs.getBoolean("frequency",false);
        boolean exists=a.prefs.contains("frequency");
        try{
            a.prefs.edit().putBoolean("frequency",true).commit();
            lab.test.runOnMainSync(()->a.onActivityResult(1,Activity.RESULT_OK,new Intent().setData(Uri.fromFile(f))));
            lab.waitFor("saved",()->a.status.getText().toString().equals(a.getString(R.string.export_ok)));
            a.prefs.edit().putBoolean("frequency",false).commit();
            Map<String,Object> map=BackupCodec.decode(java.nio.file.Files.readAllBytes(f.toPath()),VaultCrypto.key("NEXVARY_SETTINGS_1"));
            assertEquals(lang,map.get("ui_language"));
            lab.test.runOnMainSync(()->a.apply(map));
            lab.waitFor("restored",()->a.prefs.getBoolean("frequency",false));
        }finally{
            f.delete();
            if(exists)a.prefs.edit().putBoolean("frequency",old).commit();else a.prefs.edit().remove("frequency").commit();
            lab.close(a);
        }
    }
 }
}
