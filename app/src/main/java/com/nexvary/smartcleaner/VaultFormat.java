package com.nexvary.smartcleaner;

import java.io.*;
import java.util.*;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.security.DigestOutputStream;

/** Authenticated metadata and ordered chunks. An authenticated empty record terminates each stream. */
final class VaultFormat {
    static final int MAGIC=0x4e565931, BLOCK=65536;
    static String safe(String n) {
        if(n==null||n.isEmpty()||n.equals(".")||n.equals(".."))return "file";
        return n.replaceAll("[/\\\\\\p{Cntrl}\\u202a-\\u202e\\u2066-\\u2069]","_");
    }
    static boolean hasPreviousData(File root,File external)throws IOException{
        for(File d:new File[]{new File(root,"vault"),new File(root,"media_vault"),new File(external,"Secure Archives")}){
            if(java.nio.file.Files.notExists(d.toPath()))continue;
            if(java.nio.file.Files.isSymbolicLink(d.toPath()))throw new IOException();
            String[] children=d.list();
            if(children==null)throw new IOException();
            for(String n:children)if(n.endsWith(".nvy")||n.endsWith(".nva"))return true;
        }
        return false;
    }
    static final class UnsupportedFormat extends IOException {}
    private final SecretKey key;
    VaultFormat(SecretKey key){this.key=key;}
    private byte[] aad(UUID id,int index){
        return ByteBuffer.allocate(24).putInt(MAGIC).putLong(id.getMostSignificantBits()).putLong(id.getLeastSignificantBits()).putInt(index).array();
    }
    void save(InputStream in, File dest,String name,String type)throws Exception{
        if(!java.nio.file.Files.notExists(dest.toPath(),java.nio.file.LinkOption.NOFOLLOW_LINKS))
            throw new java.nio.file.FileAlreadyExistsException(dest.getName());
        MessageDigest inputHash=MessageDigest.getInstance("SHA-256");
        File tmp=VaultStages.create(dest.getAbsoluteFile().getParentFile());
        try{
            try(DataOutputStream out=new DataOutputStream(new BufferedOutputStream(new FileOutputStream(tmp)))){
                UUID id=UUID.randomUUID();
                out.writeInt(MAGIC);out.writeLong(id.getMostSignificantBits());out.writeLong(id.getLeastSignificantBits());
                ByteArrayOutputStream b=new ByteArrayOutputStream();
                DataOutputStream meta=new DataOutputStream(b);
                meta.writeUTF(safe(name));meta.writeUTF(type==null?"application/octet-stream":type);
                if(b.size()>BLOCK)throw new IOException();
                write(out,id,0,b.toByteArray(),b.size());
                byte[] buf=new byte[BLOCK];int i=1,n;
                while((n=in.read(buf))!=-1){
                    if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
                    if(n>0){inputHash.update(buf,0,n);write(out,id,i++,buf,n);}
                }
                write(out,id,i,buf,0);
            }
            if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
            // Authenticate the entire staged record, including the terminator, before publication.
            MessageDigest check=MessageDigest.getInstance("SHA-256");
            String[] restored;
            try(DigestOutputStream sink=new DigestOutputStream(new OutputStream(){
                @Override public void write(int value){}
                @Override public void write(byte[] data,int start,int size){}
            },check)){
                restored=load(tmp,sink);
            }
            if(!safe(name).equals(restored[0]) || !MessageDigest.isEqual(inputHash.digest(),check.digest()))
                throw new IOException("Vault verification failed");
            if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
            java.nio.file.Files.move(tmp.toPath(),dest.toPath());
        }finally{VaultStages.release(tmp);}
    }
    private void write(DataOutputStream out,UUID id,int i,byte[] data,int len)throws Exception{
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key);
        c.updateAAD(aad(id,i));out.writeInt(len);out.write(c.getIV());out.write(c.doFinal(data,0,len));
    }
    private byte[] read(DataInputStream in,UUID id,int i)throws Exception{
        int n=in.readInt();if(n<0||n>BLOCK)throw new IOException();
        byte[] iv=new byte[12],data=new byte[n+16];in.readFully(iv);in.readFully(data);
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE,key,new GCMParameterSpec(128,iv));c.updateAAD(aad(id,i));
        return c.doFinal(data);
    }
    String[] load(File f,OutputStream out)throws Exception{
        try(DataInputStream in=new DataInputStream(new BufferedInputStream(new FileInputStream(f)))){
            int first=in.readInt();
            if(first!=MAGIC){
                if(first!=12)throw new UnsupportedFormat();
                if(out!=null){
                    byte[] iv=new byte[first];in.readFully(iv);
                    Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.DECRYPT_MODE,key,new GCMParameterSpec(128,iv));
                    byte[] buf=new byte[BLOCK];int n;
                    while((n=in.read(buf))!=-1){if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();byte[] b=c.update(buf,0,n);if(b!=null)out.write(b);}
                    out.write(c.doFinal());
                }
                return new String[]{"legacy-"+safe(f.getName().replaceFirst("[.]nvy$","")),"application/octet-stream"};
            }
            UUID id=new UUID(in.readLong(),in.readLong());
            DataInputStream meta=new DataInputStream(new ByteArrayInputStream(read(in,id,0)));
            String[] result={safe(meta.readUTF()),meta.readUTF()};
            if(out!=null){
                for(int i=1;;i++){
                    if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
                    byte[] data=read(in,id,i);if(data.length==0)break;out.write(data);
                }
                if(in.read()!=-1)throw new IOException();
            }
            return result;
        }
    }
}
