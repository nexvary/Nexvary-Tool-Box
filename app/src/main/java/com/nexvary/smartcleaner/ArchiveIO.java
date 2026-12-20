package com.nexvary.smartcleaner;
import java.io.*;
import java.util.zip.*;
import java.nio.file.Files;

final class ArchiveIO {
 static final long LIMIT=512L*1024*1024;
 static long copy(InputStream in,OutputStream out,long limit)throws IOException{
    byte[] buf=new byte[32768];long total=0;int n;
    while((n=in.read(buf))!=-1){
        if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
        if((total+=n)>limit)throw new IOException("Size limit exceeded");
        if(out!=null)out.write(buf,0,n);
    }
    return total;
 }
 static void discard(File f){
    File[] files=f.listFiles();if(files!=null)for(File child:files)discard(child);f.delete();
 }
 static int unpack(InputStream in,File dest)throws IOException{
    File parent=dest.getParentFile();parent.mkdirs();
    File tmp=Files.createTempDirectory(parent.toPath(),".nv-stage-").toFile();
    int count=0,entries=0;long left=LIMIT;
    try{
        try(ZipInputStream z=new ZipInputStream(in)){
            ZipEntry e;String root=tmp.getCanonicalPath()+File.separator;
            while((e=z.getNextEntry())!=null){
                String name=e.getName();
                if(++entries>2048||name.startsWith("/")||name.contains("\\")||name.split("/").length>32)throw new IOException();
                File file=new File(tmp,name);
                if(!file.getCanonicalPath().startsWith(root))throw new IOException();
                if(e.isDirectory()){file.mkdirs();if(copy(z,null,0)!=0)throw new IOException();continue;}
                file.getParentFile().mkdirs();
                if(!file.createNewFile())throw new IOException();
                try(OutputStream out=new FileOutputStream(file)){left-=copy(z,out,left);}
                count++;
            }
        }
        if(count==0)throw new IOException();
        Files.move(tmp.toPath(),dest.toPath());return count;
    }finally{if(tmp.exists())discard(tmp);}
 }
}
