package com.nexvary.smartcleaner;

import java.util.ArrayList;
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
    public String warning = "";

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
