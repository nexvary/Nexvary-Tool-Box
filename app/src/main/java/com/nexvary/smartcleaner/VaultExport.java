package com.nexvary.smartcleaner;
import android.app.*;
import android.content.*;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.widget.*;
import java.io.*;
import java.security.*;
import java.util.UUID;

/** Never open an existing user document for writing. Stage and verify the new sibling before renaming. */
final class VaultExport {
 static String folderId(Uri tree) {
    if (!DocumentsContract.isTreeUri(tree)) throw new IllegalArgumentException();
    // A nested tree/document URI must never silently fall back to the granted root.
    return tree.getPathSegments().size()==2?DocumentsContract.getTreeDocumentId(tree):DocumentsContract.getDocumentId(tree);
 }
 static void publish(Context ctx,File src,Uri tree,String name)throws Exception{
    File tmp=File.createTempFile("nv-",".part",ctx.getCacheDir());
    try{
        MessageDigest md=MessageDigest.getInstance("SHA-256");
        String[] meta;
        try(OutputStream out=new DigestOutputStream(new FileOutputStream(tmp),md)){
            meta=VaultCrypto.reader().load(src,out);
        }
        publishFile(ctx,tmp,tree,name,meta[1],md.digest());
    }finally{tmp.delete();}
 }
 static Uri publishFile(Context ctx,File tmp,Uri tree,String name,String mime,byte[] expected)throws Exception{
        ContentResolver cr=ctx.getContentResolver();
        String parentId=folderId(tree);
        Uri parent=DocumentsContract.buildDocumentUriUsingTree(tree,parentId);
        MessageDigest md=MessageDigest.getInstance("SHA-256");
        Uri stage=DocumentsContract.createDocument(cr,parent,mime,"nv-"+UUID.randomUUID()+".part");
        if(stage==null)throw new IOException();
        final Uri created=stage;
        try{
            try(InputStream in=new FileInputStream(tmp);OutputStream out=cr.openOutputStream(stage)){
                if(ArchiveIO.copy(in,out,tmp.length())!=tmp.length())throw new IOException();
            }
            try(InputStream in=new DigestInputStream(cr.openInputStream(stage),md)){
                if(ArchiveIO.copy(in,null,tmp.length())!=tmp.length()||!MessageDigest.isEqual(md.digest(),expected))throw new IOException();
            }
            if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
            Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(tree,parentId);
            String safe=VaultFormat.safe(name);
            if(safe.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>230)throw new IOException();
            try(android.database.Cursor cursor=cr.query(children,new String[]{DocumentsContract.Document.COLUMN_DISPLAY_NAME},null,null,null)){
                if(cursor==null)throw new IOException();
                while(cursor.moveToNext())if(safe.equalsIgnoreCase(cursor.getString(0))){
                    safe=UUID.randomUUID().toString().substring(0,8)+"-"+safe;break;
                }
            }
            if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
            Uri published=DocumentsContract.renameDocument(cr,stage,safe);
            if(published==null)throw new IOException();
            // Some providers implement rename as a second copy. Reopen the returned URI.
            stage=null;
            try(InputStream raw=cr.openInputStream(published)){
                if(raw==null)throw new IOException();
                md.reset();
                try(DigestInputStream data=new DigestInputStream(raw,md)){
                    if(ArchiveIO.copy(data,null,tmp.length())!=tmp.length()
                            ||!MessageDigest.isEqual(md.digest(),expected))throw new IOException();
                }
            }catch(Exception verification){
                // Only remove the new sibling when the provider retained its identity.
                if(published.equals(created)){
                    try{
                        if(!DocumentsContract.deleteDocument(cr,published))
                            throw new IOException("Provider left unverified output");
                    }catch(Exception cleanup){verification.addSuppressed(cleanup);}
                }
                throw new IOException("Unverified destination; inspect exported copy",verification);
            }
            return published;
        }catch(Exception e){
            try{if(stage!=null)DocumentsContract.deleteDocument(cr,stage);}catch(Exception ignored){}
            throw e;
        }
 }

 static void copy(Context ctx,Uri src,Uri tree,String name)throws Exception{
    ContentResolver cr=ctx.getContentResolver();
    File tmp=File.createTempFile("nv-",".part",ctx.getCacheDir());
    try{
        MessageDigest md=MessageDigest.getInstance("SHA-256");
        try(InputStream in=cr.openInputStream(src);OutputStream out=new DigestOutputStream(new FileOutputStream(tmp),md)){
            ArchiveIO.copy(in,out,Long.MAX_VALUE);
        }
        String mime=cr.getType(src);
        publishFile(ctx,tmp,tree,name,mime==null?"application/octet-stream":mime,md.digest());
    }finally{tmp.delete();}
 }
}