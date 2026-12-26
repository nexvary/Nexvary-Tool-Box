package com.nexvary.smartcleaner;

import java.util.Collections;
import org.junit.Test;
import static org.junit.Assert.*;

public class ScanRulesTest {
    @Test public void optInAndBoundaries(){
        ScanResult result=new ScanResult();
        result.all.add(new MediaItem(null,"small",10L<<20,1,"image/png",""));
        result.all.add(new MediaItem(null,"big",(10L<<20)+1,1,"image/png","DCIM/"));
        result.all.add(new MediaItem(null,"page.PDF",1,1,"","Download/Invoices/"));
        result.all.add(new MediaItem(null,"else.pdf",1,1,"application/pdf","DownloadsOld/"));
        result.duplicateGroups.put("fixture",Collections.emptyList());
        assertArrayEquals(new int[]{0,0,0},ScanRules.count(result,0));
        assertArrayEquals(new int[]{1,1,1},ScanRules.count(result,7));
        assertArrayEquals(new int[]{0,1,0},ScanRules.count(result,2));
        assertEquals(4,result.all.size());
    }
}
