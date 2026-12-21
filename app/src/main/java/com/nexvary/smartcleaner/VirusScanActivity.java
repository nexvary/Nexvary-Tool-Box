package com.nexvary.smartcleaner;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class VirusScanActivity extends BaseActivity {
    private LinearLayout results; private TextView status; private Button scan; private ProgressBar progress;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_virus_scan);results=findViewById(R.id.virusResults);status=findViewById(R.id.virusStatus);scan=findViewById(R.id.virusScanButton);progress=findViewById(R.id.virusProgress);boolean ar=UiPolish.arabic(status);
    status.setText(ar?"اختر حزمة لفحص مؤشرات الخطر":"Select a package to review risk indicators");
    scan.setText(ar?"اختيار APK":"Select APK");
    scan.setOnClickListener(v->startActivityForResult(new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT)
        .addCategory(android.content.Intent.CATEGORY_OPENABLE).setType("application/vnd.android.package-archive"),96));}
    @Override protected void onActivityResult(int r,int c,android.content.Intent d){
        super.onActivityResult(r,c,d);
        if(r!=96||c!=RESULT_OK||d==null||d.getData()==null)return;
        runScan(d.getData());
    }
    private void runScan(android.net.Uri uri){results.removeAllViews();scan.setEnabled(false);progress.setIndeterminate(true);status.setText(R.string.virus_scanning);worker.execute(()->{
        int total=1, high=0, review=0; ApkRiskScanner engine=new ApkRiskScanner(this);
        try{MediaItem item=new MediaItem(uri,FileTypeUtils.displayName(this,uri),0,0,"application/vnd.android.package-archive","");ApkRiskResult r=engine.scan(item);if("HIGH RISK".equals(r.verdict))high++;else if("REVIEW".equals(r.verdict)||"UNKNOWN".equals(r.verdict))review++;runOnUiThread(()->addResult(r));}
        catch(Exception denied){runOnUiThread(()->{status.setText(R.string.open_failed);progress.setIndeterminate(false);scan.setEnabled(true);});return;}
        int fh=high,fr=review;runOnUiThread(()->{progress.setIndeterminate(false);progress.setProgress(100);scan.setEnabled(true);status.setText(getString(R.string.virus_summary,total,fh,fr));});
    });}
    private void addResult(ApkRiskResult r){LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(dp(14),dp(12),dp(14),dp(12));card.setBackgroundResource(R.drawable.bg_panel);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(8);card.setLayoutParams(lp);
        TextView t=new TextView(this);t.setText("UNKNOWN".equals(r.verdict)?getString(R.string.pair157,r.name,r.verdict):getString(R.string.vendor157,r.name,r.verdict,r.score));t.setTextColor(getColor(r.score>=60?R.color.danger:r.score>=25?R.color.warning:R.color.silver));t.setTextSize(15);t.setTypeface(null,android.graphics.Typeface.BOLD);card.addView(t);
        TextView d=new TextView(this);StringBuilder sb=new StringBuilder();for(String x:r.reasons)sb.append("• ").append(x).append("\n");if(!r.sha256.isEmpty())sb.append("SHA-256: ").append(r.sha256.substring(0,Math.min(20,r.sha256.length()))).append("…");d.setText(sb.toString());d.setTextColor(getColor(R.color.muted));d.setTextSize(12);d.setPadding(0,dp(6),0,0);card.addView(d);results.addView(card);}
    private int dp(int x){return(int)(x*getResources().getDisplayMetrics().density+.5f);} @Override protected void onDestroy(){worker.shutdownNow();super.onDestroy();}
}
