package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;import android.net.*;import android.widget.*;
public class UtilitySuiteActivity extends BaseActivity{
 static final int PICK_SHARE=7010,PICK_INTEGRITY=7011;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_utility_suite);
 findViewById(R.id.utilityFiles).setOnClickListener(v->startActivity(new Intent(this,UniversalFileHubActivity.class)));
 findViewById(R.id.utilityIntegrity).setOnClickListener(v->pick(PICK_INTEGRITY));
 findViewById(R.id.utilityShare).setOnClickListener(v->pick(PICK_SHARE));
 findViewById(R.id.utilitySafety).setOnClickListener(v->startActivity(new Intent(this,SafetyHubActivity.class)));
 findViewById(R.id.utilityDocumentLab).setOnClickListener(v->startActivity(new Intent(this,DocumentLabActivity.class)));
 findViewById(R.id.utilityAdvanced).setOnClickListener(v->startActivity(new Intent(this,AdvancedToolsActivity.class)));
 findViewById(R.id.utilityNextGen).setOnClickListener(v->startActivity(new Intent(this,NextGenToolsActivity.class)));
 }
 void pick(int req){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,req);}
 @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(c!=RESULT_OK||d==null)return;Uri u=d.getData();Class<?> cl=r==PICK_SHARE?SecureShareActivity.class:FileIntegrityActivity.class;Intent i=new Intent(this,cl);i.setData(u);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(i);}
}