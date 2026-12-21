package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;import android.net.*;import android.widget.*;import java.util.concurrent.*;
public class SecureShareActivity extends BaseActivity{
 TextView out;Uri uri;final ExecutorService ex=Executors.newSingleThreadExecutor();
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_secure_share);out=findViewById(R.id.shareCheckResult);uri=getIntent().getData();findViewById(R.id.shareAfterCheck).setOnClickListener(v->share());ex.execute(()->{try{SafeOpenAnalyzer.Result r=SafeOpenAnalyzer.analyze(this,uri);String h=FileTypeUtils.sha256(this,uri);runOnUiThread(()->out.setText(getString(R.string.lines157,getString(R.string.risk_score,r.score),FileTypeUtils.displayName(this,uri),"SHA-256 "+h,getString(R.string.secure_share_note))));}catch(Exception e){runOnUiThread(()->out.setText(getString(R.string.open_failed)));}});}
 void share(){Intent i=new Intent(Intent.ACTION_SEND);String type=getContentResolver().getType(uri);i.setType(type==null?"application/octet-stream":type);i.putExtra(Intent.EXTRA_STREAM,uri);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(Intent.createChooser(i,getString(R.string.secure_share)));}
 @Override protected void onDestroy(){super.onDestroy();ex.shutdownNow();}
}