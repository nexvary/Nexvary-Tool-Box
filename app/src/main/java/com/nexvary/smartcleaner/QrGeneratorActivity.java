package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.graphics.*;import android.widget.*;import java.io.*;
import com.google.zxing.*;import com.google.zxing.common.BitMatrix;import com.google.zxing.qrcode.QRCodeWriter;
public class QrGeneratorActivity extends BaseActivity{
 EditText input;ImageView image;TextView out;Bitmap bitmap;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_qr_generator);input=findViewById(R.id.qrGenerateText);image=findViewById(R.id.qrGeneratedImage);out=findViewById(R.id.qrGenerateStatus);input.addTextChangedListener(new android.text.TextWatcher(){
    public void beforeTextChanged(CharSequence s,int a,int b,int c){}
    public void onTextChanged(CharSequence s,int a,int b,int c){}
    public void afterTextChanged(android.text.Editable text){bitmap=null;image.setImageDrawable(null);out.setText("");}
 });findViewById(R.id.generateQr).setOnClickListener(v->go());findViewById(R.id.saveQr).setOnClickListener(v->save());}

 void go(){
    String value=input.getText().toString();
    bitmap=null;image.setImageDrawable(null);
    if(value.isEmpty()){out.setText("");return;}
    work(out,()->{
        int[] pixels=QrPixels.encode(value,900);
        Bitmap result=Bitmap.createBitmap(pixels,900,900,Bitmap.Config.ARGB_8888);
        runOnUiThread(()->{if(!isDestroyed()&&value.equals(input.getText().toString())){
            bitmap=result;image.setImageBitmap(result);out.setText(R.string.qr_generated_offline);
        }});
        return null;
    });
 }
 void save(){
    Bitmap result=bitmap;if(result==null)return;
    work(out,()->{
        File dir=new File(getExternalFilesDir(null),"QR");dir.mkdirs();
        File target=new File(dir,"qr_"+java.util.UUID.randomUUID()+".png");
        File tmp=File.createTempFile("qr-", ".part",dir);
        try{
            try(OutputStream os=new FileOutputStream(tmp)){if(!result.compress(Bitmap.CompressFormat.PNG,100,os))throw new IOException();}
            java.nio.file.Files.move(tmp.toPath(),target.toPath());
            return getString(R.string.saved_to,target.getAbsolutePath());
        }finally{tmp.delete();}
    });
 }
}
