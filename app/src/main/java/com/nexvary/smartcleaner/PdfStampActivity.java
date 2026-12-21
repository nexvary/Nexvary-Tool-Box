package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.net.*;import android.graphics.*;import android.graphics.pdf.*;import android.os.ParcelFileDescriptor;import android.widget.*;import java.io.*;
public class PdfStampActivity extends BaseActivity{
 EditText text;TextView status;Uri uri;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_pdf_stamp);text=findViewById(R.id.stampText);status=findViewById(R.id.stampStatus);uri=getIntent().getData();findViewById(R.id.applyStamp).setOnClickListener(v->go());}

 void go(){
    if(uri==null)return;String label=text.getText().toString().trim();
    work(status,()->{
        File d=new File(getExternalFilesDir(null),"PDF Tools");d.mkdirs();
        File out=PdfTools.stamp(this,uri,label.isEmpty()?"NEXVARY":label,new File(d,"stamp-"+java.util.UUID.randomUUID()+".pdf"));
        return getString(R.string.saved_to,out.getAbsolutePath());
    });
 }
}
