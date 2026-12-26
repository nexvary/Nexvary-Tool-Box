package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;import android.net.*;import android.graphics.*;import android.provider.MediaStore;import android.widget.*;import java.io.*;import java.util.*;
public class ImageProActivity extends BaseActivity{
 static final int PICK=11001;Bitmap bmp;ImageView img;EditText width,height,overlay;TextView status;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_image_pro);img=findViewById(R.id.proImage);width=findViewById(R.id.proWidth);height=findViewById(R.id.proHeight);overlay=findViewById(R.id.proOverlay);status=findViewById(R.id.proStatus);
  findViewById(R.id.proPick).setOnClickListener(v->pick());findViewById(R.id.proResize).setOnClickListener(v->resize());findViewById(R.id.proCropSquare).setOnClickListener(v->crop(1f));findViewById(R.id.proCrop43).setOnClickListener(v->crop(4f/3f));findViewById(R.id.proFlipH).setOnClickListener(v->flip(true));findViewById(R.id.proFlipV).setOnClickListener(v->flip(false));findViewById(R.id.proBlur).setOnClickListener(v->blur());findViewById(R.id.proSharpen).setOnClickListener(v->sharpen());findViewById(R.id.proText).setOnClickListener(v->text());findViewById(R.id.proSave).setOnClickListener(v->save());}
 void pick(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("image/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,PICK);}
 @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(r==PICK&&c==RESULT_OK&&d!=null)try{bmp=ImageBatch.editor(this,d.getData());show();}catch(Exception e){status.setText(R.string.open_failed);}}
 void show(){img.setImageBitmap(bmp);width.setText(String.valueOf(bmp.getWidth()));height.setText(String.valueOf(bmp.getHeight()));status.setText(getString(R.string.image_dimensions,bmp.getWidth(),bmp.getHeight()));}
 void resize(){
    if(bmp==null)return;
    try{
        int w=Integer.parseInt(width.getText().toString().trim());
        int h=Integer.parseInt(height.getText().toString().trim());
        if(w<1||h<1||w>5000||h>5000||(long)w*h>12000000L)throw new IllegalArgumentException();
        bmp=Bitmap.createScaledBitmap(bmp,w,h,true);show();
    }catch(IllegalArgumentException|OutOfMemoryError invalid){status.setText(R.string.invalid_dimensions159);}
 }
 void crop(float ratio){if(bmp==null)return;int w=bmp.getWidth(),h=bmp.getHeight(),nw=w,nh=h;if((float)w/h>ratio)nw=Math.max(1,(int)(h*ratio));else nh=Math.max(1,(int)(w/ratio));bmp=Bitmap.createBitmap(bmp,(w-nw)/2,(h-nh)/2,nw,nh);show();}
 void flip(boolean horizontal){if(bmp==null)return;Matrix m=new Matrix();m.setScale(horizontal?-1:1,horizontal?1:-1);bmp=Bitmap.createBitmap(bmp,0,0,bmp.getWidth(),bmp.getHeight(),m,true);show();}
 void blur(){if(bmp==null)return;int w=Math.max(1,bmp.getWidth()/8),h=Math.max(1,bmp.getHeight()/8);bmp=Bitmap.createScaledBitmap(Bitmap.createScaledBitmap(bmp,w,h,true),bmp.getWidth(),bmp.getHeight(),true);show();}
 void sharpen(){if(bmp==null)return;int w=bmp.getWidth(),h=bmp.getHeight();Bitmap out=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);int[]p=new int[w*h],q=new int[w*h];bmp.getPixels(p,0,w,0,0,w,h);System.arraycopy(p,0,q,0,p.length);for(int y=1;y<h-1;y++)for(int x=1;x<w-1;x++){int i=y*w+x;int c=p[i],l=p[i-1],r=p[i+1],u=p[i-w],d=p[i+w];int A=Color.alpha(c);int R=cl(5*Color.red(c)-Color.red(l)-Color.red(r)-Color.red(u)-Color.red(d));int G=cl(5*Color.green(c)-Color.green(l)-Color.green(r)-Color.green(u)-Color.green(d));int B=cl(5*Color.blue(c)-Color.blue(l)-Color.blue(r)-Color.blue(u)-Color.blue(d));q[i]=Color.argb(A,R,G,B);}out.setPixels(q,0,w,0,0,w,h);bmp=out;show();}
 int cl(int x){return Math.max(0,Math.min(255,x));}
 void text(){if(bmp==null)return;String s=overlay.getText().toString();if(s.isEmpty())return;Bitmap out=bmp.copy(Bitmap.Config.ARGB_8888,true);Canvas c=new Canvas(out);Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(Color.WHITE);p.setTextSize(Math.max(28,out.getWidth()/18f));p.setShadowLayer(4,2,2,Color.BLACK);c.drawText(s,30,out.getHeight()-50,p);bmp=out;show();}
 void save(){if(bmp==null)return;try{File d=new File(getExternalFilesDir(null),"Image Pro");d.mkdirs();File f=new File(d,"image_"+System.currentTimeMillis()+".png");ImageBatch.publish(bmp,Bitmap.CompressFormat.PNG,100,f);status.setText(getString(R.string.saved_to,f.getAbsolutePath()));}catch(Exception e){status.setText(R.string.open_failed);}}
}