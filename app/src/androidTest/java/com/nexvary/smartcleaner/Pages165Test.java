package com.nexvary.smartcleaner;

import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.graphics.pdf.PdfRenderer;
import java.io.File;
import org.junit.*;
import static org.junit.Assert.*;

public class Pages165Test {
    final Integrity157Test lab=new Integrity157Test();
    @Before public void setup()throws Exception{lab.isolate();}
    @After public void cleanup(){lab.cleanup();}

    @Test public void reorderedCopyOpensWithPlatformRenderer()throws Exception{
        Uri source=lab.fixture("pages10.pdf");
        String digest=FileTypeUtils.sha256(lab.c,source);
        File target=new File(lab.dir,"reordered.pdf");
        PdfTools.arrange(lab.c,source,"٨، ٣-١",1,target);
        try(PdfRenderer renderer=new PdfRenderer(ParcelFileDescriptor.open(target,ParcelFileDescriptor.MODE_READ_ONLY))){
            assertEquals(4,renderer.getPageCount());
            for(int i=0;i<4;i++)try(PdfRenderer.Page page=renderer.openPage(i)){
                assertTrue(page.getWidth()>0&&page.getHeight()>0);
            }
        }
        try(var result=PdfTools.read(lab.c,Uri.fromFile(target));var input=PdfTools.read(lab.c,source)){
            int[] pages={7,2,1,0};
            for(int i=0;i<4;i++){
                assertEquals((input.getPage(pages[i]).getRotation()+90)%360,result.getPage(i).getRotation());
                var extractor=new com.tom_roush.pdfbox.text.PDFTextStripper();
                extractor.setStartPage(pages[i]+1);extractor.setEndPage(pages[i]+1);
                String original=extractor.getText(input).replaceAll("\\s+","");
                extractor.setStartPage(i+1);extractor.setEndPage(i+1);
                assertEquals(original,extractor.getText(result).replaceAll("\\s+",""));
            }
        }
        assertEquals(digest,FileTypeUtils.sha256(lab.c,source));
    }
    @Test public void protectedAndInvalidInputsLeaveNoTarget()throws Exception{
        for(String input:new String[]{"protected157.pdf","pages10.pdf"}){
            Uri source=lab.fixture(input);
            File target=new File(lab.dir,"refused.pdf");
            String digest=FileTypeUtils.sha256(lab.c,source);
            try{PdfTools.arrange(lab.c,source,input.startsWith("protected")?"1":"20",0,target);fail();}
            catch(java.io.IOException|IllegalArgumentException expected){assertFalse(target.exists());}
            assertEquals(digest,FileTypeUtils.sha256(lab.c,source));
        }
    }
}
