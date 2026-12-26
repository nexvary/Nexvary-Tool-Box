package com.nexvary.smartcleaner;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.BitmapDrawable;
import android.net.Uri;
import android.widget.*;
import java.io.*;
import java.util.*;
import org.junit.*;
import static org.junit.Assert.*;

public class Pixels159Test {
    final Flow159Test h=new Flow159Test();
    final JourneyTest lab=h.lab;
    final Instrumentation i=h.i;
    final List<Uri> sources=new ArrayList<>();
    final List<String> hashes=new ArrayList<>();
    Uri bad;
    @Before public void setup()throws Exception{
        h.setup();
        bad=lab.sample("not-image.docx","application/octet-stream","sample.docx");
    }
    @After public void cleanup()throws Exception{
        try{for(int n=0;n<sources.size();n++)assertEquals(hashes.get(n),FileTypeUtils.sha256(h.c,sources.get(n)));}
        finally{h.finish();}
    }
    Uri source(int w,int color,boolean point)throws Exception{
        Uri u=lab.sample("pixels"+w+".png","image/png","test.png");
        Bitmap b=Bitmap.createBitmap(w,96,Bitmap.Config.ARGB_8888);
        b.eraseColor(color);
        if(point)b.setPixel(w/2,48,Color.WHITE);
        try(OutputStream out=h.c.getContentResolver().openOutputStream(u,"wt")){
            assertTrue(b.compress(Bitmap.CompressFormat.PNG,100,out));
        }
        b.recycle();sources.add(u);hashes.add(FileTypeUtils.sha256(h.c,u));return u;
    }
    void retry(Activity page,int id){
        h.select(page,id,null);h.select(page,id,bad);
    }
    @Test public void plots()throws Exception{
        HistogramActivity hist=h.flow.card(HistogramActivity.class,"histogram");
        try{
            retry(hist,R.id.histogramPick);
            lab.waitFor("bad input",()->hist.getString(R.string.open_failed).contentEquals(((TextView)hist.findViewById(R.id.histogramStatus)).getText()));
            for(int value:new int[]{64,192}){
                Uri u=source(120+value,Color.rgb(value,value,value),false);
                h.select(hist,R.id.histogramPick,u);
                lab.waitFor("histogram",()->hist.image.getDrawable()!=null);
                i.runOnMainSync(()->{
                    Bitmap plot=((BitmapDrawable)hist.image.getDrawable()).getBitmap();
                    assertEquals(Color.WHITE,plot.getPixel(value*3,120));
                    assertEquals(Color.BLACK,plot.getPixel(3*(value+6),120));
                });
            }
        }finally{lab.close(hist);}
        ColorPaletteActivity palette=h.flow.card(ColorPaletteActivity.class,"color_palette");
        try{
            retry(palette,R.id.palettePick);
            lab.waitFor("bad palette",()->palette.getString(R.string.open_failed).contentEquals(palette.status.getText()));
            for(int value:new int[]{64,192}){
                Uri u=source(120+value,Color.rgb(value,32,96),false);
                h.select(palette,R.id.palettePick,u);
                String expected=String.format(Locale.US,"#%02X2060",value);
                lab.waitFor("palette entry",()->palette.box.getChildCount()==1&&expected.contentEquals(((TextView)palette.box.getChildAt(0)).getText()));
            }
        }finally{lab.close(palette);}
    }
    @Test public void bordersAndRotation()throws Exception{
        BorderShadowActivity b=h.flow.card(BorderShadowActivity.class,"border_shadow");
        try{
            retry(b,R.id.borderPick);assertNull(b.bmp);
            for(int n:new int[]{4,12}){
                h.select(b,R.id.borderPick,source(152+n,Color.BLUE,false));
                i.runOnMainSync(()->{
                    b.border.setProgress(n);b.shadow.setProgress(3);
                    assertTrue(b.findViewById(R.id.borderApply).performClick());
                    int pad=n+11;
                    assertEquals(152+n+2*pad,b.bmp.getWidth());assertEquals(96+2*pad,b.bmp.getHeight());
                    assertEquals(Color.BLUE,b.bmp.getPixel(pad+1,pad+1));
                    assertEquals(Color.WHITE,b.bmp.getPixel(pad-2,pad+3));
                    assertEquals(0,Color.alpha(b.bmp.getPixel(0,0)));
                });
            }
        }finally{lab.close(b);}
        FreeRotateActivity r=h.flow.card(FreeRotateActivity.class,"free_rotate");
        try{
            retry(r,R.id.rotatePick);assertNull(r.bmp);
            for(int n:new int[]{90,270}){
                h.select(r,R.id.rotatePick,source(n,Color.GREEN,false));
                i.runOnMainSync(()->{
                    r.angle.setProgress(n);
                    assertTrue(r.findViewById(R.id.rotateApply).performClick());
                    assertEquals(96,r.bmp.getWidth());assertEquals(n,r.bmp.getHeight());
                    assertEquals(Color.GREEN,r.bmp.getPixel(40,40));
                });
            }
        }finally{lab.close(r);}
    }
    @Test public void tonal()throws Exception{
        ImageAdjustActivity a=h.flow.card(ImageAdjustActivity.class,"image_adjust");
        try{
            retry(a,R.id.adjustPick);assertNull(a.bmp);
            for(int red:new int[]{60,120}){
                h.select(a,R.id.adjustPick,source(160+red,Color.rgb(red,80,40),false));
                i.runOnMainSync(()->{
                    a.bright.setProgress(110);a.contrast.setProgress(80);a.sat.setProgress(100);
                    a.findViewById(R.id.adjustApply).performClick();
                    int pixel=a.bmp.getPixel(50,50);
                    assertEquals(red+10,Color.red(pixel),1);
                    assertEquals(90,Color.green(pixel),1);
                    a.findViewById(R.id.adjustInvert).performClick();
                    assertEquals(255-red-10,Color.red(a.bmp.getPixel(50,50)),1);
                    a.bright.setProgress(100);a.contrast.setProgress(30);a.sat.setProgress(0);
                    a.findViewById(R.id.adjustApply).performClick();
                    pixel=a.bmp.getPixel(50,50);
                    assertEquals(Color.green(pixel),Color.red(pixel),1);
                    assertEquals((.213*red+.715*80+.072*40)/2,Color.blue(pixel),2);
                    a.findViewById(R.id.adjustSepia).performClick();
                    int center=a.bmp.getPixel(100,48);
                    assertTrue(Color.red(center)>Color.green(center)&&Color.green(center)>Color.blue(center));
                    a.findViewById(R.id.adjustVignette).performClick();
                    assertEquals(center,a.bmp.getPixel(100,48));
                    assertTrue(Color.red(a.bmp.getPixel(0,0))<Color.red(center));
                });
            }
        }finally{lab.close(a);}
    }
    @Test public void resizeAndText()throws Exception{
        ImageProActivity a=h.flow.card(ImageProActivity.class,"image_pro");
        try{
            retry(a,R.id.proPick);assertNull(a.bmp);
            for(int w:new int[]{200,320}){
                h.select(a,R.id.proPick,source(w,Color.BLACK,true));
                i.runOnMainSync(()->{
                    a.width.setText("0");a.findViewById(R.id.proResize).performClick();
                    assertEquals(w,a.bmp.getWidth());
                    assertEquals(a.getString(R.string.invalid_dimensions159),a.status.getText().toString());
                    a.width.setText("160");a.height.setText("120");a.findViewById(R.id.proResize).performClick();
                    assertEquals(160,a.bmp.getWidth());assertEquals(120,a.bmp.getHeight());
                    a.findViewById(R.id.proBlur).performClick();
                    assertTrue(Color.red(a.bmp.getPixel(80,60))<100);
                    Bitmap clean=a.bmp.copy(Bitmap.Config.ARGB_8888,false);
                    a.overlay.setText("");a.findViewById(R.id.proText).performClick();
                    assertTrue(clean.sameAs(a.bmp));
                    a.overlay.setText("Lab");a.findViewById(R.id.proText).performClick();
                    assertFalse(clean.sameAs(a.bmp));assertEquals(clean.getPixel(0,0),a.bmp.getPixel(0,0));
                });
            }
        }finally{lab.close(a);}
    }
}
