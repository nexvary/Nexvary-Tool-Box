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
        double scale=width>0?(double)width/w:Math.min(1,Math.sqrt(8000000d/w/h));
        int tw=Math.max(1,(int)Math.round(w*scale)),th=Math.max(1,(int)Math.round(h*scale));
        if((long)tw*th>12000000||Math.max(tw,th)>16000)throw new IllegalArgumentException();
        decoder.setTargetSize(tw,th);
    });
    dir.mkdirs();File tmp=File.createTempFile("image-",".part",dir);
    try{
        if(format==Bitmap.CompressFormat.JPEG&&b.hasAlpha()){
            Bitmap flat=Bitmap.createBitmap(b.getWidth(),b.getHeight(),Bitmap.Config.ARGB_8888);
            Canvas canvas=new Canvas(flat);canvas.drawColor(Color.WHITE);canvas.drawBitmap(b,0,0,null);b.recycle();b=flat;
        }
        try(OutputStream out=new FileOutputStream(tmp)){if(!b.compress(format,quality,out))throw new IOException();}
        BitmapFactory.Options check=new BitmapFactory.Options();check.inJustDecodeBounds=true;
        BitmapFactory.decodeFile(tmp.getPath(),check);
        if(check.outWidth!=b.getWidth()||check.outHeight!=b.getHeight())throw new IOException();
        File target=new File(dir,UUID.randomUUID()+"."+extension);Files.move(tmp.toPath(),target.toPath());return target;
    }finally{tmp.delete();b.recycle();}
 }
}
