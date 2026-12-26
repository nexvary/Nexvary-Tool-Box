package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;import android.net.*;import android.widget.*;import java.io.*;import java.util.*;import java.util.concurrent.*;
public class SubtitleVideoActivity extends BaseActivity{
 static final int PICK_SRT=8101;VideoView video;TextView sub;Uri videoUri;List<SrtParser.Cue> cues=new ArrayList<>();Handler h=new Handler();Runnable tick;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_subtitle_video);video=findViewById(R.id.subtitleVideo);sub=findViewById(R.id.subtitleText);videoUri=getIntent().getData();MediaController mc=new MediaController(this);video.setMediaController(mc);video.setVideoURI(videoUri);findViewById(R.id.pickSubtitle).setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,PICK_SRT);});findViewById(R.id.timing166).setOnClickListener(v->timing());video.setOnPreparedListener(mp->{if(hasWindowFocus()&&SessionGuard.unlocked)video.start();});}
 SubtitleTimeline timeline=new SubtitleTimeline(Collections.emptyList());
 private long delay;
 private Uri subtitleSource;
 void timing(){
    if(subtitleSource==null){Toast.makeText(this,R.string.load_subtitle,Toast.LENGTH_SHORT).show();return;}
    EditText field=new EditText(this);
    field.setSingleLine();
    field.setInputType(android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_SIGNED);
    field.setText(String.format(Locale.ROOT,"%d",delay));
    new AlertDialog.Builder(this).setTitle(R.string.timing166).setMessage(R.string.shift166)
        .setView(field).setNegativeButton(android.R.string.cancel,null)
        .setPositiveButton(R.string.preview166,(d,w)->change(field,false))
        .setNeutralButton(R.string.save166,(d,w)->change(field,true)).show();
 }
 private void change(EditText field,boolean save){
    long value;
    try{
        value=Long.parseLong(field.getText().toString().trim());
        if(value < -3600000 || value > 3600000)throw new NumberFormatException();
    }catch(NumberFormatException invalid){Toast.makeText(this,R.string.range166,Toast.LENGTH_LONG).show();return;}
    delay=value;
    if(save){
        Uri source=subtitleSource;
        work((TextView)findViewById(R.id.timing166),()->{
            File root=getExternalFilesDir(null);
            if(root==null)throw new IOException();
            try(InputStream input=getContentResolver().openInputStream(source)){
                File file=SubtitleTimeline.export(input,value,new File(root,"Subtitles"));
                runOnUiThread(()->{if(!isDestroyed()&&SessionGuard.unlocked)
                    new AlertDialog.Builder(this).setMessage(getString(R.string.saved_to,file.getAbsolutePath()))
                        .setPositiveButton(android.R.string.ok,null).show();});
            }catch(IOException invalid){
                runOnUiThread(()->Toast.makeText(this,R.string.invalid166,Toast.LENGTH_LONG).show());
            }
            return getString(R.string.timing166);
        });
    }
 }
 void startTick(){
    if(tick!=null)h.removeCallbacks(tick);
    tick=()->{
        int time=video.getCurrentPosition();
        String text=timeline.at(time,delay);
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
            SubtitleTimeline next=new SubtitleTimeline(parsed);
            runOnUiThread(()->{
                if(isDestroyed())return;
                timeline=next;
                delay=0;
                subtitleSource=selected;
                cues=parsed;
                Toast.makeText(this,getString(R.string.subtitle_loaded,cues.size()),Toast.LENGTH_SHORT).show();
            });
            return getString(R.string.load_subtitle);
        }
    });
 }
 @Override protected void onDestroy(){h.removeCallbacksAndMessages(null);video.stopPlayback();super.onDestroy();}
}
