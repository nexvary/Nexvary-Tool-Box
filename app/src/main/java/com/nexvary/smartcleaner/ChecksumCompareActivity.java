package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;import android.net.*;import android.widget.*;import java.util.concurrent.*;
public class ChecksumCompareActivity extends BaseActivity{
 static final int A=9101,B=9102;Uri a,b;TextView out;final ExecutorService ex=Executors.newSingleThreadExecutor();
 @Override protected void onCreate(Bundle x){super.onCreate(x);setContentView(R.layout.activity_checksum_compare);out=findViewById(R.id.compareResult);findViewById(R.id.pickFileA).setOnClickListener(v->pick(A));findViewById(R.id.pickFileB).setOnClickListener(v->pick(B));}
 void pick(int r){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,r);}
 @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(c!=RESULT_OK||d==null||d.getData()==null)return;if(r==A)a=d.getData();else if(r==B)b=d.getData();if(a!=null&&b!=null)compare();}
 private int generation;
 private Future<?> pending;
 void compare(){
    final Uri left=a,right=b;
    final int stamp=++generation;
    if(pending!=null)pending.cancel(true);
    out.setText(R.string.comparing);
    pending=ex.submit(()->{
        try{
            String first=FileTypeUtils.sha256(this,left),second=FileTypeUtils.sha256(this,right);
            String message=getString(first.equals(second)?R.string.files_identical:R.string.files_different)
                +"\n\nA:\n"+first+"\n\nB:\n"+second;
            show(stamp,message);
        }catch(Exception error){show(stamp,getString(R.string.open_failed));}
    });
 }
 private void show(int stamp,String message){
    runOnUiThread(()->{if(stamp==generation&&!isDestroyed()&&!isFinishing())out.setText(message);});
 }
 @Override protected void onDestroy(){++generation;ex.shutdownNow();super.onDestroy();}
}