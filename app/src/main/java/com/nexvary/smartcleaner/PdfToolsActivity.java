package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;import android.net.*;import android.widget.*;import java.io.*;import java.util.*;import java.util.concurrent.*;
public class PdfToolsActivity extends BaseActivity{
 static final int PICK_MERGE=8201;Uri current;TextView status;EditText page;final ExecutorService ex=Executors.newSingleThreadExecutor();
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_pdf_tools);status=findViewById(R.id.pdfToolsStatus);page=findViewById(R.id.pdfPageNumber);current=getIntent().getData();findViewById(R.id.exportPdfPage).setOnClickListener(v->exportPage());findViewById(R.id.mergePdfs).setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("application/pdf");i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,PICK_MERGE);});if(getIntent().getBooleanExtra("merge",false)){
    findViewById(R.id.arrange165).setVisibility(android.view.View.GONE);
    page.setVisibility(android.view.View.GONE);findViewById(R.id.exportPdfPage).setVisibility(android.view.View.GONE);
    if(b==null)onActivityResult(PICK_MERGE,RESULT_OK,getIntent());
    // The selected input page count must never overwrite the merge result.
    return;
 }else findViewById(R.id.mergePdfs).setVisibility(android.view.View.GONE);
 findViewById(R.id.arrange165).setOnClickListener(v->arrange());
 if(current!=null)ex.execute(()->{try{int n=PdfTools.pageCount(this,current);runOnUiThread(()->status.setText(getString(R.string.pdf_pages,n)));}catch(Exception e){}});}
 void arrange(){
    if(current==null)return;
    EditText order=new EditText(this);
    order.setSingleLine();
    order.setSaveEnabled(false);
    order.setHint(R.string.order165);
    order.setImportantForAutofill(android.view.View.IMPORTANT_FOR_AUTOFILL_NO);
    new AlertDialog.Builder(this).setTitle(R.string.organize165).setMessage(R.string.keep165)
        .setView(order).setNegativeButton(android.R.string.cancel,null)
        .setPositiveButton(R.string.rotation165,(d,w)->{
            String selection=order.getText().toString();
            new AlertDialog.Builder(this).setTitle(R.string.rotation165)
                .setItems(new String[]{"0°","90°","180°","270°"},(dialog,turns)->{
                    if(!SessionGuard.unlocked)return;
                    work(status,()->{
                        File root=getExternalFilesDir(null);
                        if(root==null)throw new IOException();
                        File directory=new File(root,"PDF Tools");
                        if(!directory.isDirectory()&&!directory.mkdirs())throw new IOException();
                        File output=new File(directory,"pages_"+UUID.randomUUID()+".pdf");
                        try{PdfTools.arrange(this,current,selection,turns,output);}
                        catch(IllegalArgumentException invalid){return getString(R.string.invalid165);}
                        return getString(R.string.saved_to,output.getAbsolutePath());
                    });
                }).setNegativeButton(android.R.string.cancel,null).show();
        }).show();
 }
 void exportPage(){if(current==null)return;int idx;try{idx=Math.max(0,Integer.parseInt(page.getText().toString())-1);}catch(Exception e){idx=0;}final int p=idx;ex.execute(()->{try{File d=new File(getExternalFilesDir(null),"PDF Tools");d.mkdirs();File out=new File(d,"page_"+(p+1)+"_"+System.currentTimeMillis()+".pdf");PdfTools.exportPage(this,current,p,out);runOnUiThread(()->status.setText(getString(R.string.saved_to,out.getAbsolutePath())));}catch(Exception e){runOnUiThread(()->status.setText(R.string.open_failed));}});}
 @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(r!=PICK_MERGE||c!=RESULT_OK||d==null)return;ArrayList<Uri> us=new ArrayList<>();if(d.getClipData()!=null)for(int i=0;i<d.getClipData().getItemCount();i++)us.add(d.getClipData().getItemAt(i).getUri());else if(d.getData()!=null)us.add(d.getData());if(us.isEmpty())return;ex.execute(()->{try{File dir=new File(getExternalFilesDir(null),"PDF Tools");dir.mkdirs();File out=new File(dir,"merged_"+System.currentTimeMillis()+".pdf");PdfTools.merge(this,us.toArray(new Uri[0]),out);runOnUiThread(()->status.setText(getString(R.string.saved_to,out.getAbsolutePath())));}catch(Exception e){runOnUiThread(()->status.setText(R.string.open_failed));}});}
 @Override protected void onDestroy(){super.onDestroy();ex.shutdownNow();}
}