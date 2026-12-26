package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;import android.net.*;import android.provider.DocumentsContract;import android.database.Cursor;import android.widget.*;import java.io.*;import java.util.*;
public class DualPaneFileManagerActivity extends BaseActivity{
 private final ArrayDeque<Entry> leftPath=new ArrayDeque<>(),rightPath=new ArrayDeque<>();
 static final int LEFT=9961,RIGHT=9962;Uri leftTree,rightTree,leftSelected,rightSelected;String leftName,rightName;LinearLayout leftList,rightList;TextView status;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_dual_pane);leftList=findViewById(R.id.leftPane);rightList=findViewById(R.id.rightPane);status=findViewById(R.id.dualStatus);
 findViewById(R.id.pickLeftFolder).setOnLongClickListener(v->{reuse(LEFT);return true;});
 findViewById(R.id.pickRightFolder).setOnLongClickListener(v->{reuse(RIGHT);return true;});
 findViewById(R.id.pickLeftFolder).setOnClickListener(v->pick(LEFT));findViewById(R.id.pickRightFolder).setOnClickListener(v->pick(RIGHT));
 findViewById(R.id.copyLeftToRight).setOnClickListener(v->{if(leftSelected!=null&&rightTree!=null)copy(leftSelected,leftName,current(false));else status.setText(R.string.select_file);});
 findViewById(R.id.copyRightToLeft).setOnClickListener(v->{if(rightSelected!=null&&leftTree!=null)copy(rightSelected,rightName,current(true));else status.setText(R.string.select_file);});}
 void reuse(int request) {
    StorageVolumePicker.choose(this,request,tree->{
        if(request==LEFT){leftTree=tree;leftPath.clear();leftSelected=null;}
        else {rightTree=tree;rightPath.clear();rightSelected=null;}
        render();
    });
 }
 void pick(int r){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);startActivityForResult(i,r);}
 @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(c!=RESULT_OK||d==null||d.getData()==null)return;Uri u=d.getData();try{persist(u,d.getFlags()&(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION));}catch(Exception ignored){}if(r==LEFT){leftPath.clear();leftTree=u;leftSelected=null;}else if(r==RIGHT){rightPath.clear();rightTree=u;rightSelected=null;}render();}
 private Uri current(boolean left){
    ArrayDeque<Entry> path=left?leftPath:rightPath;
    return path.isEmpty()?(left?leftTree:rightTree):path.peek().uri;
 }
 private void navigate(boolean left,Entry folder){
    ArrayDeque<Entry> path=left?leftPath:rightPath;
    if(folder==null) {
        if(path.isEmpty())return;
        path.pop();
    } else {
        for(Entry parent:path)if(parent.uri.equals(folder.uri))return;
        path.push(folder);
    }
    if(left)leftSelected=null;else rightSelected=null;
    status.setText(path.isEmpty()?"":getString(R.string.selected163,path.peek().name));
    render();
 }
 private void folderAction(LinearLayout box,String title,Runnable click){
    TextView action=new TextView(this);
    action.setText(title);
    action.setTextColor(getColor(R.color.electric_cyan));
    action.setMinHeight(UiPolish.dp(box,48));
    action.setGravity(android.view.Gravity.CENTER_VERTICAL);
    action.setFocusable(true);
    action.setOnClickListener(v->click.run());
    box.addView(action);
 }
 private void create(Uri destination){
    EditText field=new EditText(this);
    field.setSingleLine();
    field.setSaveEnabled(false);
    field.setHint(R.string.name163);
    new AlertDialog.Builder(this).setTitle(R.string.create163).setView(field)
        .setNegativeButton(android.R.string.cancel,null)
        .setPositiveButton(android.R.string.ok,(d,i)->{
            String name=field.getText().toString().trim();
            if(name.isEmpty()||name.equals(".")||name.equals("..")||name.contains("/")||name.contains("\\")
                    ||name.matches(".*[\\p{Cntrl}].*")||name.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>230){
                status.setText(R.string.invalid163);return;
            }
            if(!SessionGuard.unlocked)return;
            work(status,()->{
                String id=VaultExport.folderId(destination);
                Uri parent=DocumentsContract.buildDocumentUriUsingTree(destination,id);
                Uri child=DocumentsContract.createDocument(getContentResolver(),parent,DocumentsContract.Document.MIME_TYPE_DIR,name);
                if(child==null||!DocumentsContract.Document.MIME_TYPE_DIR.equals(getContentResolver().getType(child)))throw new IOException();
                runOnUiThread(()->{if(!isDestroyed())render();});
                return getString(R.string.created163,FileTypeUtils.displayName(this,child));
            });
        }).show();
 }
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
    Uri destination=current(left);
    if(!(left?leftPath:rightPath).isEmpty())folderAction(box,getString(R.string.parent163),()->navigate(left,null));

    int request=revision;
    CancellationSignal signal=query;
    folders.execute(()->{
        try{
            String root=VaultExport.folderId(destination);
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
                runOnUiThread(()->{
                    if(request==revision&&!isDestroyed())folderAction(box,getString(R.string.create163),()->create(destination));
                });
            }
        }catch(Exception failure){
            runOnUiThread(()->{if(request==revision&&!isDestroyed()){status.setText(R.string.open_failed);}});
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
            if(e.folder){
                t.setFocusable(true);
                t.setText(getString(R.string.directory163,t.getText()));
                t.setOnClickListener(v->{if(request==revision)navigate(left,e);});
            } else {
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
