package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;import android.graphics.*;import android.provider.MediaStore;import android.net.*;import android.widget.*;import java.io.*;import java.util.*;
public class CollageActivity extends BaseActivity{
 static final int PICK=12011;Bitmap result;ImageView image;TextView status;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_collage);image=findViewById(R.id.collageImage);status=findViewById(R.id.collageStatus);findViewById(R.id.collagePick).setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("image/*");i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,PICK);});findViewById(R.id.collageSave).setOnClickListener(v->save());}
 @Override protected void onActivityResult(int request,int code,Intent data){
    super.onActivityResult(request,code,data);
    if(request!=PICK||code!=RESULT_OK||data==null)return;
    ArrayList<Uri> images=new ArrayList<>();
    ClipData clip=data.getClipData();
    if(clip!=null){
        if(clip.getItemCount()>4){status.setText(R.string.collage_limit158);return;}
        for(int n=0;n<clip.getItemCount();n++)images.add(clip.getItemAt(n).getUri());
    }else if(data.getData()!=null)images.add(data.getData());
    if(images.isEmpty()){status.setText(R.string.open_failed);return;}
    result=null;
    image.setImageDrawable(null);
    work(status,()->{
        int cell=700,rows=(images.size()+1)/2;
        Bitmap output=Bitmap.createBitmap(cell*2,cell*rows,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(output);
        canvas.drawColor(Color.WHITE);
        Paint filter=new Paint(Paint.FILTER_BITMAP_FLAG);
        try{
            for(int n=0;n<images.size();n++){
                if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
                Bitmap item=ImageBatch.editor(this,images.get(n));
                try{
                    float scale=(float)cell/Math.max(item.getWidth(),item.getHeight());
                    float w=scale*item.getWidth(),h=scale*item.getHeight();
                    float x=n%2*cell+(cell-w)/2,y=n/2*cell+(cell-h)/2;
                    canvas.drawBitmap(item,null,new RectF(x,y,x+w,y+h),filter);
                }finally{item.recycle();}
            }
        }catch(Exception|OutOfMemoryError e){output.recycle();throw e;}
        runOnUiThread(()->{
            if(isDestroyed()){output.recycle();return;}
            result=output;image.setImageBitmap(output);
        });
        return getString(R.string.file_count,images.size(),images.size());
    });
 }
 void save(){
    Bitmap selected=result;
    if(selected==null)return;
    work(status,()->{
        File root=getExternalFilesDir(null);
        if(root==null)throw new IOException();
        File d=new File(root,"Image Pro");
        if(!d.isDirectory()&&!d.mkdirs())throw new IOException();
        File target=new File(d,"collage_"+UUID.randomUUID()+".jpg");
        ImageBatch.publish(selected,Bitmap.CompressFormat.JPEG,92,target);
        return getString(R.string.saved_to,target.getAbsolutePath());
    });
 }
}
