package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;
public class CreativeProtectionActivity extends BaseActivity{
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_creative_protection);bind(R.id.creativeEmergency,EmergencyShieldActivity.class);bind(R.id.creativeAcademy,ScamAcademyActivity.class);bind(R.id.creativeQr,QrPayloadAnalyzerActivity.class);bind(R.id.creativeSession,SafeSessionActivity.class);bind(R.id.creativeClipboard,ClipboardSafetyActivity.class);bind(R.id.creativeSnapshot,SecuritySnapshotActivity.class);}
 void bind(int id,Class<?> c){findViewById(id).setOnClickListener(v->startActivity(new Intent(this,c)));}}
