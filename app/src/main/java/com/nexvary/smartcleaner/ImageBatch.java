package com.nexvary.smartcleaner;
import android.graphics.*;
import android.content.*;
import android.net.Uri;
import java.io.*;
import java.util.*;
import java.nio.file.Files;

final class ImageBatch {
 static File convert(Context ctx,Uri uri,File dir,int width,Bitmap.CompressFormat format,int quality,String extension)throws IOException{
    Bitmap b=ImageDecoder.decodeBitmap(ImageDecoder.createSource(ctx.getContentResolver(),uri),(decoder,info,src)->{
        decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
        int w=info.getSize().getWidth(),h=info.getSize().getHeight();
        int tw,th;
        if(width>0){
            // Round exactly even for half-pixel ratios such as 61.5.
            long height=((long)h*width+w/2L)/w;
            if(height>16000)throw new IllegalArgumentException();
            tw=width;th=(int)Math.max(1L,height);
        }else{
            double scale=Math.min(1,Math.sqrt(8000000d/w/h));
            tw=Math.max(1,(int)Math.round(w*scale));
            th=Math.max(1,(int)Math.round(h*scale));
        }
        if((long)tw*th>12000000||Math.max(tw,th)>16000)throw new IllegalArgumentException();
        decoder.setTargetSize(tw,th);
    });
    dir.mkdirs();
    try{
        if(format==Bitmap.CompressFormat.JPEG&&b.hasAlpha()){
            Bitmap flat=Bitmap.createBitmap(b.getWidth(),b.getHeight(),Bitmap.Config.ARGB_8888);
            Canvas canvas=new Canvas(flat);canvas.drawColor(Color.WHITE);canvas.drawBitmap(b,0,0,null);b.recycle();b=flat;
        }
        File target=new File(dir,UUID.randomUUID()+"."+extension);
        publish(b,format,quality,target);
        return target;
    }finally{b.recycle();}
 }

 static Bitmap editor(Context ctx,Uri uri)throws IOException{
    return ImageDecoder.decodeBitmap(ImageDecoder.createSource(ctx.getContentResolver(),uri),(decoder,info,src)->{
        decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
        decoder.setMutableRequired(true);
        int w=info.getSize().getWidth(),h=info.getSize().getHeight();
        double limit=Math.min(6000000d,Runtime.getRuntime().maxMemory()/32d);
        double scale=Math.min(1,Math.min(8192d/Math.max(w,h),Math.sqrt(limit/w/h)));
        if(scale<1)decoder.setTargetSize(Math.max(1,(int)(w*scale)),Math.max(1,(int)(h*scale)));
    });
 }

 static void publish(Bitmap b,Bitmap.CompressFormat format,int quality,File target)throws IOException{
    File tmp=File.createTempFile("image-",".part",target.getParentFile());
    try{
        try(OutputStream out=new FileOutputStream(tmp)){if(!b.compress(format,quality,out))throw new IOException();}
        BitmapFactory.Options check=new BitmapFactory.Options();check.inJustDecodeBounds=true;
        BitmapFactory.decodeFile(tmp.getPath(),check);
        if(check.outWidth!=b.getWidth()||check.outHeight!=b.getHeight())throw new IOException();
        if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
        Files.move(tmp.toPath(),target.toPath());
    }finally{tmp.delete();}
 }
}
