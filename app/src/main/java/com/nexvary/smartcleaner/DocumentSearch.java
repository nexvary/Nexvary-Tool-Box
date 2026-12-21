package com.nexvary.smartcleaner;

import android.content.Context;
import android.net.Uri;
import com.tom_roush.pdfbox.text.PDFTextStripper;
import java.io.*;
import java.util.Locale;
import java.util.regex.*;
import java.util.zip.*;

/** Bounded text extraction shared by reading and search. No OCR or silent prefix-only matches. */
final class DocumentSearch {
    static final int MAX_CHARS=1500000;
    static String epub(Context c,Uri uri)throws IOException {
        StringBuilder result=new StringBuilder();
        int count=0;
        long remaining=32L<<20;
        try(ZipInputStream z=new ZipInputStream(c.getContentResolver().openInputStream(uri))){
            ZipEntry e;
            while((e=z.getNextEntry())!=null){
                if(++count>4096)throw new IOException();
                String n=e.getName().toLowerCase(Locale.ROOT);
                if(e.isDirectory()||!(n.endsWith(".xhtml")||n.endsWith(".html")||n.endsWith(".htm"))){
                    remaining-=ArchiveIO.copy(z,null,remaining);
                    continue;
                }
                ByteArrayOutputStream bytes=new ByteArrayOutputStream();
                remaining-=ArchiveIO.copy(z,bytes,Math.min(4L<<20,remaining));
                String text=android.text.Html.fromHtml(bytes.toString("UTF-8"),android.text.Html.FROM_HTML_MODE_COMPACT).toString();
                if(result.length()+text.length()+2>MAX_CHARS)throw new IOException();
                result.append(text).append("\n\n");
            }
        }
        return result.toString().trim();
    }
    static String pdf(Context c,Uri uri)throws IOException {
        StringBuilder text=new StringBuilder();
        try(var doc=PdfTools.read(c,uri)){
            new PDFTextStripper().writeText(doc,new Writer(){
                public void write(char[] buf,int offset,int count)throws IOException {
                    if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
                    if(count>MAX_CHARS-text.length())throw new IOException();
                    text.append(buf,offset,count);
                }
                public void flush(){}
                public void close(){}
            });
        }
        return text.toString();
    }
    static String find(Context c,String value,String needle,int none)throws IOException {
        if(needle.isEmpty()||needle.length()>512)throw new IOException();
        Matcher m=Pattern.compile(needle,Pattern.LITERAL|Pattern.CASE_INSENSITIVE|Pattern.UNICODE_CASE).matcher(value);
        StringBuilder hits=new StringBuilder();
        int count=0;
        while(m.find()){
            if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
            if(++count<=100)hits.append("\n\n• ").append(value,Math.max(0,m.start()-90),Math.min(value.length(),m.end()+90));
        }
        return count==0?c.getString(none):c.getString(R.string.matches_found,count)+hits;
    }
}
