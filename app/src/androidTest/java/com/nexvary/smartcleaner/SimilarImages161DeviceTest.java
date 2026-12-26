package com.nexvary.smartcleaner;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.net.Uri;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.file.Files;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

public class SimilarImages161DeviceTest {
    private Context context;
    private File directory;

    @Before public void setup() throws Exception {
        context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        assertTrue(context.getPackageName().endsWith(".internal"));
        directory=Files.createTempDirectory(context.getCacheDir().toPath(),"similar161-").toFile();
        SimilarImageFinder.clearCache();
    }

    @After public void cleanup() {
        SimilarImageFinder.clearCache();
        if (directory==null) return;
        for(File file:directory.listFiles()) assertTrue(file.delete());
        assertTrue(directory.delete());
    }

    private static Bitmap pattern(int tint) {
        int[] pixels=new int[128*128];
        for (int y=0;y<128;y++) for (int x=0;x<128;x++) {
            int tile=x/16+8*(y/16);
            int tone=((tile*29+tile*tile*7)%47)<20?35:190;
            pixels[y*128+x]=(0xff000000|(tone*0x010101))+tint;
        }
        return Bitmap.createBitmap(pixels,128,128,Bitmap.Config.ARGB_8888);
    }

    private MediaItem write(Bitmap bitmap,String name,Bitmap.CompressFormat format) throws Exception {
        File file=new File(directory,name);
        try (FileOutputStream stream=new FileOutputStream(file)) {
            assertTrue(bitmap.compress(format,78,stream));
        }
        return new MediaItem(Uri.fromFile(file),name,file.length(),file.lastModified()/1000,
                format==Bitmap.CompressFormat.JPEG?"image/jpeg":"image/png","");
    }

    @Test public void decodeRealVariantsWithoutMutatingOriginal() throws Exception {
        Bitmap source=pattern(0);
        Matrix rotation=new Matrix();
        rotation.postRotate(90);
        MediaItem first=write(source,"original.png",Bitmap.CompressFormat.PNG);
        String before=FileTypeUtils.sha256(context,first.uri);
        Bitmap[] variants={Bitmap.createScaledBitmap(source,64,64,true),
                Bitmap.createBitmap(source,0,0,128,128,rotation,true),
                Bitmap.createBitmap(source,1,1,126,126),pattern(0x00040608),source};
        String[] names={"small.png","turned.png","crop.png","color.png","compressed.jpg"};
        for(int i=0;i<variants.length;i++) {
            ScanResult result=new ScanResult();
            MediaItem variant=write(variants[i],names[i],i==4?Bitmap.CompressFormat.JPEG:Bitmap.CompressFormat.PNG);
            result.index(first);
            result.index(variant);
            new MediaScanner(context).analyze(result,6,false,false);
            assertFalse(names[i],result.coverage.partial());
            assertTrue(names[i],result.duplicates.isEmpty());
            assertEquals(names[i],2,result.similarImages.size());
            assertEquals(variants[i].getWidth(),variant.width);
            assertEquals(variants[i].getHeight(),variant.height);
            if (variants[i]!=source) variants[i].recycle();
        }
        assertEquals(before,FileTypeUtils.sha256(context,first.uri));
        source.recycle();
    }

    @Test public void cacheRequiresSameVolumeVersionAndGeneration() throws Exception {
        Bitmap source=pattern(0);
        MediaItem item=write(source,"indexed.png",Bitmap.CompressFormat.PNG);
        source.recycle();
        item.volume="synthetic";
        item.generation=4;
        item.volumeVersion="first";
        ScanResult result=new ScanResult();
        result.index(item);
        int[] decoded={0};
        SimilarImageFinder.Decoder decoder=current->{
            decoded[0]++;
            return new PerceptualIndex.Fingerprint(128,128,new int[1024]);
        };
        SimilarImageFinder.scan(result,6,false,true,decoder);
        SimilarImageFinder.scan(result,6,false,true,decoder);
        assertEquals(1,result.similarityCacheHits);
        assertEquals(1,decoded[0]);
        item.generation++;
        SimilarImageFinder.scan(result,6,false,true,decoder);
        assertEquals(0,result.similarityCacheHits);
        item.volumeVersion="replacement";
        SimilarImageFinder.scan(result,6,false,true,decoder);
        assertEquals(0,result.similarityCacheHits);
        item.generation=-1;
        SimilarImageFinder.scan(result,6,false,true,decoder);
        SimilarImageFinder.scan(result,6,false,true,decoder);
        assertEquals(5,decoded[0]);
    }
}
