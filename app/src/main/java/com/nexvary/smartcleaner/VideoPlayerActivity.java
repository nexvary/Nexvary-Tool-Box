package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.widget.*;
public class VideoPlayerActivity extends BaseActivity{
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_video_player);VideoView v=findViewById(R.id.videoView);MediaController c=new MediaController(this);c.setAnchorView(v);v.setMediaController(c);v.setVideoURI(getIntent().getData());v.setOnPreparedListener(mp->v.start());}
}