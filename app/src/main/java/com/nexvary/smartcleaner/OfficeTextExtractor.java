package com.nexvary.smartcleaner;
import android.content.*;import android.net.*;import java.io.*;import java.util.*;import java.util.zip.*;
public final class OfficeTextExtractor{
 public static String extract(Context c,Uri u,String ext)throws Exception{
  StringBuilder out=new StringBuilder();try(ZipInputStream z=new ZipInputStream(c.getContentResolver().openInputStream(u))){ZipEntry e;long left=16777216;int entries=0;while((e=z.getNextEntry())!=null){if(++entries>4096)throw new IOException();
   String n=e.getName();
   boolean take=("docx".equals(ext)&&n.equals("word/document.xml"))||
    ("xlsx".equals(ext)&&(n.equals("xl/sharedStrings.xml")||n.startsWith("xl/worksheets/sheet")))||
    ("pptx".equals(ext)&&n.startsWith("ppt/slides/slide")&&n.endsWith(".xml"));
   if(!take){left-=ArchiveIO.copy(z,null,left);continue;}if(take){ByteArrayOutputStream b=new ByteArrayOutputStream();left-=ArchiveIO.copy(z,b,left);String x=new String(b.toByteArray(),"UTF-8");
    x=x.replaceAll("<w:tab[^>]*/>","\\t").replaceAll("</w:p>","\\n").replaceAll("</a:p>","\\n").replaceAll("</row>","\\n").replaceAll("<[^>]+>"," ");
    x=x.replace("&amp;","&").replace("&lt;","<").replace("&gt;",">").replace("&quot;","\"").replace("&apos;","'");
    x=x.replaceAll("[ \\t]+"," ").replaceAll("\\n +","\\n");out.append(x).append("\\n");
   }}
  }return out.length()==0?"No readable text found.":out.toString().trim();
 }
}