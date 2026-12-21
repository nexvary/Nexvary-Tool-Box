package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;import android.graphics.*;import android.graphics.pdf.PdfDocument;import android.provider.MediaStore;import android.net.*;import android.widget.*;import java.io.*;import java.util.*;
public class ImageToPdfActivity extends BaseActivity{
 static final int PICK=12008;TextView status;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_image_to_pdf);status=findViewById(R.id.imagePdfStatus);findViewById(R.id.imagePdfPick).setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("image/*");i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,PICK);});}
 @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(r!=PICK||c!=RESULT_OK||d==null)return;ArrayList<Uri>us=new ArrayList<>();if(d.getClipData()!=null)for(int i=0;i<d.getClipData().getItemCount();i++)us.add(d.getClipData().getItemAt(i).getUri());else if(d.getData()!=null)us.add(d.getData());work(status,()->{
    if(us.isEmpty())throw new IOException();
    File dir=new File(getExternalFilesDir(null),"PDF Tools");dir.mkdirs();
    File f=new File(dir,"images_"+UUID.randomUUID()+".pdf");
    File temp=File.createTempFile("pdf-",".part",dir);
    try{
        PdfDocument doc=new PdfDocument();try{
            int page=1;
            for(Uri u:us){
                if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
                Bitmap b=ImageBatch.editor(this,u);
                try{
                    int w=b.getWidth(),h=b.getHeight();
                    int pw=w>h?1754:1240,ph=w>h?1240:1754;
                    PdfDocument.Page p=doc.startPage(new PdfDocument.PageInfo.Builder(pw,ph,page++).create());
                    float scale=Math.min(pw/(float)w,ph/(float)h);
                    float x=(pw-w*scale)/2f,y=(ph-h*scale)/2f;
                    p.getCanvas().drawColor(Color.WHITE);
                    p.getCanvas().drawBitmap(b,null,new RectF(x,y,pw-x,ph-y),new Paint(Paint.FILTER_BITMAP_FLAG));
                    doc.finishPage(p);
                }finally{b.recycle();}
            }
            try(OutputStream os=new FileOutputStream(temp)){doc.writeTo(os);}
        }
        finally{doc.close();}
        if(PdfTools.pageCount(this,Uri.fromFile(temp))!=us.size())throw new IOException();
        java.nio.file.Files.move(temp.toPath(),f.toPath());
        return getString(R.string.saved_to,f.getAbsolutePath());
    }finally{temp.delete();}
 });}
}
