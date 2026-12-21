package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.net.*;import android.media.*;import android.graphics.*;import android.widget.*;import java.io.*;
public class VideoFrameActivity extends BaseActivity{
 EditText sec;TextView status;Uri uri;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_video_frame);sec=findViewById(R.id.frameSecond);status=findViewById(R.id.frameStatus);uri=getIntent().getData();findViewById(R.id.extractFrame).setOnClickListener(v->go());}
 void go(){try{long us=(long)(Double.parseDouble(sec.getText().toString())*1000000L);MediaMetadataRetriever r=new MediaMetadataRetriever();r.setDataSource(this,uri);Bitmap b=r.getFrameAtTime(us,MediaMetadataRetriever.OPTION_CLOSEST_SYNC);r.release();if(b==null)throw new Exception("No frame");File d=new File(getExternalFilesDir(null),"Frames");d.mkdirs();File out=new File(d,"frame_"+System.currentTimeMillis()+".jpg");ImageBatch.publish(b,Bitmap.CompressFormat.JPEG,92,out);status.setText(getString(R.string.saved_to,out.getAbsolutePath()));}catch(Exception e){status.setText(R.string.open_failed);}}
}