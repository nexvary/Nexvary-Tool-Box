package com.nexvary.smartcleaner;

import org.junit.Test;
import java.util.Arrays;
import static org.junit.Assert.*;

public class Scan160Test {
    private MediaItem file(long size) {
        return new MediaItem(null, "same.jpg", size, 0, "image/jpeg", "Download/");
    }

    @Test public void scopeIdentityAndLegacyProtection() {
        assertNotEquals(FileIdentity.mediaKey("sd", 9), FileIdentity.mediaKey("external_primary", 9));
        assertNotEquals(FileIdentity.mediaKey("sd", 9), FileIdentity.mediaKey("sd", 10));
        assertNotEquals(FileIdentity.documentKey("one", "x"), FileIdentity.documentKey("two", "x"));
        assertEquals(FileIdentity.mediaKey("external", 9),
                FileIdentity.legacyKey(FileIdentity.mediaKey("sd", 9)));
        assertEquals("media:internal:9", FileIdentity.legacyKey("media:internal:9"));
    }

    @Test public void uniqueCandidatesAndDefaultKeeper() {
        ScanResult result = new ScanResult();
        MediaItem kept = file(5), removable = file(5), protectedCopy = file(5), other = file(5);
        result.all.addAll(Arrays.asList(kept, removable, protectedCopy, other, file(-1), file(0)));
        result.duplicates.addAll(Arrays.asList(kept, removable, protectedCopy));
        result.duplicateGroups.put("same", result.duplicates);
        result.protectedItems.add(protectedCopy);
        result.downloads.addAll(result.all);
        result.screenshots.addAll(result.duplicates);
        result.similarImages.add(other);
        assertEquals(20, result.totalBytes());
        assertEquals(20, result.reviewBytes());
        assertEquals(5, result.reclaimableBytes());
        result.protectedItems.add(removable);
        assertEquals(0, result.reclaimableBytes());
    }

    @Test public void saturateWithoutWrapping() {
        assertEquals(Long.MAX_VALUE, ScanResult.bytes(Arrays.asList(file(10), file(Long.MAX_VALUE), file(-1))));
        assertEquals(0, ScanResult.bytes(Arrays.asList(file(0), file(-1))));
    }

    @Test public void incompleteFileCountedOnceAcrossStages() {
        ScanCoverage c = new ScanCoverage();
        c.discovered = c.scanned = 3;
        MediaItem item = file(10);
        c.incomplete(item);
        c.incomplete(item);
        c.finish();
        assertEquals(2, c.scanned);
        assertEquals(66, c.percent());
        assertTrue(c.partial());
    }

    @Test public void providerErrorOrCancellationPreventsCompleteStatus() {
        ScanCoverage c = new ScanCoverage();
        assertFalse(c.partial());
        c.error(new SecurityException());
        assertTrue(c.partial());
        assertEquals(1, c.permissionDenied);
        assertEquals(0, c.discovered);
        assertEquals(0, c.percent());
        ScanCoverage interrupted = new ScanCoverage();
        Thread.currentThread().interrupt();
        try {
            interrupted.finish();
            assertTrue(interrupted.partial());
            assertTrue(interrupted.cancelled);
            assertTrue(Thread.currentThread().isInterrupted());
        } finally {
            Thread.interrupted();
        }
    }
}
