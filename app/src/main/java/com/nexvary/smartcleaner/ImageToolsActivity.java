package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.net.*;import android.graphics.*;import android.provider.MediaStore;import android.widget.*;import java.io.*;
public class ImageToolsActivity extends BaseActivity{
 ImageView image;Bitmap bitmap;Uri uri;TextView status;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_image_tools);image=findViewById(R.id.imagePreview);status=findViewById(R.id.imageStatus);uri=getIntent().getData();load();
 findViewById(R.id.paper165).setOnClickListener(v->{
    if(bitmap==null||filtering)return;
    new AlertDialog.Builder(this).setTitle(R.string.paper165).setItems(R.array.paper_modes165,(d,i)->paper(i==1)).show();
 });
 findViewById(R.id.rotateImage).setOnClickListener(v->rotate());findViewById(R.id.grayImage).setOnClickListener(v->gray());
 findViewById(R.id.saveJpeg).setOnClickListener(v->save(Bitmap.CompressFormat.JPEG,85,"jpg"));
 findViewById(R.id.savePng).setOnClickListener(v->save(Bitmap.CompressFormat.PNG,100,"png"));
 findViewById(R.id.cleanMetadata).setOnClickListener(v->save(Bitmap.CompressFormat.JPEG,92,"clean.jpg"));}
 void load(){try{bitmap=ImageBatch.editor(this,uri);image.setImageBitmap(bitmap);status.setText(getString(R.string.pair157,FileTypeUtils.displayName(this,uri),getString(R.string.image_dimensions,bitmap.getWidth(),bitmap.getHeight())));}catch(Exception e){status.setText(R.string.open_failed);}}
 boolean dirty,filtering;
 private final java.util.concurrent.ExecutorService filters=java.util.concurrent.Executors.newSingleThreadExecutor();
 @Override protected void onDestroy(){filters.shutdownNow();super.onDestroy();}
 private void controls(boolean enabled){
    for(int id:new int[]{R.id.rotateImage,R.id.grayImage,R.id.paper165,R.id.saveJpeg,R.id.savePng,R.id.cleanMetadata})
        findViewById(id).setEnabled(enabled);
    filtering=!enabled;
 }
 void paper(boolean binary){
    Bitmap before=bitmap;
    if(before==null||filtering)return;
    controls(false);
    status.setText(R.string.working);
    filters.execute(()->{
        Bitmap output=null;
        try{
            int w=before.getWidth(),h=before.getHeight();
            int[] pixels=new int[w*h];
            before.getPixels(pixels,0,w,0,0,w,h);
            PaperFilter.apply(pixels,w,h,binary);
            output=Bitmap.createBitmap(pixels,w,h,Bitmap.Config.ARGB_8888);
        }catch(IOException|RuntimeException|OutOfMemoryError failed){ /* Keep the loaded image. */ }
        Bitmap result=output;
        runOnUiThread(()->{
            if(isFinishing()||isDestroyed()){if(result!=null)result.recycle();return;}
            controls(true);
            if(result==null){status.setText(R.string.open_failed);return;}
            bitmap=result;
            image.setImageBitmap(result);
            dirty=true;
            status.setText(R.string.preview165);
        });
    });
 }
 @Override public void onBackPressed(){
    if(!dirty){super.onBackPressed();return;}
    boolean ar=UiPolish.arabic(image);
    new AlertDialog.Builder(this).setMessage(ar?"تجاهل التعديلات؟":"Discard changes?")
      .setNegativeButton(android.R.string.cancel,null).setPositiveButton(android.R.string.ok,(d,w)->finish()).show();
 }
 void rotate(){if(bitmap==null)return;Matrix m=new Matrix();m.postRotate(90);bitmap=Bitmap.createBitmap(bitmap,0,0,bitmap.getWidth(),bitmap.getHeight(),m,true);dirty=true;image.setImageBitmap(bitmap);}
 void gray(){if(bitmap==null)return;Bitmap o=Bitmap.createBitmap(bitmap.getWidth(),bitmap.getHeight(),Bitmap.Config.ARGB_8888);Canvas c=new Canvas(o);Paint p=new Paint();ColorMatrix cm=new ColorMatrix();cm.setSaturation(0);p.setColorFilter(new ColorMatrixColorFilter(cm));c.drawBitmap(bitmap,0,0,p);bitmap=o;dirty=true;image.setImageBitmap(bitmap);}
 void save(Bitmap.CompressFormat f,int q,String suffix){if(bitmap==null)return;try{File d=new File(getExternalFilesDir(null),"Edited");d.mkdirs();File out=new File(d,"NEXVARY_"+System.currentTimeMillis()+"."+suffix);ImageBatch.publish(bitmap,f,q,out);status.setText(getString(R.string.saved_to,out.getAbsolutePath()));dirty=false;if(getIntent().getBooleanExtra("scan",false))finish();}catch(Exception e){status.setText(R.string.open_failed);}}
}