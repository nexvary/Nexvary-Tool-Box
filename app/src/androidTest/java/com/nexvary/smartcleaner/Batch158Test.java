package com.nexvary.smartcleaner;

import android.graphics.*;
import android.net.Uri;
import java.io.*;
import java.util.*;
import org.junit.*;
import static org.junit.Assert.*;

/** Opt in to five transforms of each of 1000 distinct synthetic images on accelerated runners. */
public class Batch158Test {
    final Integrity157Test lab=new Integrity157Test();
    @Before public void setup()throws Exception{lab.isolate();}
    @After public void cleanup(){lab.cleanup();}
    @Test public void convertAndReopen()throws Exception{
        Set<String> originals=new HashSet<>();
        int operations=0;
        for(int i=0;i<1000;i++){
            File f=new File(lab.dir,"عينة-"+i+".bin");
            int w=48+2*(i%30),h=36+2*(i%19);
            Bitmap b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
            b.eraseColor(Color.rgb(i/16,i%256,255-i%238));
            Bitmap.CompressFormat fmt=new Bitmap.CompressFormat[]{Bitmap.CompressFormat.PNG,Bitmap.CompressFormat.JPEG,Bitmap.CompressFormat.WEBP}[i%3];
            if(i%3==0)b.setPixel(0,0,Color.TRANSPARENT);
            try(OutputStream o=new FileOutputStream(f)){assertTrue(b.compress(fmt,95,o));}
            b.recycle();
            Uri u=Uri.fromFile(f);
            String sha=FileTypeUtils.sha256(lab.c,u);
            assertTrue(originals.add(sha));
            for(int width:new int[]{w,w/2,w+2,32,96}){
                File output=ImageBatch.convert(lab.c,u,lab.dir,width,Bitmap.CompressFormat.PNG,100,"png");
                Bitmap reopened=BitmapFactory.decodeFile(output.getPath());
                assertNotNull(reopened);
                assertEquals(width,reopened.getWidth());
                assertEquals(Math.round(h*(double)width/w),reopened.getHeight());
                if(i%3==0&&w==width)assertEquals(0,Color.alpha(reopened.getPixel(0,0)));
                reopened.recycle();assertTrue(output.delete());operations++;
            }
            assertEquals(sha,FileTypeUtils.sha256(lab.c,u));assertTrue(f.delete());
        }
        assertEquals(1000,originals.size());assertEquals(5000,operations);
    }
}
