package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.net.*;import android.media.*;import android.widget.*;import java.io.*;import java.nio.*;
public class AudioTrimActivity extends BaseActivity{
 Uri uri;EditText startSec,endSec;TextView status;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_audio_trim);uri=getIntent().getData();startSec=findViewById(R.id.trimStart);endSec=findViewById(R.id.trimEnd);status=findViewById(R.id.trimStatus);findViewById(R.id.runTrim).setOnClickListener(v->trim());}
 void trim(){String a=startSec.getText().toString(),b=endSec.getText().toString();work(status,()->{
    File file=AudioMux.save(this,uri,(long)(Double.parseDouble(a)*1e6),(long)(Double.parseDouble(b)*1e6));
    return getString(R.string.saved_to,file.getAbsolutePath())+"\n"+getString(R.string.audio_convert_note);
 });}
}