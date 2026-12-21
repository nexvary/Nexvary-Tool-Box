package com.nexvary.smartcleaner;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.*;
import android.content.ClipboardManager;
import android.content.ClipData;

public class LinkScannerActivity extends BaseActivity {
    private EditText input; private TextView result;
    @Override protected void onCreate(Bundle b){
        super.onCreate(b); setContentView(R.layout.activity_link_scanner);
        input=findViewById(R.id.linkInput); result=findViewById(R.id.linkResult);
        findViewById(R.id.checkLinkButton).setOnClickListener(v->analyze());
        findViewById(R.id.pasteClipboardButton).setOnClickListener(v->pasteClipboard());
        findViewById(R.id.addTrustedButton).setOnClickListener(v->{ if(TrustedDomainStore.add(this,input.getText().toString())) Toast.makeText(this,R.string.trusted_added,Toast.LENGTH_SHORT).show(); else Toast.makeText(this,R.string.invalid_domain,Toast.LENGTH_SHORT).show(); });
        }
 @Override protected void onAuthorized(){Intent i=getIntent();setIntent(new Intent());
        if(Intent.ACTION_SEND.equals(i.getAction()) && "text/plain".equals(i.getType())){
            String shared=i.getStringExtra(Intent.EXTRA_TEXT); if(shared!=null){ input.setText(extractUrl(shared)); analyze(); }
        }
    }
    private void analyze(){
        String s=input.getText().toString().trim(); if(TextUtils.isEmpty(s)){result.setText(R.string.enter_link); return;}
        LinkRiskAnalyzer.Result r=LinkRiskAnalyzer.analyze(s);
        boolean customTrusted=TrustedDomainStore.matches(this,r.host);
        String level=r.officialBankDomain?getString(R.string.official_domain):(r.score>=60?getString(R.string.high_risk):(r.score>=30?getString(R.string.review_risk):getString(R.string.link_unknown)));
        if(customTrusted)level+=" · "+getString(R.string.custom_domain);
        result.setText(getString(R.string.link_report,level,r.score,r.host==null?"?":r.host,TextUtils.join("\n• ",r.reasons)));
        ScamHistoryStore.add(this,"LINK",r.score,r.host==null?s:r.host);
    }
    private void pasteClipboard(){ ClipboardManager cm=(ClipboardManager)getSystemService(CLIPBOARD_SERVICE); if(cm!=null&&cm.hasPrimaryClip()){ClipData c=cm.getPrimaryClip(); if(c!=null&&c.getItemCount()>0){CharSequence t=c.getItemAt(0).coerceToText(this);input.setText(t);}}}
    private String extractUrl(String s){ for(String p:s.split("\\s+")) if(p.matches("(?i)https?://.*")) return p; return s.trim(); }
}
