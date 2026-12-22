package com.nexvary.smartcleaner;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.view.View;
import android.widget.*;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.*;
import java.util.*;
import org.junit.*;
import static org.junit.Assert.*;

/** Real Activity instances and views. External intent handoffs are intercepted, never sent. */
public class Control157Test {
    final JourneyTest lab=new JourneyTest();
    final Instrumentation i=lab.test;
    final Context c=lab.c;
    File log;
    @Before public void isolated(){
        lab.setup();log=new File(c.getFilesDir(),"controls157.tsv");
    }
    @After public void finish(){lab.cleanup();}
    void record(Activity a,String id,String result){
        try(PrintWriter w=new PrintWriter(new FileOutputStream(log,true))){
            w.println(a.getClass().getSimpleName()+"."+id+"\t"+result);
        }catch(IOException e){throw new AssertionError(e);}
    }
    void click(Activity a,int id){
        View v=a.findViewById(id);assertNotNull(v);assertTrue(v.isEnabled());assertTrue(v.performClick());
        record(a,c.getResources().getResourceEntryName(id),"activated");
    }
    @Test public void adjustments()throws Exception{
        Uri u=lab.sample("صورة.png","image/png","test.png");
        String sha=FileTypeUtils.sha256(c,u);Intent data=new Intent().setData(u);
        ImageProActivity p=lab.open(ImageProActivity.class,null);
        i.runOnMainSync(()->{
            p.onActivityResult(p.PICK,0,null);assertNull(p.bmp);
            p.onActivityResult(p.PICK,-1,data);assertNotNull(p.bmp);
            p.width.setText("96");p.height.setText("80");click(p,R.id.proResize);
            assertEquals(96,p.bmp.getWidth());assertEquals(80,p.bmp.getHeight());
            click(p,R.id.proCrop43);assertEquals(72,p.bmp.getHeight());
            click(p,R.id.proCropSquare);assertEquals(72,p.bmp.getWidth());
            Bitmap before=p.bmp.copy(Bitmap.Config.ARGB_8888,true);
            click(p,R.id.proFlipH);click(p,R.id.proFlipH);assertTrue(before.sameAs(p.bmp));
            click(p,R.id.proFlipV);click(p,R.id.proFlipV);assertTrue(before.sameAs(p.bmp));
            click(p,R.id.proBlur);click(p,R.id.proSharpen);p.overlay.setText("تجربة");click(p,R.id.proText);
            click(p,R.id.proSave);assertTrue(p.status.getText().toString().contains(".png"));
        });
        lab.close(p);
        ImageAdjustActivity a=lab.open(ImageAdjustActivity.class,null);
        i.runOnMainSync(()->{
            a.onActivityResult(a.PICK,-1,data);assertNotNull(a.bmp);
            for(int id:new int[]{R.id.adjustBrightness,R.id.adjustContrast,R.id.adjustSaturation}){
                ((SeekBar)a.findViewById(id)).setProgress(60);record(a,c.getResources().getResourceEntryName(id),"set 60");
            }
            for(int id:new int[]{R.id.adjustApply,R.id.adjustInvert,R.id.adjustSepia,R.id.adjustVignette,R.id.adjustSave})click(a,id);
            assertTrue(a.status.getText().toString().contains(".png"));
        });
        lab.close(a);
        assertEquals(sha,FileTypeUtils.sha256(c,u));
    }
    @Test public void effects()throws Exception{
        Uri u=lab.sample("art.png","image/png","test.png");String sha=FileTypeUtils.sha256(c,u);
        Intent data=new Intent().setData(u);
        BorderShadowActivity border=lab.open(BorderShadowActivity.class,null);
        i.runOnMainSync(()->{
            border.onActivityResult(border.PICK,-1,data);int w=border.bmp.getWidth();
            border.border.setProgress(10);border.shadow.setProgress(5);
            click(border,R.id.borderApply);assertTrue(border.bmp.getWidth()>w);click(border,R.id.borderSave);
            assertTrue(border.status.getText().toString().contains(".png"));
        });lab.close(border);
        FreeRotateActivity rotate=lab.open(FreeRotateActivity.class,null);
        i.runOnMainSync(()->{
            rotate.onActivityResult(rotate.PICK,-1,data);int w=rotate.bmp.getWidth();
            rotate.angle.setProgress(225);click(rotate,R.id.rotateApply);assertTrue(rotate.bmp.getWidth()>w);
            click(rotate,R.id.rotateSave);assertTrue(rotate.status.getText().toString().contains(".png"));
        });lab.close(rotate);
        PixelateActivity pix=lab.open(PixelateActivity.class,null);
        i.runOnMainSync(()->{
            pix.onActivityResult(pix.PICK,-1,data);pix.block.setProgress(8);
            click(pix,R.id.pixelApply);assertNotNull(pix.bmp);click(pix,R.id.pixelSave);
            assertTrue(pix.status.getText().toString().contains(".png"));
        });lab.close(pix);
        ColorBackgroundRemoverActivity bg=lab.open(ColorBackgroundRemoverActivity.class,null);
        i.runOnMainSync(()->{
            bg.onActivityResult(bg.PICK,-1,data);bg.tol.setProgress(3);click(bg,R.id.bgRemove);
            assertEquals(0,Color.alpha(bg.bmp.getPixel(0,0)));click(bg,R.id.bgSave);
            assertTrue(bg.status.getText().toString().contains(".png"));
        });lab.close(bg);
        assertEquals(sha,FileTypeUtils.sha256(c,u));
    }
    @Test public void art()throws Exception{
        Uri u=lab.sample("رسم.png","image/png","test.png");String sha=FileTypeUtils.sha256(c,u);
        Intent data=new Intent().setData(u);
        MemeMakerActivity meme=lab.open(MemeMakerActivity.class,null);
        i.runOnMainSync(()->{
            meme.onActivityResult(meme.PICK,-1,data);meme.top.setText("Title");meme.bottom.setText("تجربة");
            click(meme,R.id.memeApply);click(meme,R.id.memeSave);assertTrue(meme.status.getText().toString().contains(".jpg"));
        });lab.close(meme);
        WatermarkActivity mark=lab.open(WatermarkActivity.class,null);
        i.runOnMainSync(()->{
            mark.onActivityResult(mark.PICK,-1,data);mark.text.setText("test");mark.alpha.setProgress(80);
            click(mark,R.id.watermarkApply);click(mark,R.id.watermarkSave);assertTrue(mark.status.getText().toString().contains(".png"));
        });lab.close(mark);
        ColorPaletteActivity pal=lab.open(ColorPaletteActivity.class,null);
        i.runOnMainSync(()->{
            pal.onActivityResult(pal.PICK,-1,data);
        });
        lab.waitFor("palette",()->pal.box.getChildCount()>0);
        i.runOnMainSync(()->{
            assertTrue(pal.box.getChildCount()>0);assertTrue(((TextView)pal.box.getChildAt(0)).getText().toString().matches("#[0-9A-F]{6}"));
        });lab.close(pal);
        HistogramActivity hist=lab.open(HistogramActivity.class,null);
        i.runOnMainSync(()->{hist.onActivityResult(hist.PICK,-1,data);});lab.waitFor("plot",()->hist.image.getDrawable()!=null);lab.close(hist);
        CollageActivity collage=lab.open(CollageActivity.class,null);
        ClipData pair=ClipData.newRawUri("pair",u);pair.addItem(new ClipData.Item(u));
        i.runOnMainSync(()->{
            Intent clip=new Intent();clip.setClipData(pair);collage.onActivityResult(collage.PICK,-1,clip);
        });
        lab.waitFor("collage ready",()->collage.result!=null&&!collage.status.getText().toString().equals(collage.getString(R.string.working)));
        i.runOnMainSync(()->{
            assertEquals(1400,collage.result.getWidth());click(collage,R.id.collageSave);
        });
        lab.waitFor("collage saved",()->collage.status.getText().toString().contains(".jpg"));
        lab.close(collage);
        assertEquals(sha,FileTypeUtils.sha256(c,u));
    }
    @Test public void localAnalysis(){
        LinkScannerActivity link=lab.open(LinkScannerActivity.class,null);
        i.runOnMainSync(()->{
            EditText input=link.findViewById(R.id.linkInput);
            input.setText("");click(link,R.id.checkLinkButton);
            TextView out=link.findViewById(R.id.linkResult);
            assertEquals(link.getString(R.string.enter_link),out.getText().toString());
            input.setText("https://example.org");click(link,R.id.checkLinkButton);
            assertTrue(out.getText().toString().contains(link.getString(R.string.link_unknown)));
        });lab.close(link);
        ScamMessageActivity msg=lab.open(ScamMessageActivity.class,null);
        i.runOnMainSync(()->{
            msg.input.setText("urgent OTP fixture157");click(msg,R.id.analyzeMessageButton);
            assertFalse(msg.history.getText().toString().contains("fixture157"));
            click(msg,R.id.clearScamHistory);assertTrue(ScamHistoryStore.get(c).isEmpty());
        });lab.close(msg);
    }
}
