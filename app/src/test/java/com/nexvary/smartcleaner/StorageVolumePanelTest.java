package com.nexvary.smartcleaner;

import static org.junit.Assert.*;
import org.junit.Test;

public class StorageVolumePanelTest {
    @Test public void matchProviderVolumesOnly() {
        String local = "com.android.externalstorage.documents";
        assertEquals("external_primary", StorageVolumePanel.documentKey(local,"primary:Download/a"));
        assertEquals(StorageVolumePanel.mediaKey("aaaa-bbbb"),
                StorageVolumePanel.documentKey(local,"AAAA-BBBB:Photos/a"));
        assertNull(StorageVolumePanel.documentKey("cloud","primary:Download/a"));
        assertNull(StorageVolumePanel.documentKey(local,"primary"));
        assertNull(StorageVolumePanel.mediaKey("external"));
        assertNull(StorageVolumePanel.mediaKey(null));
        assertNotEquals(StorageVolumePanel.mediaKey("external_primary"),
                StorageVolumePanel.mediaKey("aaaa-bbbb"));
    }

    @Test public void capacityBoundsAndOverflow() {
        assertEquals(-1, StorageVolumePanel.percent(0,0));
        assertEquals(-1, StorageVolumePanel.percent(55,56));
        assertEquals(-1, StorageVolumePanel.percent(10,-1));
        assertEquals(75, StorageVolumePanel.percent(100,25));
        assertEquals(100, StorageVolumePanel.percent(Long.MAX_VALUE,0));
        assertEquals(0, StorageVolumePanel.percent(Long.MAX_VALUE,Long.MAX_VALUE));
    }

    @Test public void keepUnknownsInOther() {
        assertEquals(0, StorageVolumePanel.bucket("image/png"));
        assertEquals(1, StorageVolumePanel.bucket("video/mp4"));
        assertEquals(2, StorageVolumePanel.bucket("audio/aac"));
        assertEquals(3, StorageVolumePanel.bucket("application/pdf"));
        assertEquals(3, StorageVolumePanel.bucket(null));
    }
}
