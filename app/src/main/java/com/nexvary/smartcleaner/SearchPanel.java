package com.nexvary.smartcleaner;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.net.Uri;
import android.view.View;
import android.widget.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicBoolean;

/** Only search a live, permission-scoped result. No content indexing or stored content query. */
final class SearchPanel {
    private final MainActivity page;
    private final SharedPreferences prefs;
    private final EditText[] fields=new EditText[8];
    private final AtomicBoolean cancelled=new AtomicBoolean();
    private Future<?> running;

    SearchPanel(MainActivity page) {
        this.page=page;
        prefs=page.getSharedPreferences("metadataFilter163",0);
    }
    void show(){
        if(ScanStore.latest.all.isEmpty()){
            Toast.makeText(page,R.string.empty163,Toast.LENGTH_LONG).show();
            return;
        }
        LinearLayout box=new LinearLayout(page);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad=UiPolish.dp(box,16);
        box.setPadding(pad,pad,pad,pad);
        String[] labels=page.getResources().getStringArray(R.array.fields163);
        for(int i=0;i<fields.length;i++){
            TextView label=new TextView(page);
            label.setText(labels[i]);
            EditText input=new EditText(page);
            fields[i]=input;
            input.setId(View.generateViewId());
            label.setLabelFor(input.getId());
            input.setSingleLine();
            input.setSaveEnabled(false);
            input.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
            input.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
            if(i>=4 && i<=6) input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
            if(i<7) input.setText(prefs.getString("filter"+i,""));
            box.addView(label);
            box.addView(input);
        }
        CheckBox consent=new CheckBox(page),save=new CheckBox(page);
        consent.setText(R.string.consent163);
        save.setText(R.string.save163);
        save.setChecked(prefs.contains("filter0"));
        box.addView(consent);
        box.addView(save);
        UiPolish.styleTree(box);
        ScrollView scroll=new ScrollView(page);
        scroll.addView(box);
        AlertDialog dialog=new AlertDialog.Builder(page).setTitle(R.string.search163)
                .setView(scroll).setPositiveButton(R.string.search163,null)
                .setNegativeButton(android.R.string.cancel,null)
                .setNeutralButton(R.string.clear163,null).create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->{
            prefs.edit().clear().apply();
            for(EditText field:fields)field.setText("");
            save.setChecked(false);
            consent.setChecked(false);
        });
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String[] values=new String[8];
            for(int i=0;i<8;i++)values[i]=fields[i].getText().toString().trim();
            if(!values[7].isEmpty()&&!consent.isChecked()){
                fields[7].setError(page.getString(R.string.consent163));
                return;
            }
            SearchFilter filter;
            try{filter=new SearchFilter(values,System.currentTimeMillis()/1000);}
            catch(IllegalArgumentException e){
                Toast.makeText(page,R.string.bounds163,Toast.LENGTH_LONG).show();
                return;
            }
            SharedPreferences.Editor editor=prefs.edit().clear();
            if(save.isChecked())for(int i=0;i<7;i++)editor.putString("filter"+i,values[i]);
            editor.apply();
            dialog.dismiss();
            search(filter,values[7]);
        });
    }
    void cancel(){
        cancelled.set(true);
        if(running!=null)running.cancel(true);
    }
    private void search(SearchFilter filter,String needle){
        ScanResult source=ScanStore.latest;
        List<MediaItem> snapshot=new ArrayList<>(source.all);
        AlertDialog progress=new AlertDialog.Builder(page).setMessage(R.string.working)
                .setOnCancelListener(d->cancel()).setNegativeButton(android.R.string.cancel,(d,w)->cancel()).show();
        java.util.regex.Pattern pattern=needle.isEmpty()?null:java.util.regex.Pattern.compile(needle,
                java.util.regex.Pattern.LITERAL|java.util.regex.Pattern.CASE_INSENSITIVE|java.util.regex.Pattern.UNICODE_CASE);
        running=ScanJob.WORKER.submit(()->{
            List<Uri> matches=new ArrayList<>();
            int skipped=0;
            for(MediaItem item:snapshot){
                if(cancelled.get()||Thread.currentThread().isInterrupted())return;
                if(!filter.matches(item))continue;
                if(pattern!=null){
                    try {
                        String name=item.name.toLowerCase(Locale.ROOT);
                        String text;
                        if(name.endsWith(".pdf"))text=DocumentSearch.pdf(page,item.uri);
                        else if(name.endsWith(".epub"))text=DocumentSearch.epub(page,item.uri);
                        else { skipped++; continue; }
                        if(!pattern.matcher(text).find())continue;
                    } catch(Exception e){skipped++;continue;}
                }
                matches.add(item.uri);
            }
            int omitted=skipped;
            page.runOnUiThread(()->{
                if(page.isFinishing()||page.isDestroyed()||cancelled.get())return;
                progress.dismiss();
                if(!SessionGuard.unlocked || ScanStore.latest!=source)return;
                AlertDialog.Builder result=new AlertDialog.Builder(page).setTitle(R.string.search163)
                        .setMessage(page.getString(R.string.found163,matches.size(),omitted))
                        .setNegativeButton(android.R.string.cancel,null);
                if(!matches.isEmpty())result.setPositiveButton(R.string.filter_title161,(d,w)->{
                    if(SessionGuard.unlocked && ScanStore.latest==source)page.startSources(matches,true);
                });
                result.show();
            });
        });
    }
}
