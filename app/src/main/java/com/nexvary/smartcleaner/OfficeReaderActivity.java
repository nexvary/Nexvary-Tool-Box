package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.net.*;import android.widget.*;import java.util.concurrent.*;
public class OfficeReaderActivity extends BaseActivity{
 TextView title,body;final ExecutorService ex=Executors.newSingleThreadExecutor();
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_office_reader);title=findViewById(R.id.officeTitle);body=findViewById(R.id.officeBody);Uri u=getIntent().getData();String n=FileTypeUtils.displayName(this,u);title.setText(n);String ext=FileTypeUtils.ext(n);body.setText(R.string.reading_document);ex.execute(()->{try{String t=OfficeTextExtractor.extract(this,u,ext);runOnUiThread(()->body.setText(t));}catch(Exception e){runOnUiThread(()->body.setText(getString(R.string.open_failed)+": "+e.getMessage()));}});}
 @Override protected void onDestroy(){super.onDestroy();ex.shutdownNow();}
}