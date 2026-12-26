package com.nexvary.smartcleaner;

import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.text.InputType;
import android.widget.*;
import java.io.*;
import java.security.MessageDigest;
import java.util.*;

final class PortableDialog {
    private static final int EXPORT=1681,RESTORE=1682;
    private final LocalBackupActivity page;
    PortableDialog(LocalBackupActivity page){this.page=page;}
    void open(){
        new AlertDialog.Builder(page).setTitle(R.string.portable168).setItems(R.array.portable_actions168,(d,i)->{
            try{
                if(i==0)page.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION),EXPORT);
                else page.open(RESTORE);
            }catch(android.content.ActivityNotFoundException unavailable){page.status.setText(R.string.open_failed);}
        }).show();
    }
    boolean handles(int code,Uri uri){
        if(code!=EXPORT && code!=RESTORE)return false;
        if(uri==null||!"content".equals(uri.getScheme()))return true;
        boolean export=code==EXPORT;
        LinearLayout box=new LinearLayout(page);
        int pad=UiPolish.dp(box,18);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(pad,pad,pad,pad);
        EditText first=field(R.string.password168),again=field(R.string.again168);
        CheckBox appearance=new CheckBox(page),pins=new CheckBox(page);
        if(export){
            appearance.setText(R.string.prefs168);
            appearance.setChecked(true);
            pins.setText(R.string.pins162);
            box.addView(appearance);box.addView(pins);
        }
        box.addView(first);
        if(export)box.addView(again);
        ScrollView scroll=new ScrollView(page);scroll.addView(box);
        AlertDialog dialog=new AlertDialog.Builder(page).setTitle(R.string.portable168)
                .setMessage(page.getString(R.string.portable_hint168)).setView(scroll)
                .setNegativeButton(android.R.string.cancel,null)
                .setPositiveButton(android.R.string.ok,null).create();
        dialog.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            if(!SessionGuard.unlocked)return;
            if(first.length()<12||first.length()>256||export&&!android.text.TextUtils.equals(first.getText(),again.getText())){
                first.setError(page.getString(R.string.bad_password168));return;
            }
            if(export&&!appearance.isChecked()&&!pins.isChecked()){
                first.setError(page.getString(R.string.prefs168));return;
            }
            char[] secret=new char[first.length()];
            first.getText().getChars(0,secret.length,secret,0);
            first.setText("");again.setText("");
            dialog.dismiss();
            boolean settings=appearance.isChecked(),favorites=pins.isChecked();
            page.work(page.status,()->{
                try{
                    if(export)return save(uri,secret,settings,favorites);
                    return restore(uri,secret);
                }catch(Exception failure){return page.getString(R.string.portable_error168);}
                finally{Arrays.fill(secret,'\0');}
            });
        });
    return true;
    }
    private EditText field(int hint){
        EditText field=new EditText(page);
        field.setSingleLine();field.setSaveEnabled(false);field.setHint(hint);
        field.setImportantForAutofill(android.view.View.IMPORTANT_FOR_AUTOFILL_NO);
        field.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
        field.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        return field;
    }
    private String save(Uri folder,char[] pass,boolean settings,boolean favorites)throws Exception{
        Map<String,Object> map=new HashMap<>();
        if(settings){
            map.put("ui_language",page.prefs.getString("ui_language",""));
            map.put("appearance",page.prefs.getInt("appearance",0));
        }
        if(favorites)map.put(PortableSettings.PINS,new HashSet<>(page.prefs.getStringSet(PortableSettings.PINS,Collections.emptySet())));
        byte[] data=PortableSettings.encode(map,pass);
        if(!map.equals(PortableSettings.decode(data,pass)))throw new IOException();
        File tmp=File.createTempFile("nv-",".part",page.getCacheDir());
        try{
            java.nio.file.Files.write(tmp.toPath(),data);
            String name="NEXVARY-"+UUID.randomUUID()+".nvp";
            Uri dest=VaultExport.publishFile(page,tmp,folder,name,"application/octet-stream",
                MessageDigest.getInstance("SHA-256").digest(data));
            return page.getString(R.string.saved_to,FileTypeUtils.displayName(page,dest));
        }finally{tmp.delete();}
    }
    private String restore(Uri uri,char[] pass)throws Exception{
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        try(InputStream in=page.getContentResolver().openInputStream(uri)){ArchiveIO.copy(in,bytes,PortableSettings.MAX);}
        Map<String,Object> map=PortableSettings.decode(bytes.toByteArray(),pass);
        StringBuilder summary=new StringBuilder(page.getString(R.string.replace_prefs));
        if(map.containsKey("appearance"))summary.append("\n").append(page.getString(R.string.prefs168))
                .append(" · ").append(map.get("ui_language")).append(" · ")
                .append(page.getResources().getStringArray(R.array.theme168)[(int)map.get("appearance")]);
        if(map.containsKey(PortableSettings.PINS)){
            Set<?> ids=(Set<?>)map.get(PortableSettings.PINS);
            for(Object id:ids)if(ToolRegistry.find((String)id)==null)throw new IOException();
            summary.append("\n").append(page.getString(R.string.pins162)).append(" · ").append(ids.size());
        }
        page.runOnUiThread(()->{
            if(!page.isFinishing()&&!page.isDestroyed()&&SessionGuard.unlocked)
                new AlertDialog.Builder(page).setMessage(summary).setNegativeButton(android.R.string.cancel,null)
                    .setPositiveButton(R.string.restore_prefs,(d,w)->{if(SessionGuard.unlocked)page.apply(map);}).show();
        });
        return summary.toString();
    }
}
