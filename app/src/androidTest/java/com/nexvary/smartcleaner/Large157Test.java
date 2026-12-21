package com.nexvary.smartcleaner;

import android.graphics.*;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.SystemClock;
import java.io.*;
import java.nio.file.Files;
import org.junit.*;
import static org.junit.Assert.*;

public class Large157Test {
    final Integrity157Test lab=new Integrity157Test();
    @Before public void setup()throws Exception{lab.isolate();}
    @After public void discard(){lab.cleanup();}
    @Test public void sampledAndOriented()throws Exception{
        for(int width:new int[]{4000,6000,8000,12000}){
            Uri u=lab.fixture("camera"+width+".jpg");
            File src=new File(u.getPath());
            int h=width==6000?4000:width*3/4;
            ExifInterface exif=new ExifInterface(src.getPath());
            boolean rotate=width==4000||width==8000;
            if(rotate){
                exif.setAttribute(ExifInterface.TAG_ORIENTATION,"6");
                exif.saveAttributes();
            }
            String hash=FileTypeUtils.sha256(lab.c,u);
            long start=SystemClock.elapsedRealtime();
            File f=ImageBatch.convert(lab.c,u,lab.dir,240,Bitmap.CompressFormat.JPEG,85,"jpg");
            Bitmap out=BitmapFactory.decodeFile(f.getPath());
            assertEquals(240,out.getWidth());assertEquals(rotate?240*width/h:240*h/width,out.getHeight());out.recycle();
            lab.timing("jpeg"+width,start);
            assertEquals(hash,FileTypeUtils.sha256(lab.c,u));
        }
    }
    @Test public void mixed()throws Exception{
        Uri a=lab.fixture("mixed157.pdf"),b=lab.fixture("2.pdf");
        File f=new File(lab.c.getFilesDir(),"mixed-result.pdf");
        Files.deleteIfExists(f.toPath());
        String before=FileTypeUtils.sha256(lab.c,a);
        PdfTools.merge(lab.c,new Uri[]{a,b},f);
        assertEquals(3,PdfTools.pageCount(lab.c,Uri.fromFile(f)));
        assertEquals(before,FileTypeUtils.sha256(lab.c,a));
        File target=new File(lab.dir,"reject.pdf");
        try{PdfTools.merge(lab.c,new Uri[]{a,lab.fixture("protected157.pdf")},target);fail("Protected PDF");}
        catch(IOException expected){assertFalse(target.exists());}
    }
    @Test public void searchReaders()throws Exception{
        File f=new File(lab.dir,"book.epub");
        try(java.util.zip.ZipOutputStream z=new java.util.zip.ZipOutputStream(new FileOutputStream(f))){
            z.putNextEntry(new java.util.zip.ZipEntry("chapter.xhtml"));
            z.write("<p>NEXVARY &amp; تجربة</p>".getBytes("UTF-8"));
        }
        Uri book=Uri.fromFile(f),pdf=lab.fixture("mixed157.pdf");
        assertTrue(DocumentSearch.epub(lab.c,book).contains("& تجربة"));
        JourneyTest j=new JourneyTest();
        PdfTextSearchActivity p=j.open(PdfTextSearchActivity.class,null);
        try{
            j.test.runOnMainSync(()->{p.uri=pdf;p.query.setText("nexvary");p.findViewById(R.id.runPdfSearch).performClick();});
            j.waitFor("PDF text",()->p.out.getText().toString().contains("NEXVARY"));
        }finally{j.close(p);}
        EpubSearchActivity e=j.open(EpubSearchActivity.class,null);
        try{
            j.test.runOnMainSync(()->{e.uri=book;e.q.setText("تجربة");e.findViewById(R.id.runEpubSearch).performClick();});
            j.waitFor("EPUB text",()->e.out.getText().toString().contains("NEXVARY"));
        }finally{j.close(e);}
        try(java.util.zip.ZipOutputStream z=new java.util.zip.ZipOutputStream(new FileOutputStream(f))){
            z.putNextEntry(new java.util.zip.ZipEntry("chapter.xhtml"));
            for(int i=0;i<513;i++)z.write(new byte[8192]);
        }
        try{DocumentSearch.epub(lab.c,book);fail("Oversize chapter");}catch(IOException expected){}
    }
}
