package com.nexvary.smartcleaner;
import java.io.*;
import java.util.zip.*;
import java.nio.file.Files;

final class ArchiveIO {
 static final long LIMIT=512L*1024*1024;
 static long copy(InputStream in,OutputStream out,long limit)throws IOException{
    if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
    byte[] buf=new byte[32768];long total=0;int n;
    while((n=in.read(buf))!=-1){
        if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
        if((total+=n)>limit)throw new IOException("Size limit exceeded");
        if(out!=null)out.write(buf,0,n);
    }
    return total;
 }
 static void discard(File f){
    if(Files.isSymbolicLink(f.toPath())){f.delete();return;}
    File[] files=f.listFiles();if(files!=null)for(File child:files)discard(child);f.delete();
 }
 static int unpack(InputStream in,File dest)throws IOException{
    File parent=dest.getParentFile();parent.mkdirs();
    File tmp=Files.createTempDirectory(parent.toPath(),".nv-stage-").toFile();
    int count=0,entries=0;long left=LIMIT;
    try{
        // Require a complete central directory. A streaming reader alone accepts a cut-off trailer.
        File raw=File.createTempFile("zip-", ".part",tmp);
        try(OutputStream out=new FileOutputStream(raw)){copy(in,out,LIMIT+(16L<<20));}
        try(ZipFile index=new ZipFile(raw);ZipInputStream stream=new ZipInputStream(new FileInputStream(raw))){
            if(index.size()>2048)throw new IOException();
            java.util.HashSet<String> names=new java.util.HashSet<>();
            ZipEntry e;
            while((e=stream.getNextEntry())!=null){
                String name=e.getName();
                if(++entries>2048||!names.add(name)||name.startsWith("/")||name.contains("\\")
                    ||name.indexOf(0)>=0||name.contains("//")||name.matches("^[a-zA-Z]:.*"))throw new IOException();
                String[] parts=name.split("/");
                if(parts.length>32||parts.length==0)throw new IOException();
                for(String part:parts)if(part.isEmpty()||part.equals("..")||part.equals("."))throw new IOException();
                ZipEntry record=index.getEntry(name);
                if(record==null||!record.getName().equals(name)||record.getSize()>left)throw new IOException();
                // Refuse extreme expansion in addition to the archive-wide byte budget.
                if(record.getSize()<0||record.getCompressedSize()<0||
                    (record.getSize()>(8L<<20)&&record.getCompressedSize()<record.getSize()/1000))throw new IOException();
                File file=new File(tmp,name);
                if(!file.getCanonicalPath().startsWith(tmp.getCanonicalPath()+File.separator))throw new IOException();
                if(e.isDirectory()){
                    Files.createDirectories(file.toPath());
                    copy(stream,null,0);
                }else{
                    Files.createDirectories(file.getParentFile().toPath());
                    if(!file.createNewFile())throw new IOException();
                    try(OutputStream out=new FileOutputStream(file)){left-=copy(stream,out,left);}
                    count++;
                }
                if(e.getCrc()!=record.getCrc()||e.getSize()!=record.getSize())throw new IOException();
            }
            if(entries!=index.size())throw new IOException();
        }
        Files.delete(raw.toPath());
        if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
        if(count==0)throw new IOException();
        Files.move(tmp.toPath(),dest.toPath());return count;
    }finally{if(tmp.exists())discard(tmp);}
 }
}
