package com.nexvary.smartcleaner;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.BitmapDrawable;
import android.net.Uri;
import android.widget.*;
import java.io.*;
import org.junit.*;
import static org.junit.Assert.*;

/** Use the actual screens and synthetic inputs only. */
public class Outputs157Test {
    final JourneyTest lab=new JourneyTest();
    final Context c=lab.c;
    final Instrumentation i=lab.test;
    @Before public void setup(){lab.setup();}
    @After public void clear(){lab.cleanup();}
    @Test public void pageLimitsAndPayload()throws Exception{
        Uri pdf=lab.sample("pages.pdf","application/pdf","mixed157.pdf");
        String before=FileTypeUtils.sha256(c,pdf);
        PdfReaderActivity a=lab.open(PdfReaderActivity.class,pdf);
        try{
            i.runOnMainSync(()->{
                assertEquals(2,a.renderer.getPageCount());
                for(int k=0;k<2;k++){
                    a.findViewById(R.id.pdfNext).performClick();assertEquals(1,a.index);
                    assertEquals(a.getString(R.string.page_of,2,2),a.status.getText().toString());
                }
                for(int k=0;k<2;k++){
                    a.findViewById(R.id.pdfPrev).performClick();assertEquals(0,a.index);
                    assertEquals(a.getString(R.string.page_of,1,2),a.status.getText().toString());
                }
            });
        }finally{lab.close(a);}
        assertEquals(before,FileTypeUtils.sha256(c,pdf));
        QrPayloadAnalyzerActivity q=lab.open(QrPayloadAnalyzerActivity.class,null);
        try{
            i.runOnMainSync(()->{
                q.input.setText(" ");q.findViewById(R.id.analyzeQrPayload).performClick();
                assertEquals(q.getString(R.string.enter_qr_payload),q.out.getText().toString());
                q.input.setText("https://example.org/a");
                for(int k=0;k<2;k++){
                    q.findViewById(R.id.analyzeQrPayload).performClick();
                    assertTrue(q.out.getText().toString().contains("example.org"));
                }
            });
        }finally{lab.close(q);}
    }
    @Test public void compareAndInspect()throws Exception{
        Uri x=lab.sample("one.pdf","application/pdf","1.pdf"),y=lab.sample("two.pdf","application/pdf","2.pdf");
        String ha=FileTypeUtils.sha256(c,x),hb=FileTypeUtils.sha256(c,y);
        assertNotEquals(ha,hb);
        FileIntegrityActivity f=lab.open(FileIntegrityActivity.class,x);
        try{lab.waitFor("SHA-256",()->f.out.getText().toString().contains(ha));}finally{lab.close(f);}
        ChecksumCompareActivity a=lab.open(ChecksumCompareActivity.class,null);
        try{
            i.runOnMainSync(()->{
                a.onActivityResult(a.A,Activity.RESULT_CANCELED,null);assertNull(a.a);
                a.onActivityResult(a.A,Activity.RESULT_OK,new Intent().setData(x));
                a.onActivityResult(a.B,Activity.RESULT_OK,new Intent().setData(x));
            });
            lab.waitFor("equal",()->a.out.getText().toString().startsWith(a.getString(R.string.files_identical)));
            i.runOnMainSync(()->a.onActivityResult(a.B,Activity.RESULT_OK,new Intent().setData(y)));
            lab.waitFor("different",()->a.out.getText().toString().startsWith(a.getString(R.string.files_different))&&a.out.getText().toString().contains(hb));
        }finally{lab.close(a);}
        assertEquals(ha,FileTypeUtils.sha256(c,x));assertEquals(hb,FileTypeUtils.sha256(c,y));
    }
    @Test public void colorMetrics()throws Exception{
        Uri u=lab.sample("metrics.png","image/png","test.png");
        String before=FileTypeUtils.sha256(c,u);
        Intent data=new Intent().setData(u);
        HistogramActivity h=lab.open(HistogramActivity.class,null);
        try{
            i.runOnMainSync(()->{
                h.onActivityResult(h.PICK,0,null);
                h.onActivityResult(h.PICK,-1,data);
            });
            lab.waitFor("image analysis complete",()->h.image.getDrawable()!=null);
            i.runOnMainSync(()->{
                Bitmap plot=((BitmapDrawable)h.image.getDrawable()).getBitmap();
                assertEquals(768,plot.getWidth());assertEquals(360,plot.getHeight());
                boolean peak=false;
                for(int x=0;x<768;x++)if(plot.getPixel(x,180)==Color.WHITE)peak=true;
                assertTrue(peak);
            });
        }finally{lab.close(h);}
        ColorPaletteActivity a=lab.open(ColorPaletteActivity.class,null);
        try{
            i.runOnMainSync(()->{
                a.onActivityResult(a.PICK,0,null);
                a.onActivityResult(a.PICK,-1,data);
            });
            lab.waitFor("image analysis complete",()->a.box.getChildCount()>0);
            i.runOnMainSync(()->{
                assertTrue(a.box.getChildCount()>0&&a.box.getChildCount()<=8);
                Bitmap red=Bitmap.createBitmap(10,10,Bitmap.Config.ARGB_8888);red.eraseColor(Color.RED);
                a.analyze(red);assertEquals(1,a.box.getChildCount());
                assertEquals("#E00000",((TextView)a.box.getChildAt(0)).getText().toString());
            });
        }finally{lab.close(a);}
        assertEquals(before,FileTypeUtils.sha256(c,u));
    }
    @Test public void mediaOutput()throws Exception{
        Uri u=lab.sample("frame.mp4","video/mp4","lab.mp4");
        String before=FileTypeUtils.sha256(c,u);
        VideoFrameActivity v=lab.open(VideoFrameActivity.class,u);
        try{
            i.runOnMainSync(()->{
                v.sec.setText("");v.findViewById(R.id.extractFrame).performClick();
                assertEquals(v.getString(R.string.open_failed),v.status.getText().toString());
                v.sec.setText("1");v.findViewById(R.id.extractFrame).performClick();
                assertTrue(v.status.getText().toString().contains(".jpg"));
            });
            File[] files=new File(c.getExternalFilesDir(null),"Frames").listFiles();
            assertNotNull(files);boolean found=false;
            for(File f:files)if(v.status.getText().toString().contains(f.getName())){
                Bitmap frame=BitmapFactory.decodeFile(f.getPath());
                assertEquals(160,frame.getWidth());assertEquals(96,frame.getHeight());found=true;
            }
            assertTrue(found);
        }finally{lab.close(v);}
        AudioTrimActivity a=lab.open(AudioTrimActivity.class,u);
        try{
            i.runOnMainSync(()->{a.startSec.setText("0");a.endSec.setText("1");a.findViewById(R.id.runTrim).performClick();});
            lab.waitFor("trim",()->a.status.getText().toString().contains(".m4a"));
        }finally{lab.close(a);}
        AudioConvertActivity b=lab.open(AudioConvertActivity.class,u);
        try{
            i.runOnMainSync(()->b.findViewById(R.id.remuxM4a).performClick());
            lab.waitFor("remux",()->b.status.getText().toString().contains(".m4a"));
        }finally{lab.close(b);}
        assertEquals(before,FileTypeUtils.sha256(c,u));
    }
}
