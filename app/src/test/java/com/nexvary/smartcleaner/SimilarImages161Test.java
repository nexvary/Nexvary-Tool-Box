package com.nexvary.smartcleaner;

import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.Test;
import static org.junit.Assert.*;
import com.nexvary.smartcleaner.PerceptualIndex.Fingerprint;

public class SimilarImages161Test {
    private static Fingerprint flat(int color) {
        int[] pixels=new int[1024];
        Arrays.fill(pixels,color);
        return new Fingerprint(64,64,pixels);
    }

    private static boolean match(Fingerprint first,Fingerprint second,int threshold) {
        PerceptualIndex<Integer> index=new PerceptualIndex<>(threshold);
        Set<Integer> matched=new HashSet<>();
        index.add(1,first,matched::add);
        index.add(2,second,matched::add);
        assertEquals(matched.contains(1),matched.contains(2));
        return matched.contains(1);
    }

    @Test public void probesAllBandsAtTheExactThreshold() {
        Fingerprint first=flat(0xffaaaaaa), second=flat(0xffaaaaaa);
        // Perturb the first bit of the old prefix, then distribute errors over all four bands.
        long mask=0;
        for (int count=1;count<=10;count++) {
            int bit=63-(count-1)%4*16-(count-1)/4;
            mask|=1L<<bit;
            Arrays.fill(second.average, first.average[0]^mask);
            assertFalse("radius "+(count-1),match(first,second,count-1));
            assertTrue("radius "+count,match(first,second,count));
        }
    }

    @Test public void textureSurvivesQuarterTurnsResizingAndSmallColorChange() {
        int[] original=new int[1024], rotated=new int[1024], tinted=new int[1024];
        for(int y=0;y<32;y++) for(int x=0;x<32;x++) {
            int tone=20+(x*17+y*29+x*y*7)%190;
            int color=0xff000000|(tone*0x010101);
            original[y*32+x]=color;
            rotated[x*32+31-y]=color;
            tinted[y*32+x]=color+0x030508;
        }
        Fingerprint first=new Fingerprint(128,96,original);
        assertTrue(match(first,new Fingerprint(48,64,rotated),0));
        assertTrue(match(first,new Fingerprint(256,192,tinted),2));
        assertFalse(match(first,new Fingerprint(256,16,tinted),10));
        assertFalse(match(flat(0xffff0000),flat(0xff0000ff),10));
    }

    private static ScanResult fixture(int count) {
        ScanResult result=new ScanResult();
        for(int i=0;i<count;i++) result.all.add(new MediaItem(null,i+".png",1,1,"image/png",""));
        result.coverage.scanned=result.coverage.discovered=count;
        return result;
    }

    @Test public void onlyQuickScanTruncatesAt800AndFullScanFindsLatePair() {
        Fingerprint plain=flat(0xff000000), rare=flat(0xffffffff);
        for(boolean quick:new boolean[]{true,false}) {
            ScanResult result=fixture(802);
            AtomicInteger visited=new AtomicInteger();
            SimilarImageFinder.scan(result,6,quick,false,item->visited.getAndIncrement()>=800?rare:plain);
            assertEquals(quick?800:802,visited.get());
            assertEquals(quick?2:0,result.coverage.skipped);
            assertEquals(quick,result.coverage.partial());
            assertEquals(!quick,result.similarImages.contains(result.all.get(800)));
            assertEquals(!quick,result.similarImages.contains(result.all.get(801)));
            assertEquals(quick?800:802,result.similarImages.size());
            assertTrue(result.duplicateGroups.isEmpty());
            assertTrue(result.duplicates.isEmpty());
        }
    }

    @Test public void interruptStopsBeforePublishingPartialMatches() {
        ScanResult result=fixture(70);
        AtomicInteger visited=new AtomicInteger();
        Fingerprint hash=flat(0xff123456);
        try {
            SimilarImageFinder.scan(result,6,false,false,item->{
                if (visited.incrementAndGet()==65) Thread.currentThread().interrupt();
                return hash;
            });
            assertEquals(65,visited.get());
            assertTrue(result.coverage.cancelled);
            assertTrue(result.similarImages.isEmpty());
            assertTrue(Thread.currentThread().isInterrupted());
        } finally { Thread.interrupted(); }
    }

    @Test public void decodeFailureCannotHideOtherMatchesOrBecomeComplete() {
        ScanResult result=fixture(4);
        Fingerprint hash=flat(0xff123456);
        SimilarImageFinder.scan(result,6,false,false,item->{
            if (item==result.all.get(1)) throw new IOException();
            if (item==result.all.get(2)) throw new SecurityException();
            return hash;
        });
        assertEquals(1,result.coverage.failed);
        assertEquals(1,result.coverage.permissionDenied);
        assertEquals(2,result.coverage.scanned);
        assertTrue(result.coverage.partial());
        assertEquals(2,result.similarImages.size());
        assertTrue(result.similarImages.containsAll(Arrays.asList(result.all.get(3),result.all.get(0))));
    }

    @Test public void invalidRadiusRejected() {
        for(int radius:new int[]{-1,11}) {
            assertThrows(IllegalArgumentException.class,()->new PerceptualIndex<Integer>(radius));
        }
    }

    @Test public void borderResamplingDoesNotFlipInteriorGradients() {
        int[] original=new int[1024], shifted=new int[1024];
        for(int y=0;y<32;y++) for(int x=0;x<32;x++) {
            int tile=x/4+8*(y/4);
            int tone=((tile*29+tile*tile*7)%47)<20?35:190;
            original[y*32+x]=0xff000000|tone*0x010101;
            if(x%4==0 || y%4==3) tone+=(x*13+y*7)%31-15;
            shifted[y*32+x]=0xff000000|tone*0x010101;
        }
        Fingerprint a=new Fingerprint(128,128,original), b=new Fingerprint(126,126,shifted);
        assertArrayEquals(a.difference,b.difference);
        assertTrue(match(a,b,6));
    }
}
