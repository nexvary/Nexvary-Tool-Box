package com.nexvary.smartcleaner;
import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.*;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.view.*;
import android.widget.*;

public class PdfReaderActivity extends BaseActivity{
 ImageView page; TextView status; PdfRenderer renderer; ParcelFileDescriptor fd; int index=0;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_pdf_reader);page=findViewById(R.id.pdfPage);status=findViewById(R.id.pdfStatus);
 findViewById(R.id.pdfPrev).setOnClickListener(v->{if(index>0){index--;render();}});
 findViewById(R.id.pdfNext).setOnClickListener(v->{if(renderer!=null&&index<renderer.getPageCount()-1){index++;render();}});
 open(getIntent().getData());}
 void open(Uri u){try{fd=getContentResolver().openFileDescriptor(u,"r");renderer=new PdfRenderer(fd);render();}catch(Exception e){status.setText(getString(R.string.open_failed)+": "+e.getMessage());}}
 void render(){try(PdfRenderer.Page p=renderer.openPage(index)){int w=Math.max(1,p.getWidth()*2),h=Math.max(1,p.getHeight()*2);Bitmap bm=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);bm.eraseColor(Color.WHITE);p.render(bm,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);page.setImageBitmap(bm);status.setText(getString(R.string.page_of,index+1,renderer.getPageCount()));}}
 @Override protected void onDestroy(){super.onDestroy();try{if(renderer!=null)renderer.close();if(fd!=null)fd.close();}catch(Exception ignored){}}
}