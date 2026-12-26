package com.nexvary.smartcleaner;

import org.junit.Test;
import static org.junit.Assert.*;

public class SearchFilterTest {
    private static final long NOW=1700000000L;
    private final String[] fields={"احمد",".pdf","application","card","١٠","20","90"};
    private static MediaItem file(long bytes,long modified){
        MediaItem item=new MediaItem(null,"أَحمد.PDF",bytes,modified,"application/pdf","Books/");
        item.volume="card";
        return item;
    }
    @Test public void combinesMetadataWithInclusiveBounds(){
        SearchFilter filter=new SearchFilter(fields,NOW);
        assertTrue(filter.matches(file(10,NOW-90*86400)));
        assertTrue(filter.matches(file(20,NOW)));
        assertFalse(filter.matches(file(20,NOW-90*86400-1)));
        assertFalse(filter.matches(file(9,NOW)));
        assertFalse(filter.matches(file(21,NOW)));
        assertFalse(filter.matches(file(-1,NOW)));
        assertFalse(filter.matches(file(15,0)));
        fields[3]="books";
        assertTrue(new SearchFilter(fields,NOW).matches(file(15,NOW)));
        fields[1]="txt";
        assertFalse(new SearchFilter(fields,NOW).matches(file(15,NOW)));
    }
    @Test public void emptyIsDifferentFromUnknown(){
        SearchFilter filter=new SearchFilter(new String[]{"","","","","","0",""},NOW);
        assertTrue(filter.matches(file(0,0)));
        assertFalse(filter.matches(file(-1,0)));
        assertFalse(filter.matches(file(1,0)));
    }
    @Test public void rejectsImpossibleLimits(){
        for(String s:new String[]{"-1","9","18446744073709551616","x"}){
            fields[5]=s;
            assertThrows(IllegalArgumentException.class,()->new SearchFilter(fields,NOW));
        }
    }
}
