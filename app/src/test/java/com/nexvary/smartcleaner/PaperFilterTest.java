package com.nexvary.smartcleaner;

import org.junit.Test;
import static org.junit.Assert.*;

public class PaperFilterTest {
    @Test public void transparentPixelsBecomePaper() throws Exception{
        int[] one={0x00000000};
        PaperFilter.apply(one,1,1,true);
        assertEquals(0xffffffff,one[0]);
    }
    @Test public void gradientBackgroundKeepsInkAtBothEnds() throws Exception{
        int[] image=new int[200*80];
        for(int y=0;y<80;y++)for(int x=0;x<200;x++){
            int shade=90+x*3/4;
            image[200*y+x]=0xff000000|(x==4||x==195?20:shade)*0x010101;
        }
        int[] binary=image.clone();
        PaperFilter.apply(binary,200,80,true);
        PaperFilter.apply(image,200,80,false);
        for(int y=0;y<80;y++){
            for(int x=0;x<200;x++)assertEquals(x==4||x==195?0xff000000:0xffffffff,binary[y*200+x]);
            assertTrue((image[y*200+4]&255)<80);
            assertTrue((image[y*200+90]&255)>230);
        }
    }
    @Test public void wrongDimensionsRejected(){
        assertThrows(IllegalArgumentException.class,()->PaperFilter.apply(new int[3],2,2,false));
    }
}
