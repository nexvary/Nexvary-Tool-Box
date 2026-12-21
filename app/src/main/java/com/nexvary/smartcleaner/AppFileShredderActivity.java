package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.widget.*;import java.io.*;import java.security.SecureRandom;import java.util.*;
public class AppFileShredderActivity extends BaseActivity{
 LinearLayout list;TextView status;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_file_shredder);list=findViewById(R.id.shredList);status=findViewById(R.id.shredStatus);render();}
 void render(){list.removeAllViews();ArrayList<File> fs=new ArrayList<>();collect(getExternalFilesDir(null),fs,0);if(fs.isEmpty()){add(null,getString(R.string.no_app_files));return;}for(File f:fs)add(f,f.getName()+" • "+f.length()+" B");}
 void collect(File d,List<File>o,int depth){if(d==null||depth>5)return;File[]a=d.listFiles();if(a==null)return;for(File f:a)if(f.isDirectory())collect(f,o,depth+1);else o.add(f);}
 void add(File f,String n){TextView t=new TextView(this);t.setText(n);t.setTextColor(getColor(R.color.white));t.setPadding(14,14,14,14);t.setBackgroundResource(R.drawable.bg_chip);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,0,0,8);t.setLayoutParams(lp);if(f!=null)t.setOnLongClickListener(v->{confirm(f);return true;});list.addView(t);}

 android.system.StructStat inspect(File f)throws Exception{
    File root=getExternalFilesDir(null);
    if(root==null||!f.getCanonicalPath().startsWith(root.getCanonicalPath()+File.separator)
       ||!f.getAbsolutePath().equals(f.getCanonicalPath()))throw new IOException();
    android.system.StructStat st=android.system.Os.lstat(f.getPath());
    if(!android.system.OsConstants.S_ISREG(st.st_mode)||st.st_nlink!=1)throw new IOException();
    return st;
 }
 void confirm(File f){
    try{
        android.system.StructStat before=inspect(f);
        new AlertDialog.Builder(this).setTitle(f.getName())
            .setMessage(f.getAbsolutePath()+"\n"+before.st_size+" B\n"+getString(R.string.confirm_destroy))
            .setNegativeButton(android.R.string.cancel,null)
            .setPositiveButton(android.R.string.ok,(dialog,which)->work(status,()->{
                android.system.StructStat now=inspect(f);
                if(before.st_ino!=now.st_ino||before.st_dev!=now.st_dev||before.st_size!=now.st_size||before.st_mtime!=now.st_mtime)throw new IOException();
                java.io.FileDescriptor fd=android.system.Os.open(f.getPath(),android.system.OsConstants.O_WRONLY|android.system.OsConstants.O_NOFOLLOW,0);
                try(FileOutputStream out=new FileOutputStream(fd)){
                    android.system.StructStat actual=android.system.Os.fstat(fd);
                    if(actual.st_ino!=before.st_ino||actual.st_dev!=before.st_dev||actual.st_nlink!=1||actual.st_size!=before.st_size)throw new IOException();
                    byte[] buf=new byte[65536];SecureRandom random=new SecureRandom();int last=-1;
                    for(long left=actual.st_size;left>0;){
                        random.nextBytes(buf);int n=(int)Math.min(left,buf.length);out.write(buf,0,n);left-=n;
                        int percent=(int)(100*(actual.st_size-left)/actual.st_size);
                        if(last!=percent){last=percent;runOnUiThread(()->status.setText(getString(R.string.percent157,percent)));}
                    }
                    fd.sync();
                }finally{if(fd.valid())android.system.Os.close(fd);}
                if(inspect(f).st_ino!=before.st_ino||!f.delete())throw new IOException();
                runOnUiThread(this::render);return getString(R.string.shred_done);
            })).show();
    }catch(Exception e){status.setText(R.string.shred_failed);}
 }
}
