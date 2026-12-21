package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.text.*;import android.widget.*;
public class QrPayloadAnalyzerActivity extends BaseActivity{
 EditText input;TextView out;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_qr_payload);input=findViewById(R.id.qrPayload);out=findViewById(R.id.qrResult);findViewById(R.id.analyzeQrPayload).setOnClickListener(v->go());}
 void go(){String s=input.getText().toString().trim();if(s.isEmpty()){out.setText(R.string.enter_qr_payload);return;}LinkRiskAnalyzer.Result r=LinkRiskAnalyzer.analyze(s);out.setText(getString(R.string.findings157,getString(R.string.risk_score,r.score),r.host==null?"":r.host,TextUtils.join("\n• ",r.reasons)));}}
