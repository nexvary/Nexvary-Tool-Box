package com.nexvary.smartcleaner;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;

import java.io.InputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class StorageTreeScanner {
    private static final long LARGE_FILE = 100L * 1024L * 1024L;
    private static final long OLD_MILLIS = 180L * 24L * 60L * 60L * 1000L;

    private final Context context;
    private final ContentResolver resolver;

    public StorageTreeScanner(Context context) {
        this.context = context.getApplicationContext();
        this.resolver = context.getContentResolver();
    }

    public ScanResult scan(Uri treeUri) {
        ScanResult result = new ScanResult();
        try {
            Uri root = DocumentsContract.buildDocumentUriUsingTree(
                    treeUri, DocumentsContract.getTreeDocumentId(treeUri));
            walk(root, "", result, 0);
            findExactDuplicates(result);
            SimilarImageFinder.populate(resolver, result);
        } catch (Exception error) {
            result.warning = error.getClass().getSimpleName()
                    + (error.getMessage() == null ? "" : ": " + error.getMessage());
        }
        return result;
    }

    private void walk(Uri document, String path, ScanResult result, int depth) throws Exception {
        if (depth > 48 || Thread.currentThread().isInterrupted()) return;

        String documentId = DocumentsContract.getDocumentId(document);
        Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(document, documentId);

        String[] projection = {
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_SIZE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED
        };

        try (Cursor cursor = resolver.query(children, projection, null, null, null)) {
            if (cursor == null) return;
            while (cursor.moveToNext() && !Thread.currentThread().isInterrupted()) {
                String childId = cursor.getString(0);
                String name = cursor.getString(1);
                String mime = cursor.getString(2);
                long size = cursor.isNull(3) ? 0L : cursor.getLong(3);
                long lastModifiedMillis = cursor.isNull(4) ? 0L : cursor.getLong(4);

                Uri child = DocumentsContract.buildDocumentUriUsingTree(document, childId);
                String safeName = name == null ? "Unnamed" : name;
                String childPath = path.isEmpty() ? safeName : path + "/" + safeName;

                if (DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)) {
                    walk(child, childPath, result, depth + 1);
                    continue;
                }

                long modifiedSeconds = lastModifiedMillis > 0 ? lastModifiedMillis / 1000L : 0L;
                MediaItem item = new MediaItem(
                        child, safeName, size, modifiedSeconds,
                        mime == null ? "" : mime, childPath);

                result.all.add(item);
                classify(item, lastModifiedMillis, result);
            }
        }
    }

    private void classify(MediaItem item, long modifiedMillis, ScanResult result) {
        String path = item.relativePath.toLowerCase(Locale.ROOT);
        String name = item.name.toLowerCase(Locale.ROOT);
        String mime = item.mime == null ? "" : item.mime;

        if (item.size >= LARGE_FILE) result.largeFiles.add(item);
        if (path.contains("screenshot") || name.contains("screenshot") || path.contains("screenshots")) {
            result.screenshots.add(item);
        }
        if (path.contains("/download") || path.startsWith("download") || path.contains("/downloads")) {
            result.downloads.add(item);
        }
        if ("application/vnd.android.package-archive".equals(mime) || name.endsWith(".apk")) {
            result.apkFiles.add(item);
        }
        if (modifiedMillis > 0 && System.currentTimeMillis() - modifiedMillis >= OLD_MILLIS) {
            result.oldMedia.add(item);
        }
    }

    private void findExactDuplicates(ScanResult result) {
        Map<Long, List<MediaItem>> bySize = new HashMap<>();
        for (MediaItem item : result.all) {
            if (item.size > 0) bySize.computeIfAbsent(item.size, k -> new ArrayList<>()).add(item);
        }

        Set<String> added = new HashSet<>();
        for (List<MediaItem> sameSize : bySize.values()) {
            if (sameSize.size() < 2) continue;

            Map<String, List<MediaItem>> byHash = new HashMap<>();
            for (MediaItem item : sameSize) {
                String hash = sha256(item.uri);
                if (hash != null) byHash.computeIfAbsent(hash, k -> new ArrayList<>()).add(item);
            }

            for (List<MediaItem> sameHash : byHash.values()) {
                if (sameHash.size() < 2) continue;
                for (MediaItem item : sameHash) {
                    if (added.add(item.uri.toString())) result.duplicates.add(item);
                }
            }
        }
    }

    private String sha256(Uri uri) {
        try (InputStream input = resolver.openInputStream(uri)) {
            if (input == null) return null;
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[64 * 1024];
            int n;
            while ((n = input.read(buffer)) > 0) digest.update(buffer, 0, n);
            StringBuilder out = new StringBuilder();
            for (byte b : digest.digest()) out.append(String.format(Locale.US, "%02x", b));
            return out.toString();
        } catch (Exception ignored) {
            return null;
        }
    }
}
