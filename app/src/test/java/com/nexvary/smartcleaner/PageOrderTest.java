package com.nexvary.smartcleaner;

import static org.junit.Assert.*;
import org.junit.Test;

public class PageOrderTest {
    @Test public void rangesAllowArabicAndDescendingOrder(){
        assertArrayEquals(new int[]{5,4,3,0,2},PageOrder.parse("٦–٤، 1,۳",6));
        assertArrayEquals(new int[]{0,1,2},PageOrder.parse(" ",3));
    }
    @Test public void malformedOrDuplicatePagesAreRejected(){
        for(String bad:new String[]{"0","4","1,","1,,2","1-3,٢","1-2-3","-1","3-0","99999999999999","x"}){
            assertThrows(IllegalArgumentException.class,()->PageOrder.parse(bad,3));
        }
    }
    @Test public void largeSelectionKeepsOriginalIndexing(){
        int[] order=PageOrder.parse("500-1",500);
        assertEquals(500,order.length);
        for(int i=0;i<500;i++) assertEquals(499-i,order[i]);
    }
}
