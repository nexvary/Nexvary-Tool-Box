package com.nexvary.smartcleaner;
import android.content.Context;
import android.net.Uri;
import android.graphics.*;
import java.io.*;
import java.nio.file.Files;
import com.tom_roush.pdfbox.io.MemoryUsageSetting;
import com.tom_roush.pdfbox.pdmodel.*;
import com.tom_roush.pdfbox.multipdf.PDFMergerUtility;
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory;
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle;

public final class PdfTools {
 static MemoryUsageSetting memory(Context c){
    return MemoryUsageSetting.setupMixed(16L<<20,512L<<20).setTempDir(c.getCacheDir());
 }
 static PDDocument read(Context c,Uri u)throws IOException{
    try(InputStream input=c.getContentResolver().openInputStream(u)){
        PDDocument doc=PDDocument.load(input,memory(c));
        if(doc.isEncrypted()||!doc.getSignatureDictionaries().isEmpty()){doc.close();throw new IOException("Protected PDF");}
        return doc;
    }
 }
 public static int pageCount(Context c,Uri u)throws Exception{
    try(PDDocument d=read(c,u)){return d.getNumberOfPages();}
 }
 static File publish(Context c,PDDocument doc,File target)throws IOException{
    File tmp=File.createTempFile("pdf-", ".part",target.getParentFile());
    try{
        doc.save(tmp);
        try(PDDocument check=PDDocument.load(tmp,memory(c))){
            if(check.getNumberOfPages()==0||check.getNumberOfPages()!=doc.getNumberOfPages())throw new IOException();
        }
        if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
        Files.move(tmp.toPath(),target.toPath());return target;
    }finally{tmp.delete();}
 }
 public static File exportPage(Context c,Uri u,int idx,File target)throws Exception{
    try(PDDocument source=read(c,u);PDDocument doc=new PDDocument(memory(c))){
        PDPage page=source.getPage(idx);
        doc.importPage(page).setResources(page.getResources());
        return publish(c,doc,target);
    }
 }
 static File arrange(Context c,Uri uri,String selection,int turns,File output)throws IOException{
    if(turns<0||turns>3)throw new IllegalArgumentException();
    try(PDDocument source=read(c,uri);PDDocument result=new PDDocument(memory(c))){
        int[] order=PageOrder.parse(selection,source.getNumberOfPages());
        if(source.getDocumentCatalog().getAcroForm()!=null)throw new IOException("Interactive PDF");
        for(int index:order){
            if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
            PDPage original=source.getPage(index);
            PDPage imported=result.importPage(original);
            imported.setResources(original.getResources());
            imported.setRotation(Math.floorMod(original.getRotation()+90*turns,360));
        }
        return publish(c,result,output);
    }
 }
 public static File merge(Context c,Uri[] inputs,File target)throws Exception{
    PDFMergerUtility merger=new PDFMergerUtility();
    try(PDDocument doc=new PDDocument(memory(c))){
        for(Uri uri:inputs){
            if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
            try(PDDocument source=read(c,uri)){merger.appendDocument(doc,source);}
        }
        return publish(c,doc,target);
    }
 }
 static File stamp(Context c,Uri u,String text,File target)throws IOException{
    try(PDDocument doc=read(c,u)){
        Bitmap mark=Bitmap.createBitmap(1200,220,Bitmap.Config.ARGB_8888);
        Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
        ink.setTextSize(135);ink.setColor(0x99AD213C);
        ink.setTextAlign(Paint.Align.CENTER);
        ink.setTextSize(135*Math.min(1,1160/Math.max(1,ink.measureText(text))));
        new Canvas(mark).drawText(text,600,145,ink);
        var image=LosslessFactory.createFromImage(doc,mark);mark.recycle();
        for(PDPage page:doc.getPages()){
            PDRectangle box=page.getCropBox();float w=Math.min(box.getWidth()*.65f,box.getHeight()*3),h=w*220/1200;
            try(PDPageContentStream stream=new PDPageContentStream(doc,page,PDPageContentStream.AppendMode.APPEND,true,true)){
                stream.drawImage(image,box.getLowerLeftX()+(box.getWidth()-w)/2,box.getLowerLeftY()+(box.getHeight()-h)/2,w,h);
            }
        }
        return publish(c,doc,target);
    }
 }
}
