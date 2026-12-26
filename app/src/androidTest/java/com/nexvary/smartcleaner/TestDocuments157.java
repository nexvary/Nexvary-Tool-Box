package com.nexvary.smartcleaner;

import android.database.*;
import android.os.*;
import android.provider.*;
import android.provider.DocumentsContract.Document;
import java.io.*;

/** Isolated test provider. No paths or files from outside the fixture directory. */
public final class TestDocuments157 extends DocumentsProvider {
    File root;
    String mode(){return getContext().getSharedPreferences("fault159",0).getString("mode","");}
    boolean staged(String id){return id.startsWith("nv-")&&id.endsWith(".part");}
    // Fail only writes to new disposable stages. No device disk is filled.
    ParcelFileDescriptor full(File f)throws FileNotFoundException{
        HandlerThread worker=new HandlerThread("fixture-full");worker.start();
        try{
            return getContext().getSystemService(android.os.storage.StorageManager.class)
                .openProxyFileDescriptor(ParcelFileDescriptor.MODE_WRITE_ONLY,new ProxyFileDescriptorCallback(){
                    @Override public long onGetSize(){return f.length();}
                    @Override public int onWrite(long offset,int size,byte[] bytes)throws android.system.ErrnoException{
                        if(offset>=4096){
                            getContext().getSharedPreferences("fault159",0).edit().putBoolean("observed",true).commit();
                            throw new android.system.ErrnoException("write",android.system.OsConstants.ENOSPC);
                        }
                        int n=Math.min(size,4096-(int)offset);
                        try(RandomAccessFile data=new RandomAccessFile(f,"rw")){
                            data.seek(offset);data.write(bytes,0,n);return n;
                        }catch(IOException e){throw new android.system.ErrnoException("write",android.system.OsConstants.EIO);}
                    }
                    @Override public void onRelease(){worker.quitSafely();}
                },new Handler(worker.getLooper()));
        }catch(IOException e){worker.quitSafely();throw new FileNotFoundException(e.toString());}
    }
    public boolean onCreate(){
        root=new File(getContext().getFilesDir(),"fixture157");
        return root.isDirectory()||root.mkdir();
    }
    private boolean nested(String id){return id!=null&&id.matches("dir163-[a-f0-9-]+");}
    File child(String id)throws FileNotFoundException{
        if(id!=null && id.indexOf('/')>0 && nested(id.substring(0,id.indexOf('/')))){
            String leaf=id.substring(id.indexOf('/')+1);
            if(leaf.matches("[a-zA-Z0-9-]+[.][a-z]+"))return new File(root,id);
        }
        if(id==null||id.isEmpty()||id.contains("/")||id.contains("\\")||id.equals(".")||id.equals(".."))throw new FileNotFoundException();
        return new File(root,id);
    }
    public boolean isChildDocument(String parent,String child){return "root".equals(parent)&&!"root".equals(child)||nested(parent)&&child.startsWith(parent+"/");}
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
                case Document.COLUMN_DOCUMENT_ID:row.add(id);break;
                case Document.COLUMN_DISPLAY_NAME:row.add(id.substring(id.lastIndexOf('/')+1));break;
                case Document.COLUMN_SIZE:row.add(id.startsWith("unknown159-")?null:Long.valueOf(f.length()));break;
                case Document.COLUMN_LAST_MODIFIED:row.add(id.startsWith("verify160-")?Long.valueOf(1700000000000L):null);break;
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
        if(nested(id)&&child(id).isDirectory()){
            MatrixCursor rows=cursor(p);
            for(String name:child(id).list())add(rows,id+"/"+name);
            return rows;
        }
        if(!"root".equals(id))throw new FileNotFoundException();
        MatrixCursor c=cursor(p);
        for(String name:root.list())add(c,name);
        return c;
    }
    public String createDocument(String parent,String mime,String name)throws FileNotFoundException{
        if(nested(parent)&&child(parent).isDirectory()&&!name.contains("/")){
            String id=parent+"/"+name;
            try{if(child(id).createNewFile())return id;}catch(IOException ignored){}
            throw new FileNotFoundException();
        }
        if(!"root".equals(parent)||name.contains("/"))throw new FileNotFoundException();
        if(Document.MIME_TYPE_DIR.equals(mime)&&nested(name)){
            if(child(name).mkdir())return name;
            throw new FileNotFoundException();
        }
        try{if(child(name).createNewFile())return name;}catch(IOException ignored){}
        throw new FileNotFoundException();
    }
    public String renameDocument(String id,String name)throws FileNotFoundException{
        if(staged(id)&&mode().equals("rename"))throw new FileNotFoundException("offline before publish");
        if(name.contains("/"))throw new FileNotFoundException();
        if(id.contains("/"))name=id.substring(0,id.indexOf('/')+1)+name;
        if(!child(name).exists()&&child(id).renameTo(child(name)))return name;
        throw new FileNotFoundException();
    }
    public void deleteDocument(String id)throws FileNotFoundException{
        if(!child(id).delete())throw new FileNotFoundException();
    }
    public ParcelFileDescriptor openDocument(String id,String mode,CancellationSignal signal)throws FileNotFoundException{
        File f=child(id);if(!f.isFile())throw new FileNotFoundException();
        if(staged(id)){
            if(mode.contains("w")&&mode().equals("full"))return full(f);
            if(mode.equals("r")&&mode().equals("short")){
                try(RandomAccessFile data=new RandomAccessFile(f,"rw")){data.setLength(7);}
                catch(IOException e){throw new FileNotFoundException(e.toString());}
            }
        }
        return ParcelFileDescriptor.open(f,ParcelFileDescriptor.parseMode(mode));
    }
}
