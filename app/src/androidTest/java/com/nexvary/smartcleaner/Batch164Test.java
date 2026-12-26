package com.nexvary.smartcleaner;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.provider.DocumentsContract;
import java.io.InputStream;
import org.junit.Test;
import static org.junit.Assert.*;

public class Batch164Test {
    @Test public void publishThreeFormatsAndReopenWithoutChangingSource() throws Exception {
        JourneyTest lab=new JourneyTest();
        StorageGrantTest grant=new StorageGrantTest();
        lab.setup();
        grant.change("grant");
        try{
            Uri source=lab.sample("batch164.png","image/png","test.png");
            String original=FileTypeUtils.sha256(lab.c,source);
            String[] types={"image/jpeg","image/png","image/webp"};
            for(int i=0;i<types.length;i++){
                String name=BatchPanel.convert(lab.c,source,grant.tree,96,i);
                Uri output=DocumentsContract.buildDocumentUriUsingTree(grant.tree,name);
                try(InputStream in=lab.c.getContentResolver().openInputStream(output)){
                    BitmapFactory.Options bounds=new BitmapFactory.Options();
                    Bitmap image=BitmapFactory.decodeStream(in,null,bounds);
                    assertNotNull(image);
                    assertEquals(96,image.getWidth());
                    assertEquals(types[i],bounds.outMimeType);
                    image.recycle();
                }finally{assertTrue(DocumentsContract.deleteDocument(lab.c.getContentResolver(),output));}
                assertEquals(original,FileTypeUtils.sha256(lab.c,source));
            }
        }finally{grant.change("revoke");lab.cleanup();}
    }
}
