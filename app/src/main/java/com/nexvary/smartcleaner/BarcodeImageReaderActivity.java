package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;import android.net.*;import android.graphics.*;import android.provider.MediaStore;import android.widget.*;
import com.google.zxing.*;import com.google.zxing.common.HybridBinarizer;
public class BarcodeImageReaderActivity extends BaseActivity{
 static final int PICK=9901;TextView out;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_barcode_reader);out=findViewById(R.id.barcodeResult);findViewById(R.id.pickBarcodeImage).setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("image/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,PICK);});}
 @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(r!=PICK||c!=RESULT_OK||d==null)return;decode(d.getData());}
 void decode(Uri u){try{Bitmap b=MediaStore.Images.Media.getBitmap(getContentResolver(),u);int w=b.getWidth(),h=b.getHeight();int[]p=new int[w*h];b.getPixels(p,0,w,0,0,w,h);RGBLuminanceSource src=new RGBLuminanceSource(w,h,p);Result r=new MultiFormatReader().decode(new BinaryBitmap(new HybridBinarizer(src)));out.setText("Format: "+r.getBarcodeFormat()+"\n\n"+r.getText());}catch(Exception e){out.setText(R.string.no_barcode_found);}}
}