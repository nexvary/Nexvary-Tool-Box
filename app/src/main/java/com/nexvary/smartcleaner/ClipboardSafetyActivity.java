package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;import android.widget.*;
public class ClipboardSafetyActivity extends BaseActivity{
 TextView out;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_clipboard_safety);out=findViewById(R.id.clipboardResult);findViewById(R.id.inspectClipboard).setOnClickListener(v->inspect());}
 void inspect(){
    String text=ClipboardInput.read(this);
    if(text==null){out.setText(R.string.clipboard_empty);return;}
    ScamTextAnalyzer.Result r=ScamTextAnalyzer.analyze(text);
    out.setText(getString(R.string.two_lines,getString(R.string.risk_score,r.score),android.text.TextUtils.join("\n• ",r.reasons)));
 }
}
