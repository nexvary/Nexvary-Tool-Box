package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;import android.widget.*;
public class SmartClipboardActivity extends BaseActivity{
 LinearLayout list;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_smart_clipboard);list=findViewById(R.id.clipHistory);findViewById(R.id.captureClipboard).setOnClickListener(v->capture());findViewById(R.id.clearClipboardHistory).setOnClickListener(v->{ClipboardHistoryStore.clear(this);render();});render();}
 void capture(){ClipboardManager cm=(ClipboardManager)getSystemService(CLIPBOARD_SERVICE);if(cm!=null&&cm.hasPrimaryClip()){CharSequence t=cm.getPrimaryClip().getItemAt(0).coerceToText(this);ClipboardHistoryStore.add(this,t.toString());render();}}
 void render(){list.removeAllViews();String s=ClipboardHistoryStore.get(this);if(s.isEmpty()){add(getString(R.string.clipboard_history_empty));return;}for(String x:s.split("\u241E"))add(x);}
 void add(String s){TextView t=new TextView(this);t.setText(s);t.setTextColor(getColor(R.color.white));t.setPadding(14,14,14,14);t.setBackgroundResource(R.drawable.bg_chip);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,0,0,8);t.setLayoutParams(lp);list.addView(t);}
}