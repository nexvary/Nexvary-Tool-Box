package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;import android.widget.*;
public class SecuritySnapshotActivity extends BaseActivity{
 TextView out;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_security_snapshot);out=findViewById(R.id.snapshotText);findViewById(R.id.refreshSnapshot).setOnClickListener(v->refresh());findViewById(R.id.shareSnapshot).setOnClickListener(v->share());refresh();}
 void refresh(){out.setText(SecuritySnapshot.make(this));}
 void share(){Intent i=new Intent(Intent.ACTION_SEND);i.setType("text/plain");i.putExtra(Intent.EXTRA_TEXT,getString(R.string.snapshot_privacy)+"\n\n"+SecuritySnapshot.make(this));startActivity(Intent.createChooser(i,getString(R.string.share_report)));}}
