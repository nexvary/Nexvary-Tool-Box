package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;
public class AudioToolboxActivity extends BaseActivity{
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_audio_toolbox);
 bind(R.id.audioExtractTool,AudioExtractActivity.class);bind(R.id.audioInfoTool,MediaInfoPickerActivity.class);bind(R.id.audioPlayerTool,AudioPlayerPickerActivity.class);bind(R.id.audioTrimTool,AudioTrimPickerActivity.class);bind(R.id.audioConvertTool,AudioConvertPickerActivity.class);}
 void bind(int id,Class<?> c){findViewById(id).setOnClickListener(v->startActivity(new Intent(this,c)));}
}