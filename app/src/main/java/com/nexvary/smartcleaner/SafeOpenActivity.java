package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.net.*;import android.text.*;import android.widget.*;import java.util.concurrent.*;
public class SafeOpenActivity extends BaseActivity{
 TextView out;Uri uri;final ExecutorService ex=Executors.newSingleThreadExecutor();
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_safe_open);out=findViewById(R.id.safeOpenResult);uri=getIntent().getData();findViewById(R.id.safeOpenContinue).setOnClickListener(v->UniversalFileRouter.open(this,uri));findViewById(R.id.safeOpenIntegrity).setOnClickListener(v->{android.content.Intent i=new android.content.Intent(this,FileIntegrityActivity.class);i.setData(uri);startActivity(i);});findViewById(R.id.safeOpenContinue).setEnabled(false);
 findViewById(R.id.safeOpenIntegrity).setEnabled(false);
 ex.execute(()->{try{SafeOpenAnalyzer.Result r=SafeOpenAnalyzer.analyze(this,uri);String lvl=r.score>=60?getString(R.string.high_risk):(r.score>=30?getString(R.string.review_risk):getString(R.string.low_risk));String s=lvl+"\n"+getString(R.string.risk_score,r.score)+"\n"+r.name+"\nType: "+r.ext+" / "+r.magic+"\n\n• "+TextUtils.join("\n• ",r.reasons);runOnUiThread(()->{out.setText(s);
 findViewById(R.id.safeOpenContinue).setEnabled(true);
 findViewById(R.id.safeOpenIntegrity).setEnabled(true);});}catch(Exception e){runOnUiThread(()->out.setText(getString(R.string.open_failed)));}});}
 @Override protected void onDestroy(){super.onDestroy();ex.shutdownNow();}
}