package com.nexvary.smartcleaner;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

public final class StorageTreeScanner {
    private static final String[] PROJECTION = {
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED
    };
    private final Context context;

    public StorageTreeScanner(Context context) {
        this.context = context.getApplicationContext();
    }

    private static final class Folder {
        final String id, path;
        Folder(String id, String path) { this.id = id; this.path = path; }
    }

    public ScanResult scan(Uri treeUri) { return scan(treeUri,true); }

    ScanResult scan(Uri treeUri, boolean includeSimilarImages) {
        ScanResult result = list(treeUri);
        MediaScanner scanner = new MediaScanner(context);
        if (includeSimilarImages) scanner.analyze(result);
        else {
            scanner.findExactDuplicates(result);
            result.finish(context);
        }
        return result;
    }

    ScanResult list(Uri treeUri) {
        ScanResult result = new ScanResult();
        append(treeUri,result);
        return result;
    }

    void append(Uri treeUri, ScanResult result) {
        ArrayDeque<Folder> pending = new ArrayDeque<>();
        Set<String> visited = new HashSet<>();
        try {
            String root = DocumentsContract.getTreeDocumentId(treeUri);
            visited.add(root);
            pending.add(new Folder(root, ""));
        } catch (Exception error) {
            result.coverage.error(error);
        }
        // Close each provider cursor before opening the next. A failed subtree
        // leaves its siblings in the queue and prevents a complete status.
        while (!pending.isEmpty() && !result.coverage.interrupted()) {
            try {
                readChildren(treeUri, pending.removeLast(), pending, visited, result);
            } catch (Exception error) {
                result.coverage.error(error);
            }
        }
    }

    private void readChildren(Uri tree, Folder parent, ArrayDeque<Folder> pending,
                              Set<String> visited, ScanResult result) throws IOException {
        Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, parent.id);
        try (Cursor cursor = context.getContentResolver().query(children, PROJECTION, null, null, null)) {
            if (cursor == null) throw new IOException();
            if (cursor.getExtras().getBoolean(DocumentsContract.EXTRA_LOADING)) result.coverage.skipped++;
            if (cursor.getExtras().containsKey(DocumentsContract.EXTRA_ERROR)) result.coverage.failed++;
            while (!result.coverage.interrupted() && cursor.moveToNext()) {
                String childId = cursor.getString(0);
                String name = cursor.getString(1);
                String mime = cursor.getString(2);
                if (childId == null || childId.isEmpty() || mime == null) {
                    result.coverage.skipped++;
                    continue;
                }
                String safeName = name == null ? "Unnamed" : name;
                String path = parent.path.isEmpty() ? safeName : parent.path + "/" + safeName;
                if (DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)) {
                    if (visited.add(childId)) pending.add(new Folder(childId, path));
                    else result.coverage.skipped++;
                    continue;
                }
                long size = cursor.isNull(3) ? -1L : cursor.getLong(3);
                long modified = cursor.isNull(4) ? 0L : cursor.getLong(4) / 1000L;
                Uri child = DocumentsContract.buildDocumentUriUsingTree(tree, childId);
                MediaItem item = new MediaItem(child, safeName, size, modified, mime, path);
                if (result.index(item)) {
                    result.parentIds.put(item,parent.id);
                    MediaScanner.classify(item,result);
                }
            }
        }
    }
}
