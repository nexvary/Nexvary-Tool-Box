package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.net.*;import android.widget.*;import java.util.concurrent.*;
public class FileIntegrityActivity extends BaseActivity{
 TextView out;final ExecutorService ex=Executors.newSingleThreadExecutor();
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_file_integrity);out=findViewById(R.id.integrityResult);android.net.Uri u=getIntent().getData();ex.execute(()->{try{String n=FileTypeUtils.displayName(this,u),e=FileTypeUtils.ext(n),m=FileTypeUtils.magic(FileTypeUtils.head(this,u,32)),h=FileTypeUtils.sha256(this,u);long z=FileTypeUtils.size(this,u);String mismatch=(!m.equals("unknown")&&!magicCompatible(e,m))?getString(R.string.extension_mismatch):getString(R.string.extension_consistent);String s=n+"\n"+getString(R.string.file_size,z)+"\nMagic: "+m+"\n"+mismatch+"\nSHA-256:\n"+h;runOnUiThread(()->out.setText(s));}catch(Exception x){runOnUiThread(()->out.setText(getString(R.string.open_failed)+": "+x.getMessage()));}});}
 boolean magicCompatible(String e,String m){if(e.equals(m))return true;if((e.equals("jpeg")||e.equals("jpg"))&&m.equals("jpg"))return true;if((e.equals("docx")||e.equals("xlsx")||e.equals("pptx")||e.equals("apk"))&&m.equals("zip"))return true;return false;}
 @Override protected void onDestroy(){super.onDestroy();ex.shutdownNow();}
}