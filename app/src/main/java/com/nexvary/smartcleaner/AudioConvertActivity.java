package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.net.*;import android.media.*;import android.widget.*;import java.io.*;import java.nio.*;
public class AudioConvertActivity extends BaseActivity{
 Uri uri;TextView status;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_audio_convert);uri=getIntent().getData();status=findViewById(R.id.audioConvertStatus);findViewById(R.id.remuxM4a).setOnClickListener(v->remux());}
 void remux(){String a="0",b="9223372036854";work(status,()->{
    File file=AudioMux.save(this,uri,(long)(Double.parseDouble(a)*1e6),(long)(Double.parseDouble(b)*1e6));
    return getString(R.string.saved_to,file.getAbsolutePath())+"\n"+getString(R.string.audio_convert_note);
 });}
}