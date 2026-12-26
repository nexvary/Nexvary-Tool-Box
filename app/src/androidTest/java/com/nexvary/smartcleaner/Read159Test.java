package com.nexvary.smartcleaner;

import android.graphics.*;
import android.net.Uri;
import com.google.zxing.*;
import com.google.zxing.common.BitMatrix;
import java.io.*;
import java.util.zip.*;
import org.junit.*;
import static org.junit.Assert.*;

public class Read159Test {
    final Flow159Test h=new Flow159Test();
    @Before public void start(){h.setup();}
    @After public void finish(){h.finish();}
    @Test public void book()throws Exception{
        Uri u=h.lab.sample("two.epub","application/epub+zip","sample.docx");
        try(ZipOutputStream z=new ZipOutputStream(h.c.getContentResolver().openOutputStream(u,"wt"))){
            for(String filename:new String[]{"a.xhtml","b.html","ignore.xml"}){
                z.putNextEntry(new ZipEntry(filename));
                z.write(("<p>"+filename+" نص Code159</p>").getBytes("UTF-8"));
                z.closeEntry();
            }
        }
        String before=FileTypeUtils.sha256(h.c,u);
        EpubSearchActivity a=h.flow.card(EpubSearchActivity.class,"epub_search");
        try{
            h.select(a,R.id.pickEpubSearch,null);
            assertNull(a.uri);
            h.click(a,R.id.runEpubSearch);
            assertEquals(a.getString(R.string.open_failed),a.out.getText().toString());
            h.select(a,R.id.pickEpubSearch,u);
            for(String word:new String[]{"code159","absent","نص"}){
                h.i.runOnMainSync(()->a.q.setText(word));
                h.click(a,R.id.runEpubSearch);
                String expected=word.equals("absent")?a.getString(R.string.no_matches):a.getString(R.string.matches_found,2);
                h.lab.waitFor("EPUB "+word,()->a.out.getText().toString().startsWith(expected));
                if(!word.equals("absent")){
                    String text=a.out.getText().toString();
                    assertTrue(text.contains("a.xhtml"));assertTrue(text.contains("b.html"));assertFalse(text.contains("ignore.xml"));
                }
            }
            assertEquals(before,FileTypeUtils.sha256(h.c,u));
        }finally{h.lab.close(a);}
    }
    @Test public void barcode()throws Exception{
        BarcodeImageReaderActivity a=h.flow.card(BarcodeImageReaderActivity.class,"barcode_image_reader");
        try{
            String initial=a.out.getText().toString();
            h.select(a,R.id.pickBarcodeImage,null);assertEquals(initial,a.out.getText().toString());
            int index=0;
            for(BarcodeFormat format:new BarcodeFormat[]{null,BarcodeFormat.QR_CODE,BarcodeFormat.CODE_128}){
                String payload="LAB-159-"+index;
                Uri u=h.lab.sample("code"+index+++".png","image/png","test.png");
                Bitmap b=Bitmap.createBitmap(512,256,Bitmap.Config.ARGB_8888);b.eraseColor(Color.WHITE);
                if(format!=null){
                    BitMatrix matrix=new MultiFormatWriter().encode(payload,format,512,256);
                    for(int y=0;y<256;y++)for(int x=0;x<512;x++)if(matrix.get(x,y))b.setPixel(x,y,Color.BLACK);
                }
                try(OutputStream s=h.c.getContentResolver().openOutputStream(u,"wt")){
                    assertTrue(b.compress(Bitmap.CompressFormat.PNG,100,s));
                }
                b.recycle();
                String sha=FileTypeUtils.sha256(h.c,u);
                h.select(a,R.id.pickBarcodeImage,u);
                String expected=format==null?a.getString(R.string.no_barcode_found):format+"\n\n"+payload;
                h.lab.waitFor("barcode "+format,()->expected.contentEquals(a.out.getText()));
                assertEquals(sha,FileTypeUtils.sha256(h.c,u));
            }
        }finally{h.lab.close(a);}
    }
}
