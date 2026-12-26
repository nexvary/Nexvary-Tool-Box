package com.nexvary.smartcleaner;

import android.net.Uri;

public class MediaItem {
    public final Uri uri;
    public final String name;
    public final long size;
    public final long modified;
    public final String mime;
    public final String relativePath;
    public long generation = -1L;
    public String volumeVersion = "";
    public String volume = "";
    int width, height;

    public MediaItem(Uri uri, String name, long size, long modified, String mime, String relativePath) {
        this.uri = uri;
        this.name = name == null ? "Unnamed" : name;
        this.size = size;
        this.modified = modified;
        this.mime = mime == null ? "" : mime;
        this.relativePath = relativePath == null ? "" : relativePath;
    }
}
