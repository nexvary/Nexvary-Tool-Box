package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;import android.graphics.*;import android.provider.MediaStore;import android.net.*;import android.widget.*;import java.io.*;import java.util.*;
public class BatchResizeActivity extends BaseActivity{
 private BatchPanel advanced;
 @Override protected void onDestroy(){if(advanced!=null)advanced.destroy();super.onDestroy();}
 @Override protected void onSaveInstanceState(Bundle state){
    advanced.save(state);
    super.onSaveInstanceState(state);
 }
 static final int PICK=12007;TextView status;EditText width;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_batch_resize);status=findViewById(R.id.batchResizeStatus);width=findViewById(R.id.batchResizeWidth);findViewById(R.id.batchResizePick).setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("image/*");i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,PICK);});
 advanced=new BatchPanel(this,status,R.id.batchResizePick,R.id.batchResizeWidth);
 if(b!=null)advanced.restore(b);
 }
 @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(advanced.result(r,c,d))return;if(r!=PICK||c!=RESULT_OK||d==null)return;ArrayList<Uri>us=new ArrayList<>();if(d.getClipData()!=null)for(int i=0;i<d.getClipData().getItemCount();i++)us.add(d.getClipData().getItemAt(i).getUri());else if(d.getData()!=null)us.add(d.getData());String input=width.getText().toString();
 work(status,()->{
    int width=Integer.parseInt(input);if(width<0||width>5000)throw new IOException();
    File dir=new File(getExternalFilesDir(null),width==0?"Batch Compressed":"Batch Resize");int ok=0,failed=0;
    StringBuilder report=new StringBuilder();
    for(Uri uri:us){
        if(Thread.currentThread().isInterrupted())break;
        String result;
        try{
            result=ImageBatch.convert(this,uri,dir,width,Bitmap.CompressFormat.JPEG,width==0?80:90,"jpg").getName();
            ok++;
        }catch(Exception error){
            failed++;
            result=getString(R.string.open_failed);
        }
        report.append("\n").append(getString(R.string.batch_entry,ok+failed,result));
    }
    return getString(R.string.batch_report,ok,failed,us.size()-ok-failed)+"\n"+dir+report;
 });
 }
}
