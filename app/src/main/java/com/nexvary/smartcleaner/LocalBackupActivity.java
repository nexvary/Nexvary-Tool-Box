package com.nexvary.smartcleaner;
import android.app.*;
import android.os.*;
import android.content.*;
import android.widget.*;
import java.io.*;
import java.util.*;

public class LocalBackupActivity extends BaseActivity {
 private final PortableDialog portable=new PortableDialog(this);
 TextView status; SharedPreferences prefs;
 @Override protected void onCreate(Bundle b){
    super.onCreate(b);setContentView(R.layout.activity_local_backup);
    prefs=getSharedPreferences("file_hub",0);status=findViewById(R.id.backupStatus);
    findViewById(R.id.portable168).setOnClickListener(v->portable.open());
    findViewById(R.id.createBackup).setOnClickListener(v->{
        boolean[] choice={true,false};
        new AlertDialog.Builder(this).setTitle(R.string.create_backup)
            .setMultiChoiceItems(new String[]{getString(R.string.prefs_title),getString(R.string.fav_title)},choice,(d,i,x)->choice[i]=x)
            .setNegativeButton(android.R.string.cancel,null).setPositiveButton(android.R.string.ok,(d,i)->{
                int code=(choice[0]?1:0)+(choice[1]?2:0);
                if(code!=0)startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/octet-stream").putExtra(Intent.EXTRA_TITLE,"Nexvary.nvb"),code);
            }).show();
    });
    findViewById(R.id.restorePrefs).setOnClickListener(v->open(4));
    findViewById(R.id.legacyPrefs).setOnClickListener(v->open(5));
 }
 void open(int code){startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE),code);}
 @Override protected void onActivityResult(int code,int result,Intent data){
    super.onActivityResult(code,result,data);
    if(result!=RESULT_OK||data==null)return;
    if(portable.handles(code,data.getData()))return;
    work(status,()->{
        if(code<4){
            Map<String,Object> values=new HashMap<>();
            if((code&1)!=0){values.put("frequency",prefs.getBoolean("frequency",false));values.put("ui_language",prefs.getString("ui_language",""));}
            if((code&2)!=0)values.put("fav",FileHubStore.fav(this));
            byte[] bytes=BackupCodec.encode(values,VaultCrypto.key("NEXVARY_SETTINGS_1"));
            android.net.Uri dest=data.getData();
            // ACTION_CREATE_DOCUMENT may return an existing document. Refuse nonempty or unreadable destinations.
            if("file".equals(dest.getScheme())){
                java.nio.file.Files.write(new File(dest.getPath()).toPath(),bytes,java.nio.file.StandardOpenOption.CREATE_NEW);
            }else{
                try(InputStream in=getContentResolver().openInputStream(dest)){
                    if(in==null||in.read()!=-1)throw new IOException();
                }
                try(OutputStream out=getContentResolver().openOutputStream(dest)){out.write(bytes);}
            }
            ByteArrayOutputStream check=new ByteArrayOutputStream();
            try(InputStream in=getContentResolver().openInputStream(dest)){ArchiveIO.copy(in,check,bytes.length);}
            if(!Arrays.equals(bytes,check.toByteArray()))throw new IOException();
            return getString(R.string.export_ok);
        }
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        try(InputStream in=getContentResolver().openInputStream(data.getData())){ArchiveIO.copy(in,bytes,BackupCodec.MAX);}
        if(code==5)return getString(R.string.legacy_note)+" · "+new org.json.JSONObject(bytes.toString("UTF-8")).length();
        Map<String,Object> map=BackupCodec.decode(bytes.toByteArray(),VaultCrypto.existing("NEXVARY_SETTINGS_1"));
        StringBuilder summary=new StringBuilder(getString(R.string.replace_prefs));
        for(String k:map.keySet()){
            Object v=map.get(k);
            if(k.equals("frequency")&&v instanceof Boolean)summary.append("\n").append(getString(R.string.show_frequent)).append(" · ").append(v);
            else if(k.equals("ui_language")&&Arrays.asList("","ar","en").contains(v))summary.append("\n").append("Language · ").append(v);
            else if(k.equals("fav")&&v instanceof Set)summary.append("\n").append(getString(R.string.fav_title)).append(" · ").append(((Set<?>)v).size());
            else throw new IOException();
        }
        runOnUiThread(()->{if(!isDestroyed()&&SessionGuard.unlocked)new AlertDialog.Builder(this)
            .setMessage(summary).setNegativeButton(android.R.string.cancel,null)
            .setPositiveButton(R.string.restore_prefs,(d,i)->apply(map)).show();});
        return summary.toString();
    });
 }
 @SuppressWarnings("unchecked")
 void apply(Map<String,Object> map){
    work(status,()->{
        SharedPreferences.Editor edit=prefs.edit(),rollback=prefs.edit();
        Map<String,?> old=prefs.getAll();
        for(String k:map.keySet()){
            if(!old.containsKey(k))rollback.remove(k);
            else if(k.equals("appearance"))rollback.putInt(k,(Integer)old.get(k));
            else if(k.equals("fav")||k.equals(PortableSettings.PINS))rollback.putStringSet(k,(Set<String>)old.get(k));
            else if(k.equals("ui_language"))rollback.putString(k,(String)old.get(k));
            else rollback.putBoolean(k,(Boolean)old.get(k));
            if(k.equals("appearance"))edit.putInt(k,(Integer)map.get(k));
            else if(k.equals("fav")||k.equals(PortableSettings.PINS))edit.putStringSet(k,(Set<String>)map.get(k));
            else if(k.equals("ui_language"))edit.putString(k,(String)map.get(k));
            else edit.putBoolean(k,(Boolean)map.get(k));
        }
        if(!edit.commit()){rollback.apply();throw new IOException();}
        return getString(android.R.string.ok);
    });
 }
}
