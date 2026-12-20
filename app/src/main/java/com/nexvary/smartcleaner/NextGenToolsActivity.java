package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;
public class NextGenToolsActivity extends BaseActivity{
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_nextgen_tools);
 bind(R.id.nextSign,DigitalSignatureActivity.class);bind(R.id.nextDual,DualPaneFileManagerActivity.class);bind(R.id.nextEpubSearch,EpubSearchActivity.class);bind(R.id.nextPdfSearch,PdfTextSearchActivity.class);
 bind(R.id.nextAudioExtract,AudioExtractActivity.class);bind(R.id.nextMetadata,MetadataEditorActivity.class);bind(R.id.nextQr,QrGeneratorActivity.class);bind(R.id.nextBarcode,BarcodeImageReaderActivity.class);bind(R.id.nextMediaVault,MediaVaultActivity.class);}
 void bind(int id,Class<?> c){findViewById(id).setOnClickListener(v->startActivity(new Intent(this,c)));}
}