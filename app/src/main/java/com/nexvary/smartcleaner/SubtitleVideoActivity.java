package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;import android.net.*;import android.widget.*;import java.io.*;import java.util.*;import java.util.concurrent.*;
public class SubtitleVideoActivity extends BaseActivity{
 static final int PICK_SRT=8101;VideoView video;TextView sub;Uri videoUri;List<SrtParser.Cue> cues=new ArrayList<>();Handler h=new Handler();Runnable tick;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_subtitle_video);video=findViewById(R.id.subtitleVideo);sub=findViewById(R.id.subtitleText);videoUri=getIntent().getData();MediaController mc=new MediaController(this);video.setMediaController(mc);video.setVideoURI(videoUri);findViewById(R.id.pickSubtitle).setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,PICK_SRT);});video.setOnPreparedListener(mp->{if(hasWindowFocus()&&SessionGuard.unlocked)video.start();});}
 void startTick(){
    if(tick!=null)h.removeCallbacks(tick);
    tick=()->{
        int time=video.getCurrentPosition();
        String text="";
        for(SrtParser.Cue cue:cues){
            if(cue.start>time)break;
            if(time<=cue.end){text=cue.text;break;}
        }
        if(!text.contentEquals(sub.getText()))sub.setText(text);
        h.postDelayed(tick,250);
    };
    h.post(tick);
 }
 @Override protected void onAuthorized(){startTick();}
 @Override protected void onPause(){
    if(tick!=null)h.removeCallbacks(tick);
    if(video.isPlaying())video.pause();
    super.onPause();
 }
 @Override protected void onActivityResult(int r,int c,Intent d){
    super.onActivityResult(r,c,d);
    if(r!=PICK_SRT||c!=RESULT_OK||d==null||d.getData()==null)return;
    Uri selected=d.getData();
    work((TextView)findViewById(R.id.pickSubtitle),()->{
        try(InputStream in=getContentResolver().openInputStream(selected)){
            List<SrtParser.Cue> parsed=SrtParser.read(in);
            runOnUiThread(()->{
                if(isDestroyed())return;
                cues=parsed;
                Toast.makeText(this,getString(R.string.subtitle_loaded,cues.size()),Toast.LENGTH_SHORT).show();
            });
            return getString(R.string.load_subtitle);
        }
    });
 }
 @Override protected void onDestroy(){h.removeCallbacksAndMessages(null);video.stopPlayback();super.onDestroy();}
}
