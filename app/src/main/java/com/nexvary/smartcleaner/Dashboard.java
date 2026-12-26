package com.nexvary.smartcleaner;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.widget.*;
import java.text.DateFormat;
import java.util.*;
import java.util.concurrent.ForkJoinPool;
import static com.nexvary.smartcleaner.ToolRegistry.*;

/** Session data stays in memory. Only explicit tool IDs go into the pin list. */
final class Dashboard {
    static final String FULL_SCAN="dashboard.fullScan";
    private static final String PINS="dashboard.tools";
    private final AllInOneHubActivity page;
    private final SharedPreferences prefs;
    private final boolean ar;
    private final LinearLayout body;
    private final AlertDialog dialog;
    private final TextView status;
    private final Button scan;
    private final StorageVolumePanel volumes=new StorageVolumePanel();
    private ScanResult shown;
    private long timestamp;

    Dashboard(AllInOneHubActivity activity) {
        page=activity;
        ar=UiPolish.arabic(page.getWindow().getDecorView());
        prefs=page.getSharedPreferences("file_hub",0);
        body=new LinearLayout(page);
        body.setOrientation(LinearLayout.VERTICAL);
        int pad=UiPolish.dp(body,16);
        body.setPadding(pad,pad,pad,pad);
        ScrollView scroller=new ScrollView(page);
        scroller.addView(body);
        dialog=new AlertDialog.Builder(page).setTitle(R.string.dashboard162)
                .setView(scroller).setNegativeButton(R.string.back,null).create();
        status=label("",false);
        scan=action(page.getString(R.string.full162),()->page.startActivity(
                new Intent(page,MainActivity.class).putExtra(FULL_SCAN,ScanJob.current()==null)));
        Set<String> pins=prefs.getStringSet(PINS,Collections.emptySet());
        if(!pins.isEmpty()) label(page.getString(R.string.pins162),true);
        for(Tool tool:ALL) if(pins.contains(tool.id)) shortcut(tool);
        action(page.getString(R.string.edit162),this::edit);
        if(prefs.getBoolean("frequency",false)){
            ArrayList<Tool> ranked=new ArrayList<>();
            for(Tool tool:ALL) if(hits(tool)>0) ranked.add(tool);
            ranked.sort((a,b)->Integer.compare(hits(b),hits(a)));
            if(!ranked.isEmpty()) label(page.getString(R.string.frequent_tools),true);
            for(int i=0;i<Math.min(4,ranked.size());i++) shortcut(ranked.get(i));
        }
        action(page.getString(R.string.recent162),()->page.startActivity(new Intent(page,UniversalFileHubActivity.class)));
        dialog.setOnDismissListener(d->{
            status.removeCallbacks(refresh);
            if(page.dashboard==this) page.dashboard=null;
        });
    }

    private int hits(Tool t){return prefs.getInt("hits."+t.target.getSimpleName(),0);}
    private void shortcut(Tool tool){
        Button b=action(tool.label(ar),()->page.launch(tool));
        android.graphics.drawable.Drawable icon=page.getDrawable(tool.icon).mutate();
        int size=UiPolish.dp(b,32);
        icon.setBounds(0,0,size,size);
        b.setCompoundDrawablesRelative(icon,null,null,null);
    }
    private TextView label(String value,boolean heading){
        TextView view=new TextView(page);
        view.setText(value);
        view.setTextSize(heading?19:16);
        view.setTextColor(page.getColor(heading?R.color.electric_cyan:R.color.white));
        view.setAccessibilityHeading(heading);
        UiPolish.styleTree(view);
        body.addView(view);
        return view;
    }
    private Button action(String text,Runnable run){
        Button button=new Button(page);
        button.setText(text);
        UiPolish.styleTree(button);
        button.setOnClickListener(v->{
            dialog.dismiss();
            if(SessionGuard.unlocked) run.run();
        });
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.topMargin=UiPolish.dp(button,10);
        body.addView(button,lp);
        return button;
    }
    AlertDialog window(){return dialog;}
    void dismiss(){dialog.dismiss();}
    void show(){
        if(!SessionGuard.unlocked) return;
        dialog.show();
        update();
    }
    private final Runnable refresh=this::update;
    private void update(){
        if(!dialog.isShowing()) return;
        if(page.isFinishing() || page.isDestroyed() || !SessionGuard.unlocked){dialog.dismiss();return;}
        ScanJob job=ScanJob.current();
        ScanResult data=ScanStore.latest;
        if(shown!=data || timestamp!=ScanStore.completedAt){
            shown=data;
            timestamp=ScanStore.completedAt;
            volumes.refresh(page,scan,ForkJoinPool.commonPool());
        }
        String text=page.getString(R.string.empty162);
        if(timestamp!=0){
            text=page.getString(R.string.last162,DateFormat.getDateTimeInstance(
                    DateFormat.SHORT,DateFormat.SHORT,page.getResources().getConfiguration().getLocales().get(0)).format(new Date(timestamp)))
                    +"\n"+page.getString(R.string.counts162,data.largeFiles.size(),data.duplicates.size());
            if(!ScanStore.completed) text+="\n"+page.getString(R.string.partial162);
            if(data.readOnly) text+="\n"+page.getString(R.string.review162);
            else text+="\n"+page.getString(R.string.space162,FormatUtils.bytes(data.reclaimableBytes()));
        }
        if(job!=null) text=page.getString(R.string.active162,job.result.coverage.found)+"\n"+text;
        status.setText(text);
        scan.setText(job==null?R.string.full162:R.string.follow162);
        if(job!=null) status.postDelayed(refresh,900);
    }
    private void edit(){
        Set<String> chosen=new HashSet<>(prefs.getStringSet(PINS,Collections.emptySet()));
        String[] names=new String[ALL.length];
        boolean[] checked=new boolean[ALL.length];
        for(int i=0;i<ALL.length;i++){
            names[i]=ALL[i].label(ar);
            checked[i]=chosen.contains(ALL[i].id);
        }
        new AlertDialog.Builder(page).setTitle(R.string.edit162)
            .setMultiChoiceItems(names,checked,(d,i,on)->{
                if(on) chosen.add(ALL[i].id); else chosen.remove(ALL[i].id);
            }).setNegativeButton(android.R.string.cancel,null)
            .setPositiveButton(android.R.string.ok,(d,i)->{
                if(!SessionGuard.unlocked) return;
                prefs.edit().putStringSet(PINS,chosen).apply();
                page.findViewById(R.id.dashboard162).performClick();
            }).show();
    }
}
