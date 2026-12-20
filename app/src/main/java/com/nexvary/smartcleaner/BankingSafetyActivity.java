package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;import android.net.*;import android.provider.*;import android.widget.*;
public class BankingSafetyActivity extends BaseActivity{
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_banking_safety);
 findViewById(R.id.openAccessibility).setOnClickListener(v->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
 findViewById(R.id.openOverlay).setOnClickListener(v->startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)));
 findViewById(R.id.openInstallSources).setOnClickListener(v->startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:"+getPackageName()))));
 findViewById(R.id.dialEmergency).setOnClickListener(v->startActivity(new Intent(Intent.ACTION_DIAL)));
 } }