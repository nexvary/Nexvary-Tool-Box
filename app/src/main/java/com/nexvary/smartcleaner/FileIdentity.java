package com.nexvary.smartcleaner;

import android.net.Uri;
import android.provider.DocumentsContract;
import android.provider.MediaStore;

import java.util.List;

/** Identities are scoped to their provider. Names and sizes are never identifiers. */
public final class FileIdentity {
    private FileIdentity() {}

    public static String key(MediaItem item) { return key(item.uri); }

    public static String key(Uri uri) {
        if ("content".equals(uri.getScheme())) {
            if (MediaStore.AUTHORITY.equals(uri.getAuthority())) {
                List<String> p = uri.getPathSegments();
                if ((p.size() == 3 && ("file".equals(p.get(1)) || "downloads".equals(p.get(1))))
                        || (p.size() == 4 && "media".equals(p.get(2))
                        && ("images".equals(p.get(1)) || "video".equals(p.get(1)) || "audio".equals(p.get(1))))) {
                    try {
                        return mediaKey(p.get(0), Long.parseLong(p.get(p.size() - 1)));
                    } catch (NumberFormatException ignored) { /* opaque URI */ }
                }
            } else {
                try {
                    return documentKey(uri.getAuthority(), DocumentsContract.getDocumentId(uri));
                } catch (IllegalArgumentException ignored) { /* not a document URI */ }
            }
        }
        return "uri:" + uri;
    }

    static String mediaKey(String volume, long id) {
        return "media:" + volume + ":" + id;
    }

    static String documentKey(String authority, String documentId) {
        return "document:" + authority + "/" + documentId;
    }

    // Build 159 used merged external collection URIs. Accept those exclusions on
    // every external volume, but never conflate volumes when indexing files.
    static String legacyKey(String key) {
        if (!key.startsWith("media:") || key.startsWith("media:internal:")) return key;
        return "media:external" + key.substring(key.lastIndexOf(':'));
    }
}
