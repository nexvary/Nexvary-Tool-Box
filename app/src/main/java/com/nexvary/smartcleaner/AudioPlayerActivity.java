package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.media.*;import android.widget.*;
public class AudioPlayerActivity extends BaseActivity{
 MediaPlayer mp;TextView st;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_audio_player);st=findViewById(R.id.audioStatus);try{mp=MediaPlayer.create(this,getIntent().getData());st.setText(FileTypeUtils.displayName(this,getIntent().getData()));findViewById(R.id.audioPlay).setOnClickListener(v->{if(mp!=null){if(mp.isPlaying())mp.pause();else mp.start();}});findViewById(R.id.audioStop).setOnClickListener(v->{if(mp!=null){mp.pause();mp.seekTo(0);}});}catch(Exception e){st.setText(getString(R.string.open_failed));}}
 @Override protected void onDestroy(){super.onDestroy();if(mp!=null){mp.release();mp=null;}}
}