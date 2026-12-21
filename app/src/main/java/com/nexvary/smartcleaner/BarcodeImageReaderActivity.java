package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;import android.net.*;import android.graphics.*;import android.provider.MediaStore;import android.widget.*;
import com.google.zxing.*;import com.google.zxing.common.HybridBinarizer;
public class BarcodeImageReaderActivity extends BaseActivity{
 static final int PICK=9901;TextView out;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_barcode_reader);out=findViewById(R.id.barcodeResult);findViewById(R.id.pickBarcodeImage).setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("image/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,PICK);});}
 @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(r!=PICK||c!=RESULT_OK||d==null)return;decode(d.getData());}

 void decode(Uri u){
    work(out,()->{
        Bitmap b=ImageDecoder.decodeBitmap(ImageDecoder.createSource(getContentResolver(),u),(decoder,info,source)->{
            decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
            decoder.setTargetSampleSize(Math.max(1,(Math.max(info.getSize().getWidth(),info.getSize().getHeight())+2047)/2048));
        });
        int w=b.getWidth(),h=b.getHeight();int[] pixels=new int[w*h];
        b.getPixels(pixels,0,w,0,0,w,h);b.recycle();
        try{
            Result r=QrPixels.read(pixels,w,h);
            return r.getBarcodeFormat()+"\n\n"+r.getText();
        }catch(NotFoundException e){return getString(R.string.no_barcode_found);}
    });
 }
}
