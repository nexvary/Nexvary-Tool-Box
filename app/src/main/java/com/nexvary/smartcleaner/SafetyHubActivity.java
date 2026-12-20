package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;import android.widget.*;
public class SafetyHubActivity extends BaseActivity{
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_safety_hub);
 bind(R.id.hubDevice,ScamShieldActivity.class);bind(R.id.hubLink,LinkScannerActivity.class);bind(R.id.hubMessage,ScamMessageActivity.class);bind(R.id.hubChecklist,BankingSafetyActivity.class);bind(R.id.hubCreative,CreativeProtectionActivity.class);
 findViewById(R.id.shareSafetyReport).setOnClickListener(v->share());}
 void bind(int id,Class<?> c){findViewById(id).setOnClickListener(v->startActivity(new Intent(this,c)));}
 void share(){String h=ScamHistoryStore.get(this);String report=getString(R.string.report_header)+"\n\n"+getString(R.string.bank_no_access_short)+"\n\n"+(h.isEmpty()?getString(R.string.no_scam_history):h);
 Intent i=new Intent(Intent.ACTION_SEND);i.setType("text/plain");i.putExtra(Intent.EXTRA_TEXT,report);startActivity(Intent.createChooser(i,getString(R.string.share_report)));}
}