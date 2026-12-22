package com.nexvary.smartcleaner;
import android.net.Uri;
import android.app.Activity;
import android.content.Intent;
import android.graphics.*;
import java.io.*;
import java.util.*;
import org.junit.*;
import static org.junit.Assert.*;

public class Exif158Test {
    @Test public void savedCopy()throws Exception{
        JourneyTest lab=new JourneyTest();lab.setup();
        MetadataEditorActivity a=lab.open(MetadataEditorActivity.class,null);
        try{
            Uri photo=lab.sample("صورة.jpg","image/jpeg","camera4000.jpg");
            String sha=FileTypeUtils.sha256(lab.c,photo);
            File dir=new File(a.getExternalFilesDir(null),"Metadata Edited");
            Set<String> before=new HashSet<>();
            if(dir.isDirectory())Collections.addAll(before,dir.list());
            lab.test.runOnMainSync(()->{
                a.onActivityResult(a.PICK,0,null);
                assertNull(a.uri);
                a.onActivityResult(a.PICK,Activity.RESULT_OK,new Intent().setData(photo));
            });
            lab.waitFor("EXIF data",()->a.uri!=null&&!a.out.getText().toString().equals(a.getString(R.string.working)));
            lab.test.runOnMainSync(()->{
                a.artist.setText("Lab158");
                a.copyright.setText("TEST");
                a.desc.setText("item");
                a.findViewById(R.id.saveMetadataCopy).performClick();
                a.findViewById(R.id.saveMetadataCopy).performClick();
            });
            lab.waitFor("EXIF result",()->a.out.getText().toString().contains("meta_"));
            int count=0;
            for(File f:dir.listFiles()){
                if(before.contains(f.getName()))continue;
                count++;
                android.media.ExifInterface meta=new android.media.ExifInterface(f.getPath());
                assertEquals("Lab158",meta.getAttribute("Artist"));
                assertEquals("TEST",meta.getAttribute("Copyright"));
                BitmapFactory.Options hints=new BitmapFactory.Options();hints.inSampleSize=16;
                Bitmap decoded=BitmapFactory.decodeFile(f.getPath(),hints);
                assertNotNull(decoded);decoded.recycle();
                assertTrue(f.delete());
            }
            assertEquals(1,count);assertEquals(sha,FileTypeUtils.sha256(lab.c,photo));
            try{a.writeCopy(lab.sample("wrong.png","image/png","test.png"),new String[]{"","",""});fail();}
            catch(IOException expected){}
        }finally{lab.close(a);lab.cleanup();}
    }
}
