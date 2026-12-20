package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;
public class DocumentLabActivity extends BaseActivity{
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_document_lab);
 bind(R.id.labFiles,UniversalFileHubActivity.class);bind(R.id.labEpub,EpubPickerActivity.class);bind(R.id.labPdf,PdfToolsPickerActivity.class);
 bind(R.id.labSubtitles,SubtitleVideoPickerActivity.class);bind(R.id.labVault,FileVaultActivity.class);bind(R.id.labDuplicates,DuplicateDocumentFinderActivity.class);
 bind(R.id.labOrganizer,FolderOrganizerActivity.class);bind(R.id.labConverter,UniversalConverterActivity.class);bind(R.id.labScanner,DocumentScannerActivity.class);bind(R.id.labBackup,LocalBackupActivity.class);}
 void bind(int id,Class<?> c){findViewById(id).setOnClickListener(v->startActivity(new Intent(this,c)));}
}