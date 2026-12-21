package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.net.*;import android.graphics.*;import android.provider.MediaStore;import android.widget.*;import java.io.*;
public class ImageToolsActivity extends BaseActivity{
 ImageView image;Bitmap bitmap;Uri uri;TextView status;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_image_tools);image=findViewById(R.id.imagePreview);status=findViewById(R.id.imageStatus);uri=getIntent().getData();load();
 findViewById(R.id.rotateImage).setOnClickListener(v->rotate());findViewById(R.id.grayImage).setOnClickListener(v->gray());
 findViewById(R.id.saveJpeg).setOnClickListener(v->save(Bitmap.CompressFormat.JPEG,85,"jpg"));
 findViewById(R.id.savePng).setOnClickListener(v->save(Bitmap.CompressFormat.PNG,100,"png"));
 findViewById(R.id.cleanMetadata).setOnClickListener(v->save(Bitmap.CompressFormat.JPEG,92,"clean.jpg"));}
 void load(){try{bitmap=MediaStore.Images.Media.getBitmap(getContentResolver(),uri);image.setImageBitmap(bitmap);status.setText(FileTypeUtils.displayName(this,uri)+" • "+bitmap.getWidth()+"×"+bitmap.getHeight());}catch(Exception e){status.setText(getString(R.string.open_failed)+": "+e.getMessage());}}
 boolean dirty;
 @Override public void onBackPressed(){
    if(!dirty){super.onBackPressed();return;}
    boolean ar=UiPolish.arabic(image);
    new AlertDialog.Builder(this).setMessage(ar?"تجاهل التعديلات؟":"Discard changes?")
      .setNegativeButton(android.R.string.cancel,null).setPositiveButton(android.R.string.ok,(d,w)->finish()).show();
 }
 void rotate(){if(bitmap==null)return;Matrix m=new Matrix();m.postRotate(90);bitmap=Bitmap.createBitmap(bitmap,0,0,bitmap.getWidth(),bitmap.getHeight(),m,true);dirty=true;image.setImageBitmap(bitmap);}
 void gray(){if(bitmap==null)return;Bitmap o=Bitmap.createBitmap(bitmap.getWidth(),bitmap.getHeight(),Bitmap.Config.ARGB_8888);Canvas c=new Canvas(o);Paint p=new Paint();ColorMatrix cm=new ColorMatrix();cm.setSaturation(0);p.setColorFilter(new ColorMatrixColorFilter(cm));c.drawBitmap(bitmap,0,0,p);bitmap=o;dirty=true;image.setImageBitmap(bitmap);}
 void save(Bitmap.CompressFormat f,int q,String suffix){if(bitmap==null)return;try{File d=new File(getExternalFilesDir(null),"Edited");d.mkdirs();File out=new File(d,"NEXVARY_"+System.currentTimeMillis()+"."+suffix);try(OutputStream os=new FileOutputStream(out)){if(!bitmap.compress(f,q,os))throw new IOException();}status.setText(getString(R.string.saved_to,out.getAbsolutePath()));dirty=false;if(getIntent().getBooleanExtra("scan",false))finish();}catch(Exception e){status.setText(getString(R.string.open_failed)+": "+e.getMessage());}}
}