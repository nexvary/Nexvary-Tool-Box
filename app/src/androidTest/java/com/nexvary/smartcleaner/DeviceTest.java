package com.nexvary.smartcleaner;
import android.app.*;
import android.content.*;
import android.content.res.Configuration;
import android.graphics.*;
import android.net.Uri;
import android.widget.*;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.*;
import java.util.*;
import org.junit.*;
import static org.junit.Assert.*;
import com.tom_roush.pdfbox.text.PDFTextStripper;

public class DeviceTest {
 final Instrumentation test=InstrumentationRegistry.getInstrumentation();
 final Context ctx=test.getTargetContext();
 File tmp;
 @Before public void setup()throws Exception{
    assertTrue(ctx.getPackageName().endsWith(".internal"));
    tmp=java.nio.file.Files.createTempDirectory(ctx.getCacheDir().toPath(),"test-").toFile();
 }
 @After public void clean()throws IOException{if(tmp!=null)ArchiveIO.discard(tmp);}
 Uri input(String name)throws Exception{
    File f=new File(tmp,name);
    try(InputStream in=test.getContext().getAssets().open(name);OutputStream out=new FileOutputStream(f)){
        ArchiveIO.copy(in,out,1000000);
    }
    return Uri.fromFile(f);
 }
 @Test public void localizedResources(){
    for(String lang:new String[]{"ar","en"}){
        Configuration cfg=new Configuration(ctx.getResources().getConfiguration());cfg.setLocale(new Locale(lang));
        Context local=ctx.createConfigurationContext(cfg);
        assertEquals("@Nexvary",local.getString(R.string.nexvary_x_handle));
        assertEquals("@NexvaryInc",local.getString(R.string.nexvary_youtube_handle));
        String quality=local.getString(R.string.batch_image_desc);assertTrue(quality.contains("80%"));assertFalse(quality.contains("80%%"));
        assertNotNull(local.getResources().getFont(R.font.kufi));assertNotNull(local.getResources().getFont(R.font.amiri));
    }
 }
 @Test public void keyStoreRoundTrip()throws Exception{
    for(String name:new String[]{"بحث.pdf","ملف.pdf","ملف.pdf","مِلَفّ طويل.pdf"}){
        byte[] data=new byte[68000];new Random(name.hashCode()+tmp.list().length).nextBytes(data);
        File file=new File(tmp,UUID.randomUUID()+".nvy");
        VaultCrypto.store().save(new ByteArrayInputStream(data),file,name,"application/pdf");
        ByteArrayOutputStream actual=new ByteArrayOutputStream();
        assertEquals(name,VaultCrypto.store().load(file,actual)[0]);assertArrayEquals(data,actual.toByteArray());
    }
    Map<String,Object> m=new HashMap<>();m.put("frequency",true);m.put("fav",new HashSet<>(Arrays.asList("أ","ب")));
    assertEquals(m,BackupCodec.decode(BackupCodec.encode(m,VaultCrypto.key("lab-settings")),VaultCrypto.key("lab-settings")));
 }
 @Test public void readableMerge()throws Exception{
    File file=PdfTools.merge(ctx,new Uri[]{input("1.pdf"),input("2.pdf")},new File(tmp,"out.pdf"));
    try(var doc=PdfTools.read(ctx,Uri.fromFile(file))){
        assertEquals(2,doc.getNumberOfPages());assertEquals(500,doc.getPage(0).getMediaBox().getWidth(),0.1);
        assertEquals(600,doc.getPage(1).getMediaBox().getWidth(),0.1);
        String text=new PDFTextStripper().getText(doc);
        assertTrue(text.contains("sample 1"));assertTrue(text.indexOf("sample 2")>text.indexOf("sample 1"));
    }
 }
 @Test public void office()throws Exception{
    assertTrue(OfficeTextExtractor.extract(ctx,input("sample.docx"),"docx").contains("بحث & media"));
 }
 @Test public void audio()throws Exception{
    File file=AudioMux.save(ctx,input("tone.m4a"),500000,1500000);
    android.media.MediaMetadataRetriever probe=new android.media.MediaMetadataRetriever();
    try{probe.setDataSource(file.getPath());assertEquals(1000,Long.parseLong(probe.extractMetadata(9)),60);}
    finally{probe.release();}
 }
 @Test public void pages()throws Exception{
    StringBuilder b=new StringBuilder();while(b.length()<7600)b.append("نص عربي English ");
    File file=new File(tmp,"text.pdf");
    int pages=TextPages.write(new ByteArrayInputStream(b.substring(0,7600).getBytes("UTF-8")),file);
    assertTrue(pages>1);assertEquals(pages,PdfTools.pageCount(ctx,Uri.fromFile(file)));
    try{TextPages.write(new ByteArrayInputStream(new byte[500001]),new File(tmp,"bad.pdf"));fail();}catch(IOException expected){}
 }
 @Test public void unknown(){
    assertEquals(0,new HashDatabase(ctx).size());
    ApkRiskResult result=new ApkRiskScanner(ctx).scan(new MediaItem(Uri.fromFile(new File(tmp,"missing")),"test.apk",0,0,"",""));
    assertEquals("UNKNOWN",result.verdict);
 }
 @Test public void photo()throws Exception{
    File img=new File(tmp,"test.png");
    try(OutputStream out=new FileOutputStream(img)){Bitmap.createBitmap(400,200,Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG,100,out);}
    File output=ImageBatch.convert(ctx,Uri.fromFile(img),tmp,100,Bitmap.CompressFormat.PNG,100,"png");
    Bitmap b=BitmapFactory.decodeFile(output.getPath());assertEquals(100,b.getWidth());assertEquals(50,b.getHeight());assertTrue(b.hasAlpha());
 }
}
