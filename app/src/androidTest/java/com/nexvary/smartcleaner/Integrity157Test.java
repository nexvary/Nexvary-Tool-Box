package com.nexvary.smartcleaner;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.SystemClock;
import android.widget.*;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.*;
import java.nio.file.Files;
import java.util.*;
import org.junit.*;
import static org.junit.Assert.*;

/** Only synthetic fixtures on disposable internal test installations. */
public class Integrity157Test {
    final Instrumentation i=InstrumentationRegistry.getInstrumentation();
    final Context c=i.getTargetContext();
    File dir;
    @Before public void isolate()throws Exception{
        assertTrue(c.getPackageName().endsWith(".internal"));
        dir=Files.createTempDirectory(c.getCacheDir().toPath(),"fixture-").toFile();
    }
    @After public void cleanup(){if(dir!=null)ArchiveIO.discard(dir);}
    Uri fixture(String name)throws Exception{
        File f=new File(dir,name);
        try(InputStream in=i.getContext().getAssets().open(name);OutputStream out=new FileOutputStream(f)){
            ArchiveIO.copy(in,out,8000000);
        }
        return Uri.fromFile(f);
    }
    void timing(String label,long start)throws Exception{
        try(PrintWriter w=new PrintWriter(new FileOutputStream(new File(c.getFilesDir(),"operations.tsv"),true))){
            w.println(label+"\t"+(SystemClock.elapsedRealtime()-start)+"\t"+android.os.Debug.getPss());
        }
    }
    @Test public void archiveAndCache()throws Exception{
        File raw=new File(dir,"test.nva");
        byte[] bytes=new ContinuityTest().fixture(3);
        VaultCrypto.encrypt(new ByteArrayInputStream(bytes),raw);
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        VaultCrypto.decrypt(raw,out);assertArrayEquals(bytes,out.toByteArray());
        File dest=new File(dir,"restored");
        assertEquals(1,ArchiveIO.unpack(new ByteArrayInputStream(out.toByteArray()),dest));
        assertArrayEquals(new ContinuityTest().fixture(0),Files.readAllBytes(new File(dest,"folder/ملف.pdf").toPath()));
        File abandoned=File.createTempFile("nv-",".part",c.getCacheDir());
        File live=File.createTempFile("nv-",".part",c.getCacheDir());
        assertTrue(abandoned.setLastModified(100000));
        ((NexvaryApp)c.getApplicationContext()).sweep(200000);
        assertFalse(abandoned.exists());assertTrue(live.delete());
        try{VaultCrypto.existing("absent-alias-157");fail();}catch(java.security.UnrecoverableKeyException expected){}
    }
    @Test public void duplicateAndSimilar()throws Exception{
        Uri a=fixture("test.png");
        File original=new File(a.getPath());
        File copy=new File(dir,"نسخة.png"),different=new File(dir,"third.png");
        byte[] bytes=Files.readAllBytes(original.toPath());
        Files.write(copy.toPath(),bytes);
        bytes[0]=0;
        Files.write(different.toPath(),bytes);
        ScanResult r=new ScanResult();
        for(File f:new File[]{original,copy,different})r.all.add(new MediaItem(Uri.fromFile(f),"same.png",f.length(),0,"image/png",""));
        new MediaScanner(c).findExactDuplicates(r);assertEquals(2,r.duplicates.size());
        assertFalse(r.duplicates.contains(r.all.get(2)));
        SimilarImageFinder.populate(c.getContentResolver(),r);
        assertEquals(2,r.similarImages.size());
        CleanupSelection first=new CleanupSelection(r), second=new CleanupSelection(r);
        for(MediaItem item:r.all){assertFalse(first.checked.contains(item));first.select(item,true);assertFalse(second.checked.contains(item));}
        assertEquals(2,first.checked.size());
    }
    @Test public void batch()throws Exception{
        Uri u=fixture("test.png");String old=FileTypeUtils.sha256(c,u);
        Uri corrupt=fixture("sample.docx");
        for(int n:new int[]{1,10,50,100}){
            int ok=0,bad=0;
            long start=SystemClock.elapsedRealtime();
            for(int k=0;k<n;k++){
                boolean invalid=n>1&&k==n/2;
                try{
                    File out=ImageBatch.convert(c,invalid?corrupt:u,dir,64,Bitmap.CompressFormat.JPEG,85,"jpg");
                    assertFalse(invalid);
                    Bitmap b=BitmapFactory.decodeFile(out.getPath());
                    assertEquals(64,b.getWidth());assertEquals(64,b.getHeight());b.recycle();
                    assertTrue(out.delete());ok++;
                }catch(IOException ex){if(!invalid)throw ex;bad++;}
            }
            assertEquals(n==1?0:1,bad);assertEquals(n,ok+bad);
            assertEquals(old,FileTypeUtils.sha256(c,u));timing("batch"+n,start);
        }
    }
    @Test public void mixAndExtract()throws Exception{
        File merged=new File(c.getFilesDir(),"check157.pdf");
        if(merged.exists())assertTrue(merged.delete());
        Uri a=fixture("1.pdf"),b=fixture("2.pdf");
        long start=SystemClock.elapsedRealtime();
        PdfTools.merge(c,new Uri[]{a,b},merged);timing("merge",start);
        assertEquals(2,PdfTools.pageCount(c,Uri.fromFile(merged)));
        File single=PdfTools.exportPage(c,Uri.fromFile(merged),1,new File(dir,"page.pdf"));
        assertEquals(1,PdfTools.pageCount(c,Uri.fromFile(single)));
        File stamped=PdfTools.stamp(c,a,"تجربة",new File(dir,"stamp.pdf"));
        assertEquals(1,PdfTools.pageCount(c,Uri.fromFile(stamped)));
        try{PdfTools.merge(c,new Uri[]{a,fixture("sample.docx")},new File(dir,"bad.pdf"));fail();}
        catch(IOException expected){assertFalse(new File(dir,"bad.pdf").exists());}
    }
    @Test public void mediaProbe()throws Exception{
        Uri video=fixture("lab.mp4");
        long start=SystemClock.elapsedRealtime();
        File f=AudioMux.save(c,video,0,Long.MAX_VALUE);timing("extract",start);
        Files.copy(f.toPath(),new File(c.getFilesDir(),"check157.m4a").toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        try{AudioMux.save(c,video,100,50);fail();}catch(IOException expected){}
    }
    @Test public void signaturesAndRisk()throws Exception{
        byte[] sample=new byte[]{1,2,3};
        byte[] signature=DigitalSignatureUtils.sign(new ByteArrayInputStream(sample));
        assertTrue(DigitalSignatureUtils.verify(new ByteArrayInputStream(sample),signature));
        sample[0]=0;
        assertFalse(DigitalSignatureUtils.verify(new ByteArrayInputStream(sample),signature));
        assertEquals(0,LinkRiskAnalyzer.analyze("https://example.org").score);
        assertTrue(LinkRiskAnalyzer.analyze("http://127.0.0.1/urgent").score>0);
        assertTrue(ScamTextAnalyzer.analyze("urgent send OTP now").score>ScamTextAnalyzer.analyze("hello").score);
    }
    @Test public void passwordAndSession(){
        JourneyTest lab=new JourneyTest();
        PasswordGeneratorActivity pass=lab.open(PasswordGeneratorActivity.class,null);
        i.runOnMainSync(()->{
            pass.len.setProgress(6);pass.symbols.setChecked(true);
            assertTrue(pass.findViewById(R.id.generatePassword).performClick());assertEquals(18,pass.out.length());
            assertTrue(pass.out.getText().toString().matches(".*[^A-Za-z0-9].*"));
        });
        lab.close(pass);
        SafeSessionActivity a=lab.open(SafeSessionActivity.class,null);
        i.runOnMainSync(()->{
            assertTrue(a.findViewById(R.id.startSafeSession).performClick());assertTrue(SafeSessionStore.on(c));
            assertTrue(a.findViewById(R.id.endSafeSession).performClick());assertFalse(SafeSessionStore.on(c));
        });
        lab.close(a);
    }
}
