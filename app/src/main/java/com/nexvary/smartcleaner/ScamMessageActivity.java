package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;import android.text.*;import android.widget.*;
public class ScamMessageActivity extends BaseActivity{
 EditText input;TextView result,history;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_scam_message);input=findViewById(R.id.messageInput);input.setSaveEnabled(false);result=findViewById(R.id.messageResult);history=findViewById(R.id.messageHistory);
 findViewById(R.id.analyzeMessageButton).setOnClickListener(v->analyze());findViewById(R.id.clearScamHistory).setOnClickListener(v->{ScamHistoryStore.clear(this);refresh();});
 }
 @Override protected void onAuthorized(){Intent i=getIntent();setIntent(new Intent());if(Intent.ACTION_SEND.equals(i.getAction())){String t=i.getStringExtra(Intent.EXTRA_TEXT);if(t!=null){input.setText(t);analyze();}}refresh();}
 void analyze(){String t=input.getText().toString();if(TextUtils.isEmpty(t.trim())){result.setText(R.string.enter_message);return;}ScamTextAnalyzer.Result r=ScamTextAnalyzer.analyze(t);
 String level=r.score>=60?getString(R.string.high_risk):(r.score>=30?getString(R.string.review_risk):getString(R.string.low_risk));
 result.setText(getString(R.string.findings157,level,getString(R.string.risk_score,r.score),TextUtils.join("\n• ",r.reasons)));ScamHistoryStore.add(this,"MESSAGE",r.score,t.length()>80?t.substring(0,80):t);refresh();}
 void refresh(){String h=ScamHistoryStore.get(this);history.setText(h.isEmpty()?getString(R.string.no_scam_history):h);}
}