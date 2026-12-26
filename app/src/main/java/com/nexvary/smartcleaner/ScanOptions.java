package com.nexvary.smartcleaner;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.UriPermission;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import android.widget.Toast;
import java.util.ArrayList;
import android.widget.EditText;
import java.util.List;

final class ScanOptions {
    static final int FILES=1612;
    private final MainActivity page;
    private final SharedPreferences prefs;
    ScanOptions(MainActivity activity) {
        page=activity;
        prefs=page.getSharedPreferences("scan161",Context.MODE_PRIVATE);
    }
    int mode() { return prefs.getInt("mode",ScanJob.FULL); }
    int threshold() { return prefs.getInt("threshold",6); }
    String volume() { return prefs.getString("volume",""); }
    String label() {
        String volume=volume();
        if (volume.isEmpty()) return page.getString(R.string.all_volumes161);
        if ("removable".equals(volume)) return page.getString(R.string.external161);
        return "external_primary".equals(volume)?page.getString(R.string.phone_storage):volume;
    }

    private String[] modes() { return page.getResources().getStringArray(R.array.modes161); }
    String summary() { return page.getString(R.string.options161,modes()[mode()],label(),threshold()); }
    private SearchPanel panel;
    void cancelSearch() { if(panel!=null)panel.cancel(); }
    void show() {
        String[] labels=page.getResources().getStringArray(R.array.options_menu161);
        new AlertDialog.Builder(page).setTitle(R.string.analysis161).setItems(labels,(d,index)->{
            switch(index) {
                case 0: modesDialog(); break;
                case 1: chooseVolume(); break;
                case 2: chooseThreshold(); break;
                case 3: folders(); break;
                case 4: chooseFiles(); break;
                case 5: filter(); break;
                case 6: clear(); break;
                case 8: ScanRules.show(page);break;
                case 7: panel=new SearchPanel(page);panel.show();break;
            }
        }).show();
    }
    private void modesDialog() {
        new AlertDialog.Builder(page).setTitle(R.string.mode161)
                .setSingleChoiceItems(modes(),mode(),(d,index)->{
                    d.dismiss();
                    if (index==ScanJob.SMART) {
                        new AlertDialog.Builder(page).setTitle(R.string.index161)
                            .setMessage(R.string.index_notice161)
                            .setNegativeButton(android.R.string.cancel,null)
                            .setPositiveButton(android.R.string.ok,(dialog,w)->set("mode",index)).show();
                    } else set("mode",index);
                }).show();
    }
    private void set(String key,int value) {
        prefs.edit().putInt(key,value).apply();
        page.optionsChanged();
    }
    private void chooseVolume() {
        List<String> keys=new ArrayList<>(),labels=new ArrayList<>();
        keys.add("");labels.add(page.getString(R.string.all_volumes161));
        keys.add("external_primary");labels.add(page.getString(R.string.phone_storage));
        keys.add("removable");labels.add(page.getString(R.string.external161));
        for(String name:MediaStore.getExternalVolumeNames(page)) {
            if (!keys.contains(name)) { keys.add(name); labels.add(name); }
        }
        new AlertDialog.Builder(page).setTitle(R.string.scope161)
                .setSingleChoiceItems(labels.toArray(new String[0]),keys.indexOf(volume()),(d,index)->{
                    prefs.edit().putString("volume",keys.get(index)).apply();
                    page.optionsChanged();
                    d.dismiss();
                }).show();
    }
    private void chooseThreshold() {
        String[] values=new String[11];
        for (int i=0;i<values.length;i++) values[i]=Integer.toString(i);
        new AlertDialog.Builder(page).setTitle(R.string.threshold161)
                .setSingleChoiceItems(values,threshold(),(d,index)->{set("threshold",index);d.dismiss();}).show();
    }
    private void folders() {
        List<Uri> grants=new ArrayList<>();
        List<String> labels=new ArrayList<>();
        for (UriPermission permission:page.getContentResolver().getPersistedUriPermissions()) {
            Uri uri=permission.getUri();
            if (permission.isReadPermission() && DocumentsContract.isTreeUri(uri)) {
                grants.add(uri);
                labels.add(page.getString(R.string.saved_tree160,uri.getAuthority(),DocumentsContract.getTreeDocumentId(uri)));
            }
        }
        if (grants.isEmpty()) { Toast.makeText(page,R.string.no_folders161,Toast.LENGTH_LONG).show();return; }
        boolean[] selected=new boolean[grants.size()];
        new AlertDialog.Builder(page).setTitle(R.string.review_sources161)
                .setMultiChoiceItems(labels.toArray(new String[0]),selected,(d,i,on)->selected[i]=on)
                .setNegativeButton(android.R.string.cancel,null)
                .setPositiveButton(R.string.scan_now,(d,w)->{
                    List<Uri> folders=new ArrayList<>();
                    for (int i=0;i<selected.length;i++) if (selected[i]) folders.add(grants.get(i));
                    if (!folders.isEmpty()) page.startSources(folders,false);
                }).show();
    }
    private void chooseFiles() {
        Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*")
                .addCategory(Intent.CATEGORY_OPENABLE)
                .putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try { page.startActivityForResult(pick,FILES); }
        catch (android.content.ActivityNotFoundException unavailable) {
            Toast.makeText(page,R.string.open_failed,Toast.LENGTH_SHORT).show();
        }
    }
    private void filter() {
        if (ScanStore.latest.all.isEmpty()) {
            Toast.makeText(page,R.string.no_items,Toast.LENGTH_SHORT).show();
            return;
        }
        EditText term=new EditText(page);
        term.setSingleLine();
        term.setHint(R.string.filter161);
        term.setSaveEnabled(false);
        term.setImportantForAutofill(android.view.View.IMPORTANT_FOR_AUTOFILL_NO);
        new AlertDialog.Builder(page).setTitle(R.string.filter_title161).setView(term)
                .setNegativeButton(android.R.string.cancel,null)
                .setPositiveButton(R.string.scan_now,(dialog,button)->{
                    String input=term.getText().toString().trim();
                    if (input.isEmpty()) return;
                    List<MediaItem> snapshot=new ArrayList<>(ScanStore.latest.all);
                    ScanJob.WORKER.execute(()->{
                        List<Uri> matches=new ArrayList<>();
                        String query=ToolRegistry.normalize(input);
                        for (MediaItem item:snapshot) {
                            if (ToolRegistry.normalize(item.name+" "+item.mime+" "+item.relativePath).contains(query))
                                matches.add(item.uri);
                        }
                        page.runOnUiThread(()->{
                            if (page.isFinishing() || page.isDestroyed() || !SessionGuard.unlocked) return;
                            if (!matches.isEmpty()) page.startSources(matches,true);
                            else Toast.makeText(page,R.string.no_items,Toast.LENGTH_SHORT).show();
                        });
                    });
                }).show();
    }
    private void clear() {
        new AlertDialog.Builder(page).setMessage(R.string.clear_notice161)
                .setNegativeButton(android.R.string.cancel,null)
                .setPositiveButton(android.R.string.ok,(d,w)->{
                    set("mode",ScanJob.FULL);
                    ScanJob.WORKER.execute(()->{
                        boolean success;
                        try { success=MediaIndex.clear(page.getApplicationContext()); }
                        catch (RuntimeException error) { success=false; }
                        int message=success?R.string.cleared161:R.string.clear_error161;
                        page.runOnUiThread(()->{
                            if (!page.isDestroyed()) Toast.makeText(page,message,Toast.LENGTH_LONG).show();
                        });
                    });
                }).show();
    }
}
