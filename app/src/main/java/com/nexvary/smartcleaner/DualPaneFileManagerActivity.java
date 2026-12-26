package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;import android.net.*;import android.provider.DocumentsContract;import android.database.Cursor;import android.widget.*;import java.io.*;import java.util.*;
public class DualPaneFileManagerActivity extends BaseActivity{
 static final int LEFT=9961,RIGHT=9962;Uri leftTree,rightTree,leftSelected,rightSelected;String leftName,rightName;LinearLayout leftList,rightList;TextView status;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_dual_pane);leftList=findViewById(R.id.leftPane);rightList=findViewById(R.id.rightPane);status=findViewById(R.id.dualStatus);
 findViewById(R.id.pickLeftFolder).setOnClickListener(v->pick(LEFT));findViewById(R.id.pickRightFolder).setOnClickListener(v->pick(RIGHT));
 findViewById(R.id.copyLeftToRight).setOnClickListener(v->{if(leftSelected!=null&&rightTree!=null)copy(leftSelected,leftName,rightTree);else status.setText(R.string.select_file);});
 findViewById(R.id.copyRightToLeft).setOnClickListener(v->{if(rightSelected!=null&&leftTree!=null)copy(rightSelected,rightName,leftTree);else status.setText(R.string.select_file);});}
 void pick(int r){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);startActivityForResult(i,r);}
 @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(c!=RESULT_OK||d==null||d.getData()==null)return;Uri u=d.getData();try{persist(u,d.getFlags()&(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION));}catch(Exception ignored){}if(r==LEFT){leftTree=u;leftSelected=null;}else if(r==RIGHT){rightTree=u;rightSelected=null;}render();}
 void render(){++revision;if(query!=null)query.cancel();query=new CancellationSignal();if(leftTree!=null)list(leftTree,leftList,true);if(rightTree!=null)list(rightTree,rightList,false);}
 private final java.util.concurrent.ExecutorService folders=java.util.concurrent.Executors.newSingleThreadExecutor();
 private int revision;
 private CancellationSignal query;
 private static final class Entry {
    final Uri uri;final String name;final boolean folder;
    Entry(Uri u,String n,boolean d){uri=u;name=n;folder=d;}
 }
 void list(Uri tree,LinearLayout box,boolean left){
    box.removeAllViews();
    int request=revision;
    CancellationSignal signal=query;
    folders.execute(()->{
        try{
            String root=DocumentsContract.getTreeDocumentId(tree);
            Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(tree,root);
            String[] fields={DocumentsContract.Document.COLUMN_DOCUMENT_ID,
              DocumentsContract.Document.COLUMN_DISPLAY_NAME,DocumentsContract.Document.COLUMN_MIME_TYPE};
            try(Cursor cursor=getContentResolver().query(children,fields,null,null,null,signal)){
                if(cursor==null)throw new IOException();
                List<Entry> batch=new ArrayList<>();
                while(cursor.moveToNext()){
                    signal.throwIfCanceled();
                    Uri child=DocumentsContract.buildDocumentUriUsingTree(tree,cursor.getString(0));
                    String name=cursor.getString(1);
                    batch.add(new Entry(child,name==null?"file":name,DocumentsContract.Document.MIME_TYPE_DIR.equals(cursor.getString(2))));
                    if(batch.size()==24){append(box,left,request,batch);batch=new ArrayList<>();}
                }
                append(box,left,request,batch);
            }
        }catch(Exception failure){
            runOnUiThread(()->{if(request==revision&&!isDestroyed()){box.removeAllViews();status.setText(R.string.open_failed);}});
        }
    });
 }
 private void append(LinearLayout box,boolean left,int request,List<Entry> batch){
    runOnUiThread(()->{
        if(isDestroyed()||isFinishing()||request!=revision)return;
        for(Entry e:batch){
            TextView t=new TextView(this);t.setText(android.text.BidiFormatter.getInstance().unicodeWrap(e.name));
            t.setTextColor(getColor(R.color.white));t.setPadding(10,12,10,12);t.setBackgroundResource(R.drawable.bg_chip);
            t.setMinHeight((int)Math.ceil(48*getResources().getDisplayMetrics().density));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,0,0,6);t.setLayoutParams(lp);
            if(!e.folder){
                t.setFocusable(true);
                t.setOnClickListener(v->{
                    if(request!=revision)return;
                    if(left){leftSelected=e.uri;leftName=e.name;}else{rightSelected=e.uri;rightName=e.name;}
                    status.setText(getString(R.string.selected_file,e.name));
                });
            }
            box.addView(t);
        }
    });
 }
 @Override protected void onDestroy(){
    ++revision;if(query!=null)query.cancel();folders.shutdownNow();super.onDestroy();
 }
 void copy(Uri src,String name,Uri targetTree){
    work(status,()->{
        VaultExport.copy(this,src,targetTree,name);
        runOnUiThread(()->{if(!isDestroyed())render();});
        return getString(R.string.copy_complete,name);
    });
 }
}
