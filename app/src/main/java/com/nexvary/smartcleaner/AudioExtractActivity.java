package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;import android.net.*;import android.media.*;import android.widget.*;import java.io.*;import java.nio.*;
public class AudioExtractActivity extends BaseActivity{
 static final int PICK=9701;TextView out;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_audio_extract);out=findViewById(R.id.audioExtractStatus);findViewById(R.id.pickVideoForAudio).setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("video/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,PICK);});}
 @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(r!=PICK||c!=RESULT_OK||d==null)return;extract(d.getData());}
 void extract(Uri u){String a="0",b="9223372036854";work(out,()->{
    File file=AudioMux.save(this,u,(long)(Double.parseDouble(a)*1e6),(long)(Double.parseDouble(b)*1e6));
    return getString(R.string.saved_to,file.getAbsolutePath())+"\n"+getString(R.string.audio_convert_note);
 });}
}