package com.nexvary.smartcleaner;
import android.graphics.*;
import android.graphics.pdf.PdfDocument;
import android.text.*;
import java.io.*;
import java.nio.charset.StandardCharsets;

final class TextPages {
 static int write(InputStream in,File output)throws IOException{
    StringBuilder text=new StringBuilder();
    try(Reader reader=new InputStreamReader(in,StandardCharsets.UTF_8.newDecoder())){
        char[] buf=new char[8192];int n;
        while((n=reader.read(buf))!=-1){
            if(text.length()+n>500000)throw new IOException("500000");
            text.append(buf,0,n);
        }
    }
    if(text.length()==0)throw new IOException();
    TextPaint paint=new TextPaint(Paint.ANTI_ALIAS_FLAG);paint.setTextSize(24);
    StaticLayout layout=StaticLayout.Builder.obtain(text,0,text.length(),paint,1140)
        .setBreakStrategy(android.graphics.text.LineBreaker.BREAK_STRATEGY_SIMPLE).setLineSpacing(4,1).build();
    File tmp=File.createTempFile("text-", ".part",output.getParentFile());
    int pages=0;
    try{
        PdfDocument pdf=new PdfDocument();try{
            int line=0;
            while(line<layout.getLineCount()){
                if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
                int top=layout.getLineTop(line),first=line;
                while(line<layout.getLineCount()&&layout.getLineBottom(line)-top<=1654)line++;
                if(first==line||++pages>2000)throw new IOException();
                PdfDocument.Page page=pdf.startPage(new PdfDocument.PageInfo.Builder(1240,1754,pages).create());
                try{
                    Canvas canvas=page.getCanvas();canvas.translate(50,50-top);
                    canvas.clipRect(0,top,1140,layout.getLineBottom(line-1));layout.draw(canvas);
                }finally{pdf.finishPage(page);}
            }
            try(OutputStream out=new FileOutputStream(tmp)){pdf.writeTo(out);}
        }
        finally{pdf.close();}
        java.nio.file.Files.move(tmp.toPath(),output.toPath());return pages;
    }finally{tmp.delete();}
 }
}
