package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;import android.net.*;import android.graphics.*;import android.graphics.pdf.PdfDocument;import android.provider.MediaStore;import android.widget.*;import java.io.*;
public class UniversalConverterActivity extends BaseActivity{
 static final int PICK=8601;TextView status;Uri uri;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_converter);status=findViewById(R.id.converterStatus);findViewById(R.id.pickConvertFile).setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,PICK);});findViewById(R.id.convertJpeg).setOnClickListener(v->image(Bitmap.CompressFormat.JPEG,"jpg"));findViewById(R.id.convertPng).setOnClickListener(v->image(Bitmap.CompressFormat.PNG,"png"));findViewById(R.id.convertWebp).setOnClickListener(v->image(Bitmap.CompressFormat.WEBP,"webp"));findViewById(R.id.convertTextPdf).setOnClickListener(v->textPdf());}
 @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(r==PICK&&c==RESULT_OK&&d!=null){uri=d.getData();status.setText(FileTypeUtils.displayName(this,uri));}}

 void image(Bitmap.CompressFormat f,String ext){
    Uri src=uri;if(src==null)return;
    work(status,()->getString(R.string.saved_to,ImageBatch.convert(this,src,new File(getExternalFilesDir(null),"Converted"),0,f,90,ext).getAbsolutePath()));
 }
 void textPdf(){
    Uri src=uri;if(src==null)return;
    new AlertDialog.Builder(this).setMessage(R.string.pdf_limit).setNegativeButton(android.R.string.cancel,null)
    .setPositiveButton(android.R.string.ok,(dialog,which)->work(status,()->{
        File dir=new File(getExternalFilesDir(null),"Converted");dir.mkdirs();
        File output=new File(dir,"text_"+java.util.UUID.randomUUID()+".pdf");
        TextPages.write(getContentResolver().openInputStream(src),output);
        return getString(R.string.saved_to,output.getAbsolutePath());
    })).show();
 }
}
