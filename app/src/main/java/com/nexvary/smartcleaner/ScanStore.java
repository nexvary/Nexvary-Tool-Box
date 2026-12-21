package com.nexvary.smartcleaner;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

public final class ScanStore {
    private ScanStore() {}

    public static volatile ScanResult latest = new ScanResult();
    public static volatile boolean completed = false;
    public static volatile long completedAt = 0L;
    public static volatile String accessNote = "";

    public static synchronized void removeItems(Collection<MediaItem> removed) {
        if (removed == null || removed.isEmpty()) return;
        Set<String> uris = new HashSet<>();
        for (MediaItem item : removed) {
            if (item != null && item.uri != null) uris.add(item.uri.toString());
        }
        if (uris.isEmpty()) return;

        latest.all.removeIf(item -> uris.contains(item.uri.toString()));
        latest.duplicates.removeIf(item -> uris.contains(item.uri.toString()));
        latest.similarImages.removeIf(item -> uris.contains(item.uri.toString()));
        latest.screenshots.removeIf(item -> uris.contains(item.uri.toString()));
        latest.largeFiles.removeIf(item -> uris.contains(item.uri.toString()));
        latest.downloads.removeIf(item -> uris.contains(item.uri.toString()));
        latest.apkFiles.removeIf(item -> uris.contains(item.uri.toString()));
        latest.oldMedia.removeIf(item -> uris.contains(item.uri.toString()));
        latest.protectedItems.removeIf(item -> uris.contains(item.uri.toString()));
    }
}
