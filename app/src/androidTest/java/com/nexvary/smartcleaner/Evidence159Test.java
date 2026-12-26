package com.nexvary.smartcleaner;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.widget.TextView;
import java.io.*;
import java.util.*;
import org.junit.*;
import static org.junit.Assert.*;

/** Isolated Android fixtures. No external recipient, dialer or live files. */
public class Evidence159Test {
    final Flow159Test h=new Flow159Test();
    final JourneyTest j=h.lab;
    final Context c=h.c;
    @Before public void start(){j.setup();}
    @After public void end(){j.cleanup();}
    Intent capture(Runnable action){
        List<Intent> calls=new ArrayList<>();
        Instrumentation.ActivityMonitor m=new Instrumentation.ActivityMonitor(){
            @Override public Instrumentation.ActivityResult onStartActivity(Intent intent){
                calls.add(new Intent(intent));
                return new Instrumentation.ActivityResult(Activity.RESULT_CANCELED,null);
            }
        };
        h.i.addMonitor(m);
        try{h.i.runOnMainSync(action);assertEquals(1,calls.size());return calls.get(0);}
        finally{h.i.removeMonitor(m);}
    }
    Intent tap(Activity a,int id){return capture(()->assertTrue(a.findViewById(id).performClick()));}
    @Test public void contact(){
        EmergencyShieldActivity a=j.open(EmergencyShieldActivity.class,null);
        String name=TrustedContactStore.name(c),number=TrustedContactStore.phone(c);
        try{
            h.i.runOnMainSync(()->{a.name.setText("Lab");a.phone.setText("000000");});
            h.click(a,R.id.saveTrusted);
            assertEquals("Lab",TrustedContactStore.name(c));assertEquals("000000",TrustedContactStore.phone(c));
            Intent dial=tap(a,R.id.callTrusted);
            assertEquals(Intent.ACTION_DIAL,dial.getAction());assertEquals("tel:000000",dial.getDataString());
            h.click(a,R.id.emergencyMode);assertEquals(a.getString(R.string.emergency_steps),a.guide.getText().toString());
        }finally{TrustedContactStore.save(c,name,number);j.close(a);}
        BankingSafetyActivity b=j.open(BankingSafetyActivity.class,null);
        try{Intent d=tap(b,R.id.dialEmergency);assertEquals(Intent.ACTION_DIAL,d.getAction());assertNull(d.getData());}
        finally{j.close(b);}
    }
    Intent send(Intent chooser){
        assertEquals(Intent.ACTION_CHOOSER,chooser.getAction());
        Intent inner=chooser.getParcelableExtra(Intent.EXTRA_INTENT);
        assertNotNull(inner);assertEquals(Intent.ACTION_SEND,inner.getAction());return inner;
    }
    @Test public void sharing()throws Exception{
        SecuritySnapshotActivity a=j.open(SecuritySnapshotActivity.class,null);
        try{
            h.i.runOnMainSync(()->a.out.setText(""));
            h.click(a,R.id.refreshSnapshot);assertTrue(a.out.length()>0);
            Intent message=send(tap(a,R.id.shareSnapshot));
            assertEquals("text/plain",message.getType());
            assertTrue(message.getStringExtra(Intent.EXTRA_TEXT).startsWith(a.getString(R.string.snapshot_privacy)));
            assertFalse(message.hasExtra(Intent.EXTRA_STREAM));
        }finally{j.close(a);}
        Uri u=j.sample("lab159.png","image/png","test.png");
        String sha=FileTypeUtils.sha256(c,u);
        SecureShareActivity b=j.open(SecureShareActivity.class,u);
        try{
            j.waitFor("verified digest",()->b.out.getText().toString().contains(sha));
            Intent file=send(tap(b,R.id.shareAfterCheck));
            assertEquals(u,(Uri)file.getParcelableExtra(Intent.EXTRA_STREAM));
            assertEquals(1,file.getFlags()&3);assertEquals("image/png",file.getType());
        }finally{j.close(b);}
        assertEquals(sha,FileTypeUtils.sha256(c,u));
    }
    @Test public void routes()throws Exception{
        Uri u=j.sample("lab-router.png","image/png","test.png");
        String sha=FileTypeUtils.sha256(c,u);
        SafeOpenActivity a=j.open(SafeOpenActivity.class,u);
        try{
            j.waitFor("analysis",()->a.findViewById(R.id.safeOpenContinue).isEnabled());
            Intent check=tap(a,R.id.safeOpenIntegrity);
            assertEquals(FileIntegrityActivity.class.getName(),check.getComponent().getClassName());assertEquals(u,check.getData());
            Intent view=tap(a,R.id.safeOpenContinue);
            assertEquals(ImagePreviewActivity.class.getName(),view.getComponent().getClassName());assertEquals(u,view.getData());
            String[] ext={"pdf","epub","docx","txt","zip","mp4","m4a","png"};
            Class<?>[] types={PdfReaderActivity.class,EpubReaderActivity.class,OfficeReaderActivity.class,TextReaderActivity.class,ZipManagerActivity.class,VideoPlayerActivity.class,AudioPlayerActivity.class,ImagePreviewActivity.class};
            for(int k=0;k<types.length;k++){
                Uri input=Uri.fromFile(new File(c.getCacheDir(),"routing."+ext[k]));
                Intent route=capture(()->UniversalFileRouter.open(a,input));
                assertEquals(types[k].getName(),route.getComponent().getClassName());
                assertEquals(input,route.getData());assertEquals(1,route.getFlags()&3);
            }
        }finally{j.close(a);}
        assertEquals(sha,FileTypeUtils.sha256(c,u));
    }
    void output(Activity a,int id,TextView status,String folder,String mime,int w,int height){
        File dir=new File(c.getExternalFilesDir(null),folder);
        Set<String> before=new HashSet<>();
        if(dir.list()!=null)Collections.addAll(before,dir.list());
        h.click(a,id);
        j.waitFor("new image "+mime,()->{
            File[] list=dir.listFiles();if(list==null)return false;
            for(File file:list)if(!before.contains(file.getName())&&status.getText().toString().contains(file.getAbsolutePath()))return true;
            return false;
        });
        BitmapFactory.Options opts=new BitmapFactory.Options();
        int count=0;
        for(File file:Objects.requireNonNull(dir.listFiles())){
            if(before.contains(file.getName()))continue;
            Bitmap decoded=BitmapFactory.decodeFile(file.getPath(),opts);
            assertNotNull(decoded);assertEquals(mime,opts.outMimeType);
            assertEquals(w,decoded.getWidth());assertEquals(height,decoded.getHeight());decoded.recycle();count++;
        }
        assertEquals(1,count);
    }
    @Test public void images()throws Exception{
        Uri u=j.sample("lab-image.png","image/png","test.png");
        String sha=FileTypeUtils.sha256(c,u);
        ImageToolsActivity a=j.open(ImageToolsActivity.class,u);
        int w=a.bitmap.getWidth(),height=a.bitmap.getHeight();
        try{
            h.click(a,R.id.rotateImage);assertEquals(height,a.bitmap.getWidth());assertEquals(w,a.bitmap.getHeight());
            h.click(a,R.id.grayImage);
            int p=a.bitmap.getPixel(height/2,w/2);assertEquals(Color.red(p),Color.green(p),1);assertEquals(Color.green(p),Color.blue(p),1);
            output(a,R.id.saveJpeg,a.status,"Edited","image/jpeg",height,w);
            output(a,R.id.savePng,a.status,"Edited","image/png",height,w);
            output(a,R.id.cleanMetadata,a.status,"Edited","image/jpeg",height,w);
        }finally{j.close(a);}
        UniversalConverterActivity b=j.open(UniversalConverterActivity.class,null);
        try{
            h.select(b,R.id.pickConvertFile,null);assertNull(b.uri);
            h.select(b,R.id.pickConvertFile,u);assertEquals(u,b.uri);
            output(b,R.id.convertJpeg,b.status,"Converted","image/jpeg",w,height);
            output(b,R.id.convertPng,b.status,"Converted","image/png",w,height);
            output(b,R.id.convertWebp,b.status,"Converted","image/webp",w,height);
        }finally{j.close(b);}
        assertEquals(sha,FileTypeUtils.sha256(c,u));
    }
}
