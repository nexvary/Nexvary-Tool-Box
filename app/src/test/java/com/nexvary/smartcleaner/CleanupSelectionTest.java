package com.nexvary.smartcleaner;

import java.util.Arrays;
import org.junit.Test;
import static org.junit.Assert.*;

public class CleanupSelectionTest {
    private final ScanResult scan = new ScanResult();
    private MediaItem add() {
        MediaItem item = new MediaItem(null,"a",123,10,"text/plain","");
        scan.all.add(item);
        return item;
    }

    @Test public void choosingNewKeeperDeselectsItAcrossCategories() {
        MediaItem a=add(), b=add(), c=add(), d=add();
        scan.duplicateGroups.put("first",Arrays.asList(a,b));
        scan.duplicateGroups.put("second",Arrays.asList(c,d));
        CleanupSelection first = new CleanupSelection(scan);
        CleanupSelection second = new CleanupSelection(scan);
        for (MediaItem item : scan.all) first.select(item,true);
        assertEquals(2,first.checked.size());
        assertTrue(first.checked.contains(b));
        assertTrue(first.checked.contains(d));
        first.keep(b);
        first.select(b,true);
        assertFalse(first.checked.contains(b));
        assertTrue(first.available(a));
        assertEquals(c,first.keeper(d));
        assertTrue(second.checked.isEmpty());
        assertEquals(b,second.keeper(b));
    }

    @Test public void exclusionsAndLastCopiesAreNeverBulkCandidates() {
        MediaItem survivor=add(), excluded=add(), normal=add();
        scan.protectedItems.add(excluded);
        scan.survivors.add(survivor);
        CleanupSelection selection=new CleanupSelection(scan);
        for(MediaItem item:scan.all) selection.select(item,true);
        assertEquals(1,selection.checked.size());
        assertTrue(selection.checked.contains(normal));
        selection.select(normal,false);
        assertTrue(selection.checked.isEmpty());
    }
}
