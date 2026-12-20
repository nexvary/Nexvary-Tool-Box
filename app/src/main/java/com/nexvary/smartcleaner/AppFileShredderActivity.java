package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.widget.*;import java.io.*;import java.security.SecureRandom;import java.util.*;
public class AppFileShredderActivity extends BaseActivity{
 LinearLayout list;TextView status;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_file_shredder);list=findViewById(R.id.shredList);status=findViewById(R.id.shredStatus);render();}
 void render(){list.removeAllViews();ArrayList<File> fs=new ArrayList<>();collect(getExternalFilesDir(null),fs,0);if(fs.isEmpty()){add(null,getString(R.string.no_app_files));return;}for(File f:fs)add(f,f.getName()+" • "+f.length()+" B");}
 void collect(File d,List<File>o,int depth){if(d==null||depth>5)return;File[]a=d.listFiles();if(a==null)return;for(File f:a)if(f.isDirectory())collect(f,o,depth+1);else o.add(f);}
 void add(File f,String n){TextView t=new TextView(this);t.setText(n);t.setTextColor(getColor(R.color.white));t.setPadding(14,14,14,14);t.setBackgroundResource(R.drawable.bg_chip);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,0,0,8);t.setLayoutParams(lp);if(f!=null)t.setOnLongClickListener(v->{shred(f);return true;});list.addView(t);}
 void shred(File f){try{long len=f.length();SecureRandom r=new SecureRandom();try(RandomAccessFile raf=new RandomAccessFile(f,"rw")){byte[]b=new byte[8192];long left=len;raf.seek(0);while(left>0){r.nextBytes(b);int n=(int)Math.min(left,b.length);raf.write(b,0,n);left-=n;}raf.getFD().sync();}boolean ok=f.delete();status.setText(ok?R.string.shred_done:R.string.shred_failed);render();}catch(Exception e){status.setText(getString(R.string.shred_failed)+": "+e.getMessage());}}
}