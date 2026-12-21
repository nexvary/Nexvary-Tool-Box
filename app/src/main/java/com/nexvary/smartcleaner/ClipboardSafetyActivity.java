package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;import android.widget.*;
public class ClipboardSafetyActivity extends BaseActivity{
 TextView out;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_clipboard_safety);out=findViewById(R.id.clipboardResult);findViewById(R.id.inspectClipboard).setOnClickListener(v->inspect());}
 void inspect(){ClipboardManager cm=(ClipboardManager)getSystemService(CLIPBOARD_SERVICE);if(cm==null||!cm.hasPrimaryClip()){out.setText(R.string.clipboard_empty);return;}CharSequence t=cm.getPrimaryClip().getItemAt(0).coerceToText(this);ScamTextAnalyzer.Result r=ScamTextAnalyzer.analyze(t.toString());out.setText(getString(R.string.two_lines,getString(R.string.risk_score,r.score),android.text.TextUtils.join("\n• ",r.reasons)));}}
