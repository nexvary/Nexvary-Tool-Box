package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;import android.widget.*;import org.json.*;import java.io.*;import java.util.*;
public class LocalBackupActivity extends BaseActivity{
 TextView status;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_local_backup);status=findViewById(R.id.backupStatus);findViewById(R.id.createBackup).setOnClickListener(v->backup());}
 void backup(){try{JSONObject root=new JSONObject();String[] prefs={"file_hub","trusted_domains","scam_history","safe_session","trusted_contact"};for(String p:prefs){Map<String,?> all=getSharedPreferences(p,0).getAll();JSONObject o=new JSONObject();for(Map.Entry<String,?>e:all.entrySet())o.put(e.getKey(),String.valueOf(e.getValue()));root.put(p,o);}File d=new File(getExternalFilesDir(null),"Backups");d.mkdirs();File out=new File(d,"nexvary_backup_"+System.currentTimeMillis()+".json");try(FileWriter w=new FileWriter(out)){w.write(root.toString(2));}status.setText(getString(R.string.saved_to,out.getAbsolutePath()));}catch(Exception e){status.setText(getString(R.string.open_failed)+": "+e.getMessage());}}
}