package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;import android.graphics.*;import android.provider.MediaStore;import android.widget.*;import java.io.*;
public class FreeRotateActivity extends BaseActivity{
 static final int PICK=12002;Bitmap bmp;ImageView image;SeekBar angle;TextView status;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_free_rotate);image=findViewById(R.id.rotateImage);angle=findViewById(R.id.rotateAngle);status=findViewById(R.id.rotateStatus);findViewById(R.id.rotatePick).setOnClickListener(v->pick());findViewById(R.id.rotateApply).setOnClickListener(v->go());findViewById(R.id.rotateSave).setOnClickListener(v->save());}
 void pick(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("image/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,PICK);}
 @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(r==PICK&&c==RESULT_OK&&d!=null)try{bmp=ImageBatch.editor(this,d.getData());image.setImageBitmap(bmp);}catch(Exception e){status.setText(R.string.open_failed);}}
 void go(){if(bmp==null)return;float a=angle.getProgress()-180;Matrix m=new Matrix();m.postRotate(a);bmp=Bitmap.createBitmap(bmp,0,0,bmp.getWidth(),bmp.getHeight(),m,true);image.setImageBitmap(bmp);status.setText(getString(R.string.rotation_applied,a));}
 void save(){if(bmp==null)return;try{File d=new File(getExternalFilesDir(null),"Image Pro");d.mkdirs();File f=new File(d,"rotated_"+System.currentTimeMillis()+".png");ImageBatch.publish(bmp,Bitmap.CompressFormat.PNG,100,f);status.setText(getString(R.string.saved_to,f.getAbsolutePath()));}catch(Exception e){status.setText(R.string.open_failed);}}
}