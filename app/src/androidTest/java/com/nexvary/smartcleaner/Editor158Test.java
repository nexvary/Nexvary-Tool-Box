package com.nexvary.smartcleaner;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.Bundle;
import android.widget.*;
import java.io.*;
import java.util.*;
import org.junit.*;
import static org.junit.Assert.*;

/** Use the real card, pickup control and result callback. Only the external picker is intercepted. */
public class Editor158Test {
    final Journeys158Test suite=new Journeys158Test();
    final JourneyTest j=suite.lab;
    final Instrumentation i=j.test;
    Uri source,bad;
    String sha;
    File folder;
    @Before public void setup()throws Exception{
        suite.prepare();
        source=j.sample("صورة158.png","image/png","test.png");
        Bitmap pattern=Bitmap.createBitmap(240,120,Bitmap.Config.ARGB_8888);
        for(int x=0;x<240;x++)for(int y=0;y<120;y++)pattern.setPixel(x,y,Color.rgb(x,y,100));
        try(OutputStream os=j.c.getContentResolver().openOutputStream(source,"wt")){
            assertTrue(pattern.compress(Bitmap.CompressFormat.PNG,100,os));
        }
        pattern.recycle();
        bad=j.sample("invalid158.pdf","application/pdf","1.pdf");
        sha=FileTypeUtils.sha256(j.c,source);
        folder=new File(j.c.getExternalFilesDir(null),"Image Pro");
    }
    @After public void cleanup(){suite.done();}
    void choose(Activity a,int id,Uri selection){
        Intent answer=new Intent().setData(selection);
        if(selection!=null&&a instanceof CollageActivity){
            ClipData clip=ClipData.newRawUri("lab",selection);
            clip.addItem(new ClipData.Item(selection));
            answer.setClipData(clip);
        }
        Instrumentation.ActivityMonitor m=new Instrumentation.ActivityMonitor(){
            @Override public Instrumentation.ActivityResult onStartActivity(Intent intent){
                assertEquals(Intent.ACTION_OPEN_DOCUMENT,intent.getAction());
                return new Instrumentation.ActivityResult(selection==null?0:Activity.RESULT_OK,selection==null?null:answer);
            }
        };
        i.addMonitor(m);
        try{
            i.runOnMainSync(()->assertTrue(a.findViewById(id).performClick()));
            i.waitForIdleSync();
        }finally{i.removeMonitor(m);}
    }
    Set<String> files(){
        String[] names=folder.list();
        return new HashSet<>(names==null?Collections.emptyList():Arrays.asList(names));
    }
    void check(String id,int pick,int action,int save)throws Exception{
        Class<? extends Activity> type=ToolRegistry.find(id).target.asSubclass(Activity.class);
        Activity a=suite.card(type,id);
        try{
            java.lang.reflect.Field field=type.getDeclaredField(id.equals("collage")?"result":"bmp");
            Set<String> before=files();
            choose(a,pick,null);
            assertNull(field.get(a));
            choose(a,pick,bad);
            if(a instanceof CollageActivity)j.waitFor("invalid image rejected",()->((CollageActivity)a).status.getText().toString().contains("TB-"));
            assertNull(field.get(a));
            i.runOnMainSync(()->assertTrue(a.findViewById(save).performClick()));
            assertEquals(before,files());
            choose(a,pick,source);
            j.waitFor(id,()->{
                try{return field.get(a)!=null;}catch(Exception e){throw new AssertionError(e);}
            });
            if(a instanceof CollageActivity)j.waitFor("ready",()->!((CollageActivity)a).status.getText().toString().equals(a.getString(R.string.working)));
            Bitmap original=(Bitmap)field.get(a);
            int width=original.getWidth(),height=original.getHeight();
            Bitmap copy=original.copy(Bitmap.Config.ARGB_8888,false);
            i.runOnMainSync(()->{
                if(a instanceof FreeRotateActivity)((FreeRotateActivity)a).angle.setProgress(270);
                if(a instanceof PixelateActivity)((PixelateActivity)a).block.setProgress(9);
                if(a instanceof BorderShadowActivity)((BorderShadowActivity)a).border.setProgress(12);
                if(a instanceof MemeMakerActivity)((MemeMakerActivity)a).top.setText("Test 158");
                if(a instanceof WatermarkActivity)((WatermarkActivity)a).text.setText("Test 158");
                if(action!=0)assertTrue(a.findViewById(action).performClick());
                assertTrue(a.findViewById(save).performClick());
            });
            if(a instanceof CollageActivity)j.waitFor("save",()->((CollageActivity)a).status.getText().toString().contains(".jpg"));
            Set<String> after=files();after.removeAll(before);
            assertEquals(id,1,after.size());
            File f=new File(folder,after.iterator().next());
            Bitmap got=BitmapFactory.decodeFile(f.getPath());
            assertNotNull(id,got);
            Bitmap expected=(Bitmap)field.get(a);
            assertEquals(expected.getWidth(),got.getWidth());
            assertEquals(expected.getHeight(),got.getHeight());
            if(id.equals("collage")){
                assertEquals(1400,got.getWidth());assertEquals(700,got.getHeight());
                assertTrue(Color.green(got.getPixel(350,150))>245);
                assertTrue(Color.green(got.getPixel(350,190))<30);
                assertTrue(Color.green(got.getPixel(1050,545))>245);
            }
            else assertFalse(id,copy.sameAs(expected));
            if(id.equals("free_rotate")){assertEquals(height,got.getWidth());assertEquals(width,got.getHeight());}
            if(id.equals("border_shadow"))assertTrue(got.getWidth()>width);
            if(id.equals("color_background_remover"))assertEquals(0,Color.alpha(got.getPixel(0,0)));
            if(id.equals("image_pro"))assertEquals(Math.min(width,height),got.getWidth());
            if(f.getName().endsWith(".png")){
                for(int x=0;x<got.getWidth();x+=7)for(int y=0;y<got.getHeight();y+=7)
                    assertEquals(expected.getPixel(x,y),got.getPixel(x,y));
            }
            assertEquals(sha,FileTypeUtils.sha256(j.c,source));
            Bundle b=new Bundle();
            b.putString("editor158",id+" "+got.getWidth()+"x"+got.getHeight()+" cancel-invalid-retry-save-reopen-source");
            i.sendStatus(2,b);
            got.recycle();copy.recycle();
            assertTrue(f.delete());
        }finally{j.close(a);}
    }
    @Test public void adjust()throws Exception{check("image_adjust",R.id.adjustPick,R.id.adjustInvert,R.id.adjustSave);}
    @Test public void crop()throws Exception{check("image_pro",R.id.proPick,R.id.proCropSquare,R.id.proSave);}
    @Test public void rotate()throws Exception{check("free_rotate",R.id.rotatePick,R.id.rotateApply,R.id.rotateSave);}
    @Test public void mosaic()throws Exception{check("pixelate",R.id.pixelPick,R.id.pixelApply,R.id.pixelSave);}
    @Test public void border()throws Exception{check("border_shadow",R.id.borderPick,R.id.borderApply,R.id.borderSave);}
    @Test public void alpha()throws Exception{check("color_background_remover",R.id.bgPick,R.id.bgRemove,R.id.bgSave);}
    @Test public void watermark()throws Exception{check("watermark",R.id.watermarkPick,R.id.watermarkApply,R.id.watermarkSave);}
    @Test public void meme()throws Exception{check("meme_maker",R.id.memePick,R.id.memeApply,R.id.memeSave);}
    @Test public void collage()throws Exception{check("collage",R.id.collagePick,0,R.id.collageSave);}
}
