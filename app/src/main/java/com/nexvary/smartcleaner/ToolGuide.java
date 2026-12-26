package com.nexvary.smartcleaner;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.drawable.Drawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import static com.nexvary.smartcleaner.ToolRegistry.*;

/** Read-only bilingual help. The hub owns file pickers and all launch contracts. */
final class ToolGuide {
    private final Activity page;
    private final boolean arabic;
    private final Map<String,String[]> articles;
    private final ArrayList<Tool> results = new ArrayList<>();

    private ToolGuide(Activity page, Map<String,String[]> articles) {
        this.page = page;
        this.articles = articles;
        this.arabic = UiPolish.arabic(page.getWindow().getDecorView());
    }

    static Map<String,String[]> read(Context context) throws IOException {
        Map<String,String[]> contents = new HashMap<>();
        for (int part=1;part<=3;part++) {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                    context.getAssets().open("guide"+part+".tsv"),StandardCharsets.UTF_8))) {
                String line;
                while ((line=reader.readLine())!=null) {
                    String[] fields=line.split("\\t",-1);
                    if (fields.length!=3 || find(fields[0])==null || contents.put(fields[0],fields)!=null)
                        throw new IOException("Guide format");
                }
            }
        }
        if (contents.size()!=ALL.length) throw new IOException("Missing guide entries");
        return contents;
    }

    static void show(Activity page, Tool topic) {
        new Thread(()->{
            try {
                Map<String,String[]> entries=read(page.getApplicationContext());
                page.runOnUiThread(()->{
                    if (page.isDestroyed() || page.isFinishing() || !SessionGuard.unlocked) return;
                    ToolGuide guide=new ToolGuide(page,entries);
                    if (topic==null) guide.index();
                    else guide.article(topic,null);
                });
            } catch (IOException error) {
                page.runOnUiThread(()->Toast.makeText(page,R.string.open_failed,Toast.LENGTH_SHORT).show());
            }
        },"offline-guide").start();
    }

    private String text(String ar,String en) { return arabic?ar:en; }
    private int dp(int n) { return UiPolish.dp(page.getWindow().getDecorView(),n); }

    private void index() {
        LinearLayout box = new LinearLayout(page);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16),dp(8),dp(16),0);
        EditText search = new EditText(page);
        search.setSingleLine();
        search.setHint(text("ابحث في الدليل","Search the guide"));
        search.setMinHeight(dp(48));
        box.addView(search);
        Spinner categories = new Spinner(page);
        ArrayList<String> tabs = new ArrayList<>();
        tabs.add(text("كل الأقسام","All categories"));
        java.util.Collections.addAll(tabs,arabic?AR:EN);
        categories.setAdapter(new ArrayAdapter<>(page,android.R.layout.simple_spinner_dropdown_item,tabs));
        box.addView(categories,new LinearLayout.LayoutParams(-1,dp(52)));
        ListView list = new ListView(page);
        box.addView(list,new LinearLayout.LayoutParams(-1,dp(360)));
        BaseAdapter rows = new BaseAdapter() {
            public int getCount(){ return results.size(); }
            public Tool getItem(int position){ return results.get(position); }
            public long getItemId(int position){ return position; }
            public View getView(int position,View recycled,ViewGroup parent){
                Tool tool=getItem(position);
                TextView title=recycled==null?new TextView(page):(TextView)recycled;
                title.setText(tool.label(arabic));
                title.setTextSize(17);
                title.setMinHeight(dp(56));
                title.setGravity(android.view.Gravity.CENTER_VERTICAL);
                title.setPaddingRelative(dp(4),dp(8),dp(4),dp(8));
                Drawable icon=page.getDrawable(tool.icon).mutate();
                icon.setBounds(0,0,dp(32),dp(32));
                title.setCompoundDrawablesRelative(icon,null,null,null);
                title.setCompoundDrawablePadding(dp(12));
                return title;
            }
        };
        list.setAdapter(rows);
        Runnable filter=()->{
            results.clear();
            String[] words=normalize(search.getText().toString()).split(" +");
            int tab=categories.getSelectedItemPosition()-1;
            for (Tool tool:ALL) {
                if (tab>=0 && tool.tab!=tab) continue;
                String[] entry=articles.get(tool.id);
                if (tool.matchesWords(words) || matches(normalize(tool.keys+" "+entry[1]+" "+entry[2]),words))
                    results.add(tool);
            }
            rows.notifyDataSetChanged();
        };
        categories.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            public void onItemSelected(AdapterView<?> p,View row,int position,long id){filter.run();}
            public void onNothingSelected(AdapterView<?> p){}
        });
        search.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence text,int s,int n,int a){}
            public void onTextChanged(CharSequence text,int s,int b,int n){}
            public void afterTextChanged(Editable value){filter.run();}
        });
        filter.run();
        AlertDialog dialog=new AlertDialog.Builder(page).setTitle(text("حول البرنامج","About application"))
                .setView(box).setNegativeButton(android.R.string.cancel,null)
                .setNeutralButton(text("البدء السريع","Quick start"),(d,w)->quickStart()).create();
        list.setOnItemClickListener((parent,view,position,id)->article(results.get(position),dialog));
        dialog.show();
        dialog.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    }

    private static boolean matches(String haystack,String[] words) {
        for(String word:words) if(!haystack.contains(word)) return false;
        return true;
    }

    private void article(Tool tool,AlertDialog index) {
        String path=(arabic?AR:EN)[tool.tab]+" • "+(arabic?tool.sectionAr:tool.section);
        String body=articles.get(tool.id)[arabic?1:2].replace("|","\n\n");
        AlertDialog.Builder detail=new AlertDialog.Builder(page).setTitle(tool.label(arabic))
                .setIcon(tool.icon).setMessage(path+"\n\n"+body)
                .setNegativeButton(R.string.back,null);
        if (page instanceof AllInOneHubActivity)
            detail.setPositiveButton(text("فتح الأداة","Open tool"),(d,w)->{
                if (index!=null) index.dismiss();
                ((AllInOneHubActivity)page).launch(tool);
            });
        detail.show();
    }

    private void quickStart() {
        new AlertDialog.Builder(page).setTitle(text("البدء السريع","Quick start"))
            .setMessage(page.getString(R.string.guide_start160))
            .setPositiveButton(R.string.back,(d,w)->index()).show();
    }
}
