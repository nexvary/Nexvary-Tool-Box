package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;import android.net.*;import android.provider.DocumentsContract;import android.database.Cursor;import android.widget.*;import java.io.*;import java.util.*;
public class DualPaneFileManagerActivity extends BaseActivity{
 static final int LEFT=9961,RIGHT=9962;Uri leftTree,rightTree,leftSelected,rightSelected;String leftName,rightName;LinearLayout leftList,rightList;TextView status;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_dual_pane);leftList=findViewById(R.id.leftPane);rightList=findViewById(R.id.rightPane);status=findViewById(R.id.dualStatus);
 findViewById(R.id.pickLeftFolder).setOnClickListener(v->pick(LEFT));findViewById(R.id.pickRightFolder).setOnClickListener(v->pick(RIGHT));
 findViewById(R.id.copyLeftToRight).setOnClickListener(v->{if(leftSelected!=null&&rightTree!=null)copy(leftSelected,leftName,rightTree);});
 findViewById(R.id.copyRightToLeft).setOnClickListener(v->{if(rightSelected!=null&&leftTree!=null)copy(rightSelected,rightName,leftTree);});}
 void pick(int r){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);startActivityForResult(i,r);}
 @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(c!=RESULT_OK||d==null)return;Uri u=d.getData();try{persist(u,d.getFlags()&(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION));}catch(Exception ignored){}if(r==LEFT){leftTree=u;leftSelected=null;}else if(r==RIGHT){rightTree=u;rightSelected=null;}render();}
 void render(){if(leftTree!=null)list(leftTree,leftList,true);if(rightTree!=null)list(rightTree,rightList,false);}
 void list(Uri tree,LinearLayout box,boolean left){box.removeAllViews();try{String root=DocumentsContract.getTreeDocumentId(tree);Uri ch=DocumentsContract.buildChildDocumentsUriUsingTree(tree,root);try(Cursor c=getContentResolver().query(ch,new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID,DocumentsContract.Document.COLUMN_DISPLAY_NAME,DocumentsContract.Document.COLUMN_MIME_TYPE},null,null,null)){while(c!=null&&c.moveToNext()){String id=c.getString(0),name=c.getString(1),mime=c.getString(2);Uri doc=DocumentsContract.buildDocumentUriUsingTree(tree,id);TextView t=new TextView(this);t.setText(android.text.BidiFormatter.getInstance().unicodeWrap(name==null?"":name));t.setTextColor(getColor(R.color.white));t.setPadding(10,12,10,12);t.setBackgroundResource(R.drawable.bg_chip);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,0,0,6);t.setLayoutParams(lp);if(!DocumentsContract.Document.MIME_TYPE_DIR.equals(mime))t.setOnClickListener(v->{if(left){leftSelected=doc;leftName=name;}else{rightSelected=doc;rightName=name;}status.setText(getString(R.string.selected_file,name));});box.addView(t);}}}catch(Exception e){status.setText(getString(R.string.open_failed));}}
 void copy(Uri src,String name,Uri targetTree){
    work(status,()->{
        VaultExport.copy(this,src,targetTree,name);
        runOnUiThread(()->{if(!isDestroyed())render();});
        return getString(R.string.copy_complete,name);
    });
 }
}
