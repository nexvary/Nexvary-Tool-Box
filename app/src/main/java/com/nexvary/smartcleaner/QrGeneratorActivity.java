package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.graphics.*;import android.widget.*;import java.io.*;
import com.google.zxing.*;import com.google.zxing.common.BitMatrix;import com.google.zxing.qrcode.QRCodeWriter;
public class QrGeneratorActivity extends BaseActivity{
 EditText input;ImageView image;TextView out;Bitmap bitmap;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_qr_generator);input=findViewById(R.id.qrGenerateText);image=findViewById(R.id.qrGeneratedImage);out=findViewById(R.id.qrGenerateStatus);findViewById(R.id.generateQr).setOnClickListener(v->go());findViewById(R.id.saveQr).setOnClickListener(v->save());}
 void go(){try{String s=input.getText().toString();if(s.isEmpty())return;BitMatrix m=new QRCodeWriter().encode(s,BarcodeFormat.QR_CODE,900,900);bitmap=Bitmap.createBitmap(900,900,Bitmap.Config.ARGB_8888);for(int y=0;y<900;y++)for(int x=0;x<900;x++)bitmap.setPixel(x,y,m.get(x,y)?Color.BLACK:Color.WHITE);image.setImageBitmap(bitmap);out.setText(R.string.qr_generated_offline);}catch(Exception e){out.setText(getString(R.string.open_failed)+": "+e.getMessage());}}
 void save(){if(bitmap==null)return;try{File d=new File(getExternalFilesDir(null),"QR");d.mkdirs();File f=new File(d,"qr_"+System.currentTimeMillis()+".png");try(OutputStream o=new FileOutputStream(f)){bitmap.compress(Bitmap.CompressFormat.PNG,100,o);}out.setText(getString(R.string.saved_to,f.getAbsolutePath()));}catch(Exception e){out.setText(getString(R.string.open_failed)+": "+e.getMessage());}}
}