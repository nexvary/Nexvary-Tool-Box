package com.nexvary.smartcleaner;
import android.content.*;import android.net.*;import java.io.*;import java.util.*;import java.util.zip.*;
public final class ZipTools{
 public static String list(Context c,Uri u)throws Exception{
  StringBuilder s=new StringBuilder();try(ZipInputStream z=new ZipInputStream(c.getContentResolver().openInputStream(u))){ZipEntry e;int n=0;while((e=z.getNextEntry())!=null&&n<500){s.append(e.isDirectory()?"📁 ":"📄 ").append(e.getName());if(!e.isDirectory()&&e.getSize()>=0)s.append("  ").append(e.getSize()).append(" B");s.append('\n');n++;}}return s.toString();
 }
 public static int extract(Context c,Uri u,File dir)throws Exception{
  int count=0;String root=dir.getCanonicalPath()+File.separator;try(ZipInputStream z=new ZipInputStream(c.getContentResolver().openInputStream(u))){ZipEntry e;byte[]buf=new byte[8192];while((e=z.getNextEntry())!=null){File f=new File(dir,e.getName());String can=f.getCanonicalPath();if(!can.startsWith(root))continue;if(e.isDirectory()){f.mkdirs();continue;}File parent=f.getParentFile();if(parent!=null)parent.mkdirs();try(OutputStream o=new FileOutputStream(f)){int r;while((r=z.read(buf))>0)o.write(buf,0,r);}count++;}}return count;
 }
}