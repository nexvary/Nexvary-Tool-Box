package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.net.*;import android.widget.*;import java.io.*;import java.util.concurrent.*;
public class TextReaderActivity extends BaseActivity{
 TextView title,body;final ExecutorService ex=Executors.newSingleThreadExecutor();
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_office_reader);title=findViewById(R.id.officeTitle);body=findViewById(R.id.officeBody);Uri u=getIntent().getData();title.setText(FileTypeUtils.displayName(this,u));ex.execute(()->{try{BufferedReader r=new BufferedReader(new InputStreamReader(getContentResolver().openInputStream(u)));StringBuilder s=new StringBuilder();String l;int chars=0;while((l=r.readLine())!=null&&chars<1000000){s.append(l).append('\n');chars+=l.length();}r.close();runOnUiThread(()->body.setText(s.toString()));}catch(Exception e){runOnUiThread(()->body.setText(getString(R.string.open_failed)+": "+e.getMessage()));}});}
}