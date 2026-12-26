package com.nexvary.smartcleaner;

import android.content.ContentUris;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import android.provider.OpenableColumns;

/** Resolver calls run on the cleanup worker. Missing metadata or grants fail closed. */
final class CleanupVerifier {
    private final Context context;
    private final CleanupSelection selection;

    CleanupVerifier(Context context, CleanupSelection selection) {
        this.context = context;
        this.selection = selection;
    }

    boolean eligible(MediaItem target) {
        try {
            if (selection.scan != ScanStore.latest || !selection.available(target)
                    || ExclusionStore.isExcluded(context,target) || !unchanged(target)) return false;
            MediaItem kept = selection.keeper(target);
            if (kept == null) {
                // An old group must never silently become an ungrouped candidate.
                if (selection.digest(target) != null || selection.scan.duplicates.contains(target)) return false;
            } else {
                String hash = selection.digest(target);
                if (FileIdentity.key(target).equals(FileIdentity.key(kept))
                        || !unchanged(kept)
                        || !hash.equals(FileTypeUtils.sha256(context,kept.uri))
                        || !hash.equals(FileTypeUtils.sha256(context,target.uri))
                        || !unchanged(kept) || !unchanged(target)) return false;
            }
            return selection.scan == ScanStore.latest && selection.keeper(target) == kept
                    && selection.available(target) && !ExclusionStore.isExcluded(context,target);
        } catch (Exception unavailable) {
            return false;
        }
    }

    private static boolean complete(Cursor cursor) {
        if (cursor == null) return false;
        Bundle extras = cursor.getExtras();
        return extras != null && !extras.getBoolean(DocumentsContract.EXTRA_LOADING)
                && !extras.containsKey(DocumentsContract.EXTRA_ERROR)
                && (!extras.containsKey(android.content.ContentResolver.EXTRA_TOTAL_COUNT)
                || extras.getInt(android.content.ContentResolver.EXTRA_TOTAL_COUNT) == cursor.getCount());
    }

    private boolean unchanged(MediaItem item) {
        boolean doc = DocumentsContract.isTreeUri(item.uri);
        if (!"content".equals(item.uri.getScheme()) || item.size < 0 || item.modified <= 0) return false;
        if (!doc && !MediaStore.AUTHORITY.equals(item.uri.getAuthority())) return false;
        String id = doc ? DocumentsContract.Document.COLUMN_DOCUMENT_ID : MediaStore.MediaColumns._ID;
        String modified = doc ? DocumentsContract.Document.COLUMN_LAST_MODIFIED : MediaStore.MediaColumns.DATE_MODIFIED;
        String[] columns = {id, OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE, modified};
        boolean checkRevision=!doc && android.os.Build.VERSION.SDK_INT>=30 && MediaIndex.versioned(item);
        if (checkRevision && android.os.Build.VERSION.SDK_INT>=30) {
            if (!item.volumeVersion.equals(MediaStore.getVersion(context,item.volume))) return false;
            columns=java.util.Arrays.copyOf(columns,5);
            columns[4]=MediaStore.MediaColumns.GENERATION_MODIFIED;
        }
        String expected = doc ? DocumentsContract.getDocumentId(item.uri)
                : Long.toString(ContentUris.parseId(item.uri));
        try (Cursor c = context.getContentResolver().query(item.uri,columns,null,null,null)) {
            return complete(c) && c.getCount() == 1 && c.moveToFirst()
                    && (!checkRevision || (!c.isNull(4) && c.getLong(4)==item.generation))
                    && expected.equals(c.getString(0)) && item.name.equals(c.getString(1))
                    && !c.isNull(2) && item.size == c.getLong(2)
                    && !c.isNull(3) && item.modified == c.getLong(3) / (doc ? 1000L : 1L);
        }
    }

    // A provider may return null for either a missing document or an unavailable
    // volume. Confirm membership before deletion and absence afterwards using the
    // same parent ID from traversal, never a path reconstructed from display names.
    boolean membership(MediaItem item, boolean expectedPresent) {
        if (!DocumentsContract.isTreeUri(item.uri)) return true;
        String parent = selection.scan.parentIds.get(item);
        if (parent == null) return false;
        String expected = DocumentsContract.getDocumentId(item.uri);
        Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(item.uri, parent);
        String[] columns = {DocumentsContract.Document.COLUMN_DOCUMENT_ID, OpenableColumns.DISPLAY_NAME};
        try (Cursor c = context.getContentResolver().query(children,columns,null,null,null)) {
            if (!complete(c)) return false;
            int seen = 0;
            boolean found = false;
            while (c.moveToNext()) {
                if (Thread.currentThread().isInterrupted() || c.isNull(0) || c.isNull(1)) return false;
                if (expected.equals(c.getString(0))) {
                    if (found || !item.name.equals(c.getString(1))) return false;
                    found = true;
                } else if (!expectedPresent && item.name.equals(c.getString(1))) {
                    return false;
                }
                seen++;
            }
            return seen == c.getCount() && found == expectedPresent && complete(c);
        } catch (RuntimeException unavailable) {
            return false;
        }
    }

    boolean absent(MediaItem item) {
        boolean doc = DocumentsContract.isTreeUri(item.uri);
        try (Cursor c = context.getContentResolver().query(item.uri,
                new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)) {
            if (c == null ? !doc : !complete(c) || c.getCount() != 0) return false;
        } catch (RuntimeException unavailable) {
            return false;
        }
        if (!membership(item,false)) return false;
        MediaItem kept = selection.keeper(item);
        try {
            return kept == null || (unchanged(kept)
                    && selection.digest(item).equals(FileTypeUtils.sha256(context,kept.uri)));
        } catch (Exception unavailable) {
            return false;
        }
    }
}
