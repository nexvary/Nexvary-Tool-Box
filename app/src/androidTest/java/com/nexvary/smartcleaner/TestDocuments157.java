package com.nexvary.smartcleaner;

import android.database.*;
import android.os.*;
import android.provider.*;
import android.provider.DocumentsContract.Document;
import java.io.*;

/** Isolated test provider. No paths or files from outside the fixture directory. */
public final class TestDocuments157 extends DocumentsProvider {
    File root;
    public boolean onCreate(){
        root=new File(getContext().getFilesDir(),"fixture157");
        return root.isDirectory()||root.mkdir();
    }
    File child(String id)throws FileNotFoundException{
        if(id==null||id.isEmpty()||id.contains("/")||id.contains("\\")||id.equals(".")||id.equals(".."))throw new FileNotFoundException();
        return new File(root,id);
    }
    public boolean isChildDocument(String parent,String child){return "root".equals(parent)&&!"root".equals(child);}
    public Cursor queryRoots(String[] p){return new MatrixCursor(p!=null?p:new String[]{DocumentsContract.Root.COLUMN_ROOT_ID});}
    MatrixCursor cursor(String[] p){
        return new MatrixCursor(p!=null?p:new String[]{Document.COLUMN_DOCUMENT_ID,Document.COLUMN_DISPLAY_NAME,Document.COLUMN_SIZE,Document.COLUMN_MIME_TYPE,Document.COLUMN_FLAGS});
    }
    void add(MatrixCursor c,String id)throws FileNotFoundException{
        File f="root".equals(id)?root:child(id);
        if(!f.exists())throw new FileNotFoundException();
        MatrixCursor.RowBuilder row=c.newRow();
        for(String col:c.getColumnNames()){
            switch(col){
                case Document.COLUMN_DOCUMENT_ID:case Document.COLUMN_DISPLAY_NAME:row.add(id);break;
                case Document.COLUMN_SIZE:row.add(id.startsWith("unknown159-")?null:Long.valueOf(f.length()));break;
                case Document.COLUMN_FLAGS:row.add(0);break;
                case Document.COLUMN_MIME_TYPE:row.add(f.isDirectory()?Document.MIME_TYPE_DIR:"application/octet-stream");break;
                default:row.add(null);
            }
        }
    }
    public Cursor queryDocument(String id,String[] p)throws FileNotFoundException{
        MatrixCursor c=cursor(p);add(c,id);return c;
    }
    public Cursor queryChildDocuments(String id,String[] p,String order)throws FileNotFoundException{
        if(!"root".equals(id))throw new FileNotFoundException();
        MatrixCursor c=cursor(p);
        for(String name:root.list())add(c,name);
        return c;
    }
    public String createDocument(String parent,String mime,String name)throws FileNotFoundException{
        if(!"root".equals(parent))throw new FileNotFoundException();
        try{if(child(name).createNewFile())return name;}catch(IOException ignored){}
        throw new FileNotFoundException();
    }
    public String renameDocument(String id,String name)throws FileNotFoundException{
        if(!child(name).exists()&&child(id).renameTo(child(name)))return name;
        throw new FileNotFoundException();
    }
    public void deleteDocument(String id)throws FileNotFoundException{
        if(!child(id).delete())throw new FileNotFoundException();
    }
    public ParcelFileDescriptor openDocument(String id,String mode,CancellationSignal signal)throws FileNotFoundException{
        File f=child(id);if(!f.isFile())throw new FileNotFoundException();
        return ParcelFileDescriptor.open(f,ParcelFileDescriptor.parseMode(mode));
    }
}
