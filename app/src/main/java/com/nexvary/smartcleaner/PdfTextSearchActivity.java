package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;import android.net.*;import android.widget.*;import java.io.*;import java.util.*;import java.util.regex.*;import java.util.zip.*;
public class PdfTextSearchActivity extends BaseActivity{
 static final int PICK=9971;Uri uri;EditText query;TextView out;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_pdf_search);query=findViewById(R.id.pdfSearchQuery);out=findViewById(R.id.pdfSearchResult);findViewById(R.id.pickPdfSearch).setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("application/pdf");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,PICK);});findViewById(R.id.runPdfSearch).setOnClickListener(v->run());}
 @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(r==PICK&&c==RESULT_OK&&d!=null){uri=d.getData();out.setText(FileTypeUtils.displayName(this,uri));}}
 void run(){
    Uri selected=uri;
    String needle=query.getText().toString().trim();
    if(selected==null||needle.isEmpty()){out.setText(R.string.open_failed);return;}
    work(out,()->DocumentSearch.find(this,DocumentSearch.pdf(this,selected),needle,R.string.pdf_search_limited_none));
 }
}
