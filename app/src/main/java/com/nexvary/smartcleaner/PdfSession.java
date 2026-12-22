package com.nexvary.smartcleaner;

import android.content.Context;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.Build;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import com.tom_roush.pdfbox.text.PDFTextStripper;
import com.tom_roush.pdfbox.pdmodel.PDPage;
import java.io.*;
import java.util.*;
import java.util.regex.*;

/** One document per picker grant. The UI owns this session, one worker owns extraction. */
final class PdfSession {
    interface Preview { void show(String s); }
    final Uri source;
    private volatile List<String> index;
    private volatile boolean closed;
    PdfSession(Uri uri){source=uri;}
    synchronized void close(){closed=true;index=null;}
    private void check() throws InterruptedIOException {
        if(closed||Thread.currentThread().isInterrupted())throw new InterruptedIOException();
    }
    static final class Metrics {
        long open,parse,extract,lookup,first=-1;
        int count,pages;
        boolean cached;
        String engine="session";
    }
    private final class Scan {
        final Context context;
        final Pattern pattern;
        final ArrayList<String> pages=new ArrayList<>();
        final Preview preview;
        final Metrics metrics;
        final StringBuilder lines=new StringBuilder();
        final long start=SystemClock.elapsedRealtime();
        int length;
        boolean text;
        Scan(Context c,String q,Preview listener,Metrics m)throws IOException{
            if(q.isEmpty()||q.length()>512)throw new IOException();
            context=c;preview=listener;metrics=m;
            pattern=Pattern.compile(java.text.Normalizer.normalize(q,java.text.Normalizer.Form.NFKC),Pattern.LITERAL|Pattern.CASE_INSENSITIVE|Pattern.UNICODE_CASE);
        }
        void add(String page)throws IOException {
            check();
            if(page.length()>DocumentSearch.MAX_CHARS-length||pages.size()>=10000)throw new IOException();
            page=java.text.Normalizer.normalize(page,java.text.Normalizer.Form.NFKC);
            if(page.length()>DocumentSearch.MAX_CHARS-length)throw new IOException();
            length+=page.length();
            pages.add(page);
            metrics.pages=pages.size();
            long t=SystemClock.elapsedRealtime();
            if(!page.trim().isEmpty())text=true;
            Matcher matches=pattern.matcher(page);
            while(matches.find()){
                check();
                if(++metrics.count<=100){
                    int a=page.offsetByCodePoints(matches.start(),-Math.min(55,page.codePointCount(Math.max(0,matches.start()-55),matches.start())));
                    int b=page.offsetByCodePoints(matches.end(),Math.min(55,page.codePointCount(matches.end(),Math.min(page.length(),matches.end()+55))));
                    lines.append("\n\n").append(context.getString(R.string.page158,pages.size())).append(" · ").append(page,a,b);
                    if(metrics.count==1){
                        metrics.first=SystemClock.elapsedRealtime()-start;
                        preview.show(context.getString(R.string.working)+lines);
                    }
                }
            }
            metrics.lookup+=SystemClock.elapsedRealtime()-t;
        }
    }
    String run(Context c,String query,Preview preview,Metrics m)throws IOException{
        check();
        Scan scan=new Scan(c,query,preview,m);
        List<String> current=index;
        m.cached=current!=null;
        if(current!=null){
            for(String s:current)scan.add(s);
        }else{
            long t=SystemClock.elapsedRealtime();
            boolean nativeRead=false;
            if(Build.VERSION.SDK_INT>=35){
                try{nativeRead=platform(scan);}
                catch(IllegalArgumentException|UnsupportedOperationException unsupported){
                    if(!scan.pages.isEmpty())throw new IOException(unsupported);
                }
            }
            if(!nativeRead)portable(scan);
            check();
            m.extract=SystemClock.elapsedRealtime()-t-m.open-m.parse-m.lookup;
            synchronized(this){check();index=scan.pages;}
        }
        if(!scan.text)return c.getString(R.string.no_layer158);
        return c.getString(R.string.matches_found,m.count)+(m.count>100?c.getString(R.string.limit158):"")+scan.lines;
    }
    @android.annotation.TargetApi(35)
    private boolean platform(Scan scan)throws IOException{
        Metrics m=scan.metrics;
        long t=SystemClock.elapsedRealtime();
        try(ParcelFileDescriptor fd=scan.context.getContentResolver().openFileDescriptor(source,"r")){
            if(fd==null||fd.getStatSize()<0)return false;
            m.open=SystemClock.elapsedRealtime()-t;
            t=SystemClock.elapsedRealtime();
            try(PdfRenderer renderer=new PdfRenderer(fd)){
                m.parse=SystemClock.elapsedRealtime()-t;
                m.engine="PdfRenderer";
                if(renderer.getPageCount()>10000)throw new IOException();
                for(int i=0;i<renderer.getPageCount();i++){
                    check();
                    try(PdfRenderer.Page page=renderer.openPage(i)){
                        StringBuilder buffer=new StringBuilder();
                        for(android.graphics.pdf.content.PdfPageTextContent block:page.getTextContents()){
                            String s=block.getText();
                            if(s.length()+1>DocumentSearch.MAX_CHARS-scan.length-buffer.length())throw new IOException();
                            buffer.append(s).append('\n');
                        }
                        scan.add(buffer.toString());
                    }
                }
            }
        }
        return true;
    }
    private void portable(Scan scan)throws IOException{
        check();
        long t=SystemClock.elapsedRealtime();
        scan.metrics.engine="PDFBox";
        try(var doc=PdfTools.read(scan.context,source)){
            scan.metrics.parse=SystemClock.elapsedRealtime()-t;
            if(doc.getNumberOfPages()>10000)throw new IOException();
            StringBuilder line=new StringBuilder();
            Writer bounded=new Writer(){
                public void write(char[] b,int offset,int n)throws IOException{
                    check();
                    if(n>DocumentSearch.MAX_CHARS-scan.length-line.length())throw new IOException();
                    line.append(b,offset,n);
                }
                public void flush(){}
                public void close(){}
            };
            new PDFTextStripper(){
                @Override protected void startPage(PDPage p)throws IOException{
                    check();
                    while(scan.pages.size()+1<getCurrentPageNo())scan.add("");
                    super.startPage(p);
                }
                @Override protected void endPage(PDPage p)throws IOException{
                    super.endPage(p);
                    scan.add(line.toString());
                    line.setLength(0);
                }
            }.writeText(doc,bounded);
            while(scan.pages.size()<doc.getNumberOfPages())scan.add("");
        }
    }
}
