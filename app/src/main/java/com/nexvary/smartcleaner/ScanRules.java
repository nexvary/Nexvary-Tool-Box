package com.nexvary.smartcleaner;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import java.util.Date;
import java.util.Locale;

/** Opt-in suggestions for only the explicitly scanned scope. No file operations. */
final class ScanRules {
    private static final String NAME="scan_suggestions168";
    static final int IMAGES=1,DOWNLOADS=2,DUPLICATES=4;
    static int[] count(ScanResult result,int mask){
        int[] hits=new int[3];
        if((mask&DUPLICATES)!=0)hits[2]=result.duplicateGroups.size();
        if((mask&(IMAGES|DOWNLOADS))==0)return hits;
        for(MediaItem item:result.all){
            if((mask&IMAGES)!=0 && item.mime.startsWith("image/") && item.size>10L*1024*1024)hits[0]++;
            if((mask&DOWNLOADS)!=0 && (item.mime.equals("application/pdf")||item.name.toLowerCase(Locale.ROOT).endsWith(".pdf"))){
                String path="/"+item.relativePath.toLowerCase(Locale.ROOT)+"/";
                if(path.contains("/download/")||path.contains("/downloads/"))hits[1]++;
            }
        }
        return hits;
    }
    static int enabled(Context context){return context.getSharedPreferences(NAME,0).getInt("mask",0);}
    static String report(Context c,int[] hits){
        StringBuilder text=new StringBuilder();
        String[] labels=c.getResources().getStringArray(R.array.rules168);
        for(int i=0;i<hits.length;i++)if(hits[i]>0){
            if(text.length()>0)text.append("\n");
            text.append(labels[i]).append(" · ").append(hits[i]);
        }
        return text.length()==0?c.getString(R.string.none168):text.toString();
    }
    static void remember(Context c,int mask,int[] hits,boolean partial){
        SharedPreferences prefs=c.getSharedPreferences(NAME,0);
        if(mask==0 || hits==null || mask!=enabled(c))return;
        SharedPreferences.Editor e=prefs.edit();
        for(int i=4;i>0;i--)e.putString("run"+i,prefs.getString("run"+(i-1),""));
        e.putString("run0",System.currentTimeMillis()+","+hits[0]+","+hits[1]+","+hits[2]+","+(partial?1:0)).apply();
    }
    static void show(MainActivity page){
        int mask=enabled(page);
        boolean[] active={(mask&1)!=0,(mask&2)!=0,(mask&4)!=0};
        new AlertDialog.Builder(page).setTitle(R.string.rule_title168)
            .setMultiChoiceItems(R.array.rules168,active,(d,i,on)->active[i]=on)
            .setPositiveButton(R.string.preview166,(d,w)->{
                int selected=(active[0]?1:0)|(active[1]?2:0)|(active[2]?4:0);
                ScanResult current=ScanStore.latest;
                ScanResult snapshot=new ScanResult();
                snapshot.all.addAll(current.all);
                snapshot.duplicateGroups.putAll(current.duplicateGroups);
                ScanJob.WORKER.execute(()->{
                    int[] counts=count(snapshot,selected);
                    page.runOnUiThread(()->{
                        if(page.isFinishing()||page.isDestroyed()||!SessionGuard.unlocked)return;
                        new AlertDialog.Builder(page).setTitle(R.string.preview166)
                            .setMessage(page.getString(R.string.rule_notice168)+"\n\n"+report(page,counts))
                            .setNegativeButton(android.R.string.cancel,null)
                            .setPositiveButton(android.R.string.ok,(a,b)->{
                                if(!SessionGuard.unlocked)return;
                                SharedPreferences.Editor e=page.getSharedPreferences(NAME,0).edit();
                                if(selected==0)e.clear();
                                e.putInt("mask",selected).apply();
                            }).show();
                    });
                });
            }).setNeutralButton(R.string.history168,(d,w)->history(page))
            .setNegativeButton(android.R.string.cancel,null).show();
    }
    private static void history(MainActivity page){
        SharedPreferences prefs=page.getSharedPreferences(NAME,0);
        StringBuilder list=new StringBuilder();
        for(int i=0;i<5;i++){
            String[] row=prefs.getString("run"+i,"").split(",");
            if(row.length!=5)continue;
            try{
                int[] counts={Integer.parseInt(row[1]),Integer.parseInt(row[2]),Integer.parseInt(row[3])};
                list.append(java.text.DateFormat.getDateTimeInstance().format(new Date(Long.parseLong(row[0]))));
                if("1".equals(row[4]))list.append(" · ").append(page.getString(R.string.partial162));
                list.append("\n").append(report(page,counts)).append("\n\n");
            }catch(NumberFormatException ignored){ }
        }
        new AlertDialog.Builder(page).setTitle(R.string.history168)
            .setMessage(list.length()==0?page.getString(R.string.none168):list)
            .setNegativeButton(android.R.string.cancel,null)
            .setPositiveButton(R.string.clear163,(d,w)->{
                SharedPreferences.Editor e=prefs.edit();
                for(int i=0;i<5;i++)e.remove("run"+i);
                e.apply();
            }).show();
    }
}
