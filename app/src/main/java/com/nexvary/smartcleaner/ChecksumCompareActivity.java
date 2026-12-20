package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;import android.net.*;import android.widget.*;import java.util.concurrent.*;
public class ChecksumCompareActivity extends BaseActivity{
 static final int A=9101,B=9102;Uri a,b;TextView out;final ExecutorService ex=Executors.newSingleThreadExecutor();
 @Override protected void onCreate(Bundle x){super.onCreate(x);setContentView(R.layout.activity_checksum_compare);out=findViewById(R.id.compareResult);findViewById(R.id.pickFileA).setOnClickListener(v->pick(A));findViewById(R.id.pickFileB).setOnClickListener(v->pick(B));}
 void pick(int r){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,r);}
 @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(c!=RESULT_OK||d==null)return;if(r==A)a=d.getData();else if(r==B)b=d.getData();if(a!=null&&b!=null)compare();}
 void compare(){out.setText(R.string.comparing);ex.execute(()->{try{String ha=FileTypeUtils.sha256(this,a),hb=FileTypeUtils.sha256(this,b);String s=(ha.equals(hb)?getString(R.string.files_identical):getString(R.string.files_different))+"\n\nA:\n"+ha+"\n\nB:\n"+hb;runOnUiThread(()->out.setText(s));}catch(Exception e){runOnUiThread(()->out.setText(getString(R.string.open_failed)+": "+e.getMessage()));}});}
 @Override protected void onDestroy(){super.onDestroy();ex.shutdownNow();}
}