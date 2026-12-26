package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;import android.net.*;import android.provider.MediaStore;import android.widget.*;
public class DocumentScannerActivity extends BaseActivity{
 static final int IMPORT=16511;
 static final int CAPTURE=8701;Uri captureUri;TextView status;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_document_scanner);if(b!=null)captureUri=b.getParcelable("scan");status=findViewById(R.id.scannerStatus);findViewById(R.id.captureDocument).setOnClickListener(v->capture());
    findViewById(R.id.import165).setOnClickListener(v->{
        Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE);
        try{startActivityForResult(pick,IMPORT);}
        catch(ActivityNotFoundException absent){status.setText(R.string.open_failed);}
    });}
 @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putParcelable("scan",captureUri);}
 void capture(){
    try {
        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.DISPLAY_NAME,"NEXVARY_SCAN_"+System.currentTimeMillis()+".jpg");
        values.put(MediaStore.Images.Media.MIME_TYPE,"image/jpeg");
        values.put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/NEXVARY Scans");
        values.put(MediaStore.Images.Media.IS_PENDING,1);
        captureUri=getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values);
        if(captureUri==null)throw new java.io.IOException();
        Intent intent=new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        intent.putExtra(MediaStore.EXTRA_OUTPUT,captureUri);
        intent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivityForResult(intent,CAPTURE);
    } catch(Exception e){
        completeCapture(false,false);
    }
 }

 @Override protected void onActivityResult(int request,int result,Intent data){
    super.onActivityResult(request,result,data);
    if(request==IMPORT && result==RESULT_OK && data!=null && data.getData()!=null){
        Uri image=data.getData();
        if(!"content".equals(image.getScheme())){status.setText(R.string.open_failed);return;}
        startActivity(new Intent(this,ImageToolsActivity.class).setData(image)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION).putExtra("scan",true));
        return;
    }
    if(request==CAPTURE) completeCapture(result==RESULT_OK,result!=RESULT_OK);
 }

 private void completeCapture(boolean success,boolean cancelled){
    Uri staged=captureUri;
    captureUri=null;
    findViewById(R.id.captureDocument).setEnabled(false);
    new Thread(()->{
        boolean published=false;
        try{
            if(success && staged!=null){
                android.graphics.BitmapFactory.Options bounds = new android.graphics.BitmapFactory.Options();
                bounds.inJustDecodeBounds=true;
                try(java.io.InputStream in=getContentResolver().openInputStream(staged)){
                    android.graphics.BitmapFactory.decodeStream(in,null,bounds);
                }
                if(bounds.outWidth>0 && bounds.outHeight>0){
                    ContentValues values=new ContentValues();
                    values.put(MediaStore.Images.Media.IS_PENDING,0);
                    published=getContentResolver().update(staged,values,null,null)==1;
                }
            }
        }catch(Exception invalid){ /* Discard only this uncommitted capture. */ }
        if(!published && staged!=null){
            try{getContentResolver().delete(staged,MediaStore.MediaColumns.IS_PENDING+"=1",null);}
            catch(Exception unavailable){ /* Pending MediaStore items expire. */ }
        }
        boolean ready=published;
        runOnUiThread(()->{
            if(isDestroyed()||isFinishing())return;
            findViewById(R.id.captureDocument).setEnabled(true);
            if(cancelled){finish();return;}
            if(!ready){status.setText(R.string.open_failed);return;}
            status.setText(R.string.scan_captured);
            Intent next=new Intent(this,ImageToolsActivity.class).setData(staged);
            next.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            next.putExtra("scan",true);
            startActivity(next);
            finish();
        });
    },"camera-result").start();
 }
}
