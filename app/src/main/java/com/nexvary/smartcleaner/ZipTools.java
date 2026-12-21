package com.nexvary.smartcleaner;
import android.content.*;import android.net.*;import java.io.*;import java.util.*;import java.util.zip.*;
public final class ZipTools{
 public static String list(Context c,Uri u)throws Exception{
  StringBuilder s=new StringBuilder();try(ZipInputStream z=new ZipInputStream(c.getContentResolver().openInputStream(u))){ZipEntry e;int n=0;long left=ArchiveIO.LIMIT;while(n<500&&(e=z.getNextEntry())!=null){left-=ArchiveIO.copy(z,null,left);s.append(e.isDirectory()?"[DIR] ":"").append(e.getName());if(!e.isDirectory()&&e.getSize()>=0)s.append("  ").append(e.getSize()).append(" B");s.append('\n');n++;}}return s.toString();
 }
 public static int extract(Context c,Uri u,File dir)throws Exception{
  try(InputStream in=c.getContentResolver().openInputStream(u)){return ArchiveIO.unpack(in,dir);}
 }
}