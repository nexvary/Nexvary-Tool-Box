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
            if (item != null && item.uri != null) uris.add(FileIdentity.key(item));
        }
        if (uris.isEmpty()) return;

        latest.all.removeIf(item -> {
            if (!uris.contains(FileIdentity.key(item))) return false;
            latest.parentIds.remove(item);
            latest.verifiedDeletedBytes = ScanResult.addSize(latest.verifiedDeletedBytes,item.size);
            return true;
        });
        latest.duplicates.removeIf(item -> uris.contains(FileIdentity.key(item)));
        latest.duplicateGroups.values().removeIf(group -> {
            group.removeIf(item -> uris.contains(FileIdentity.key(item)));
            if (group.size() > 1) return false;
            latest.survivors.addAll(group);
            return true;
        });
        latest.duplicates.removeAll(latest.survivors);
        latest.coverage.protectedCopies = latest.duplicateGroups.size() + latest.survivors.size();
        latest.similarImages.removeIf(item -> uris.contains(FileIdentity.key(item)));
        latest.screenshots.removeIf(item -> uris.contains(FileIdentity.key(item)));
        latest.largeFiles.removeIf(item -> uris.contains(FileIdentity.key(item)));
        latest.downloads.removeIf(item -> uris.contains(FileIdentity.key(item)));
        latest.apkFiles.removeIf(item -> uris.contains(FileIdentity.key(item)));
        latest.oldMedia.removeIf(item -> uris.contains(FileIdentity.key(item)));
        latest.protectedItems.removeIf(item -> uris.contains(FileIdentity.key(item)));
    }
}
