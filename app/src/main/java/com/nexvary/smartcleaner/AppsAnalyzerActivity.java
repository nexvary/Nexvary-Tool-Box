package com.nexvary.smartcleaner;

import android.app.AppOpsManager;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.*;
import android.content.pm.*;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.*;
import java.io.File;
import java.text.DateFormat;
import java.util.*;
import java.util.concurrent.*;

public class AppsAnalyzerActivity extends BaseActivity {
    private LinearLayout box;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private Future<?> pending;
    private int generation;

    private static final class Row {
        final String title,detail;
        final long size;
        final boolean unused;
        Row(String title,String detail,long size,boolean unused){
            this.title=title;this.detail=detail;this.size=size;this.unused=unused;
        }
    }

    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        setContentView(R.layout.activity_apps);
        box=findViewById(R.id.appsContainer);
        findViewById(R.id.usageAccessButton).setOnClickListener(v->{
            try{startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS));}
            catch(ActivityNotFoundException|SecurityException e){
                Toast.makeText(this,R.string.open_failed,Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override protected void onAuthorized(){
        int id=++generation;
        if(pending!=null)pending.cancel(true);
        box.removeAllViews();
        TextView status=new TextView(this);
        status.setText(R.string.working);box.addView(status);
        pending=worker.submit(()->{
            try{
                List<Row> rows=readApps();
                if(Thread.currentThread().isInterrupted())return;
                runOnUiThread(()->{
                    if(!active(id))return;
                    if(rows.isEmpty()){status.setText(R.string.no_visible_apps157);return;}
                    box.removeAllViews();append(id,rows,0);
                });
            }catch(RuntimeException e){
                runOnUiThread(()->{if(active(id))status.setText(R.string.open_failed);});
            }
        });
    }

    private boolean active(int id){
        return id==generation && !isFinishing() && !isDestroyed() && SessionGuard.unlocked;
    }
    @Override protected void onPause(){
        generation++;
        if(pending!=null)pending.cancel(true);
        super.onPause();
    }
    @Override protected void onDestroy(){
        worker.shutdownNow();
        super.onDestroy();
    }

    private List<Row> readApps(){
        PackageManager pm=getPackageManager();
        Map<String,Long> last=usage();
        Intent query=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        Set<String> seen=new HashSet<>();
        List<Row> rows=new ArrayList<>();
        long now=System.currentTimeMillis();
        DateFormat format=DateFormat.getDateInstance();
        for(ResolveInfo info:pm.queryIntentActivities(query,0)){
            if(Thread.currentThread().isInterrupted())return Collections.emptyList();
            if(info.activityInfo==null)continue;
            ApplicationInfo ai=info.activityInfo.applicationInfo;
            if(ai==null||!seen.add(ai.packageName))continue;
            long size=0;
            try{if(ai.sourceDir!=null)size=new File(ai.sourceDir).length();}catch(SecurityException ignored){}
            long lu=last.getOrDefault(ai.packageName,0L);
            boolean unused=lu>0 && now-lu>TimeUnit.DAYS.toMillis(90);
            String when=lu>0?getString(R.string.last_used,format.format(lu)):getString(R.string.usage_not_available);
            CharSequence label;
            try{label=pm.getApplicationLabel(ai);}catch(RuntimeException unavailable){label=ai.packageName;}
            rows.add(new Row(getString(unused?R.string.unused157:R.string.pair157,label,FormatUtils.bytes(size)),
                getString(R.string.two_lines,ai.packageName,when),size,unused));
        }
        rows.sort(Comparator.comparingLong((Row r)->r.size).reversed());
        return rows;
    }

    private Map<String,Long> usage(){
        Map<String,Long> out=new HashMap<>();
        try{
            AppOpsManager ops=getSystemService(AppOpsManager.class);
            if(ops==null||ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,
                android.os.Process.myUid(),getPackageName())!=AppOpsManager.MODE_ALLOWED)return out;
            UsageStatsManager manager=getSystemService(UsageStatsManager.class);
            long now=System.currentTimeMillis();
            if(manager==null)return out;
            List<UsageStats> list=manager.queryUsageStats(UsageStatsManager.INTERVAL_YEARLY,
                now-TimeUnit.DAYS.toMillis(370),now);
            if(list!=null)for(UsageStats u:list)out.merge(u.getPackageName(),u.getLastTimeUsed(),Math::max);
        }catch(SecurityException revoked){out.clear();}
        return out;
    }

    // Keep binder calls, stat and label lookup out of layout. Yield between small groups of cards.
    private void append(int id,List<Row> rows,int start){
        if(!active(id))return;
        int end=Math.min(rows.size(),start+3);
        for(int j=start;j<end;j++){
            Row row=rows.get(j);
            LinearLayout card=new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(14),dp(11),dp(14),dp(11));
            card.setBackgroundResource(R.drawable.bg_panel);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(8);
            TextView title=new TextView(this);
            title.setText(row.title);title.setTextSize(15);
            title.setTextColor(getColor(row.unused?R.color.warning:R.color.silver));
            card.addView(title);
            TextView detail=new TextView(this);
            detail.setText(row.detail);detail.setTextSize(12);detail.setTextColor(getColor(R.color.muted));
            card.addView(detail);
            box.addView(card,lp);
        }
        if(end<rows.size())box.postOnAnimation(()->append(id,rows,end));
    }
    private int dp(int value){return Math.round(value*getResources().getDisplayMetrics().density);}
}
