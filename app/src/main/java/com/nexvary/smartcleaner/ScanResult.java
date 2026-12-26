package com.nexvary.smartcleaner;

import android.content.Context;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.List;

public class ScanResult {
    public final List<MediaItem> all = new ArrayList<>();
    public final List<MediaItem> duplicates = new ArrayList<>();
    public final List<MediaItem> screenshots = new ArrayList<>();
    public final List<MediaItem> largeFiles = new ArrayList<>();
    public final List<MediaItem> downloads = new ArrayList<>();
    public final List<MediaItem> apkFiles = new ArrayList<>();
    public final List<MediaItem> oldMedia = new ArrayList<>();
    public final List<MediaItem> similarImages = new ArrayList<>();
    public final List<MediaItem> protectedItems = new ArrayList<>();
    public final Map<String, List<MediaItem>> duplicateGroups = new LinkedHashMap<>();
    public final ScanCoverage coverage = new ScanCoverage();
    public final Map<MediaItem,String> parentIds = new java.util.HashMap<>();
    public boolean readOnly, mediaChanged;
    final Set<MediaItem> unreadable = new HashSet<>();
    public int similarityCacheHits, digestCacheHits;
    public boolean indexFailed;
    int[] suggestions;
    public String warning = "";
    // A sole survivor stays protected in other categories until a new scan.
    final Set<MediaItem> survivors = new HashSet<>();
    long verifiedDeletedBytes;
    volatile boolean cleanupActive;
    private final Set<String> seen = new HashSet<>();

    boolean index(MediaItem item) {
        if (!seen.add(FileIdentity.key(item))) return false;
        all.add(item);
        coverage.discovered++;
        coverage.found = coverage.discovered;
        if (item.size < 0) coverage.unknownSize++;
        return true;
    }

    void finish(Context context) {
        seen.clear();
        refreshProtection(context);
        coverage.finish();
        if (coverage.partial()) warning = context.getString(coverage.cancelled
                ? R.string.scan_cancelled160 : R.string.scan_partial160);
    }

    void refreshProtection(Context context) {
        protectedItems.clear();
        for (MediaItem item : all) {
            if (ExclusionStore.isExcluded(context, item)) protectedItems.add(item);
        }
        coverage.excluded = protectedItems.size();
        coverage.protectedCopies = duplicateGroups.size() + survivors.size();
    }

    static long addSize(long total, long size) {
        if (size <= 0) return total;
        return size > Long.MAX_VALUE - total ? Long.MAX_VALUE : total + size;
    }

    public static long bytes(List<MediaItem> items) {
        long total = 0;
        for (MediaItem item : items) total = addSize(total, item.size);
        return total;
    }

    public long totalBytes() { return bytes(all); }

    public long reviewBytes() {
        // All category lists contain the same instances from the unique file index.
        Set<MediaItem> candidates = new HashSet<>(duplicates);
        candidates.addAll(similarImages);
        candidates.addAll(screenshots);
        candidates.addAll(largeFiles);
        candidates.addAll(downloads);
        candidates.addAll(apkFiles);
        candidates.addAll(oldMedia);
        long total = 0;
        for (MediaItem item : candidates) total = addSize(total, item.size);
        return total;
    }

    public long reclaimableBytes() {
        Set<MediaItem> excluded = new HashSet<>(protectedItems);
        long total = 0;
        for (List<MediaItem> group : duplicateGroups.values()) {
            for (int i = 1; i < group.size(); i++) {
                MediaItem item = group.get(i);
                if (!excluded.contains(item)) total = addSize(total, item.size);
            }
        }
        return total;
    }

    public List<MediaItem> byType(String type) {
        if ("duplicates".equals(type)) return duplicates;
        if ("screenshots".equals(type)) return screenshots;
        if ("large".equals(type)) return largeFiles;
        if ("downloads".equals(type)) return downloads;
        if ("apk".equals(type)) return apkFiles;
        if ("old".equals(type)) return oldMedia;
        if ("similar".equals(type)) return similarImages;
        if ("protected".equals(type)) return protectedItems;
        return all;
    }
}
