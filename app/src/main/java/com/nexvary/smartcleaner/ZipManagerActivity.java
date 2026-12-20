package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.net.*;import android.widget.*;import java.io.*;import java.util.concurrent.*;
public class ZipManagerActivity extends BaseActivity{
 TextView body,status;Uri uri;final ExecutorService ex=Executors.newSingleThreadExecutor();
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_zip_manager);body=findViewById(R.id.zipContents);status=findViewById(R.id.zipStatus);uri=getIntent().getData();findViewById(R.id.extractZip).setOnClickListener(v->extract());ex.execute(()->{try{String s=ZipTools.list(this,uri);runOnUiThread(()->body.setText(s));}catch(Exception e){runOnUiThread(()->body.setText(getString(R.string.open_failed)+": "+e.getMessage()));}});}
 void extract(){status.setText(R.string.extracting);ex.execute(()->{try{File d=new File(getExternalFilesDir(null),"Extracted/"+System.currentTimeMillis());d.mkdirs();int n=ZipTools.extract(this,uri,d);runOnUiThread(()->status.setText(getString(R.string.extracted_files,n,d.getAbsolutePath())));}catch(Exception e){runOnUiThread(()->status.setText(getString(R.string.open_failed)+": "+e.getMessage()));}});}
 @Override protected void onDestroy(){super.onDestroy();ex.shutdownNow();}
}