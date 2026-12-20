package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;
public class AdvancedToolsActivity extends BaseActivity{
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_advanced_tools);
 bind(R.id.advPasswords,PasswordGeneratorActivity.class);bind(R.id.advClipboard,SmartClipboardActivity.class);bind(R.id.advShred,AppFileShredderActivity.class);bind(R.id.advArchive,SecureArchiveActivity.class);bind(R.id.advBatch,BatchImageCompressorActivity.class);bind(R.id.advCompare,ChecksumCompareActivity.class);
 bind(R.id.advMediaInfo,MediaInfoPickerActivity.class);bind(R.id.advVideoFrame,VideoFramePickerActivity.class);bind(R.id.advPdfStamp,PdfStampPickerActivity.class);}
 void bind(int id,Class<?> c){findViewById(id).setOnClickListener(v->startActivity(new Intent(this,c)));}
}