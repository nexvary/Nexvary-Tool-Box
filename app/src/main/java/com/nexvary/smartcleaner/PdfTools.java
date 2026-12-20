package com.nexvary.smartcleaner;
import android.content.*;import android.graphics.*;import android.graphics.pdf.*;import android.net.*;import android.os.ParcelFileDescriptor;import java.io.*;
public final class PdfTools{
 public static int pageCount(Context c,Uri u)throws Exception{try(ParcelFileDescriptor fd=c.getContentResolver().openFileDescriptor(u,"r");PdfRenderer r=new PdfRenderer(fd)){return r.getPageCount();}}
 public static File exportPage(Context c,Uri u,int pageIndex,File out)throws Exception{
  try(ParcelFileDescriptor fd=c.getContentResolver().openFileDescriptor(u,"r");PdfRenderer r=new PdfRenderer(fd);PdfRenderer.Page p=r.openPage(pageIndex)){
   Bitmap b=Bitmap.createBitmap(p.getWidth()*2,p.getHeight()*2,Bitmap.Config.ARGB_8888);b.eraseColor(Color.WHITE);p.render(b,null,null,PdfRenderer.Page.RENDER_MODE_FOR_PRINT);
   PdfDocument d=new PdfDocument();PdfDocument.PageInfo pi=new PdfDocument.PageInfo.Builder(b.getWidth(),b.getHeight(),1).create();PdfDocument.Page np=d.startPage(pi);np.getCanvas().drawBitmap(b,0,0,null);d.finishPage(np);try(OutputStream os=new FileOutputStream(out)){d.writeTo(os);}d.close();b.recycle();
  }return out;
 }
 public static File merge(Context c,Uri[] inputs,File out)throws Exception{
  PdfDocument d=new PdfDocument();int no=1;
  for(Uri u:inputs){try(ParcelFileDescriptor fd=c.getContentResolver().openFileDescriptor(u,"r");PdfRenderer r=new PdfRenderer(fd)){for(int i=0;i<r.getPageCount();i++){try(PdfRenderer.Page p=r.openPage(i)){Bitmap b=Bitmap.createBitmap(p.getWidth(),p.getHeight(),Bitmap.Config.ARGB_8888);b.eraseColor(Color.WHITE);p.render(b,null,null,PdfRenderer.Page.RENDER_MODE_FOR_PRINT);PdfDocument.PageInfo pi=new PdfDocument.PageInfo.Builder(b.getWidth(),b.getHeight(),no++).create();PdfDocument.Page np=d.startPage(pi);np.getCanvas().drawBitmap(b,0,0,null);d.finishPage(np);b.recycle();}}}}
  try(OutputStream os=new FileOutputStream(out)){d.writeTo(os);}d.close();return out;
 }
}