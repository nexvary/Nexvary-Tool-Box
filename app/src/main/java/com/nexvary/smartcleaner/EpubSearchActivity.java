package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;import android.net.*;import android.widget.*;import java.io.*;import java.util.zip.*;import java.util.*;
public class EpubSearchActivity extends BaseActivity{
 static final int PICK=9601;Uri uri;EditText q;TextView out;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_epub_search);q=findViewById(R.id.epubSearchQuery);out=findViewById(R.id.epubSearchResult);findViewById(R.id.pickEpubSearch).setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("application/epub+zip");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,PICK);});findViewById(R.id.runEpubSearch).setOnClickListener(v->run());}
 @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(r==PICK&&c==RESULT_OK&&d!=null){uri=d.getData();out.setText(FileTypeUtils.displayName(this,uri));}}
 void run(){
    Uri selected=uri;
    String needle=q.getText().toString().trim();
    if(selected==null||needle.isEmpty()){out.setText(R.string.open_failed);return;}
    work(out,()->DocumentSearch.find(this,DocumentSearch.epub(this,selected),needle,R.string.no_matches));
 }
}
