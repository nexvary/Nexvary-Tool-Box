package com.nexvary.smartcleaner;

import android.content.ContentUris;
import android.content.Context;
import android.database.Cursor;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import android.provider.OpenableColumns;

/** All resolver calls run on a worker. Missing metadata or grants fail closed. */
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
            if (kept == null) return !selection.scan.duplicates.contains(target);
            String hash = selection.digest(target);
            return !FileIdentity.key(target).equals(FileIdentity.key(kept))
                    && unchanged(kept)
                    && hash.equals(FileTypeUtils.sha256(context,kept.uri))
                    && hash.equals(FileTypeUtils.sha256(context,target.uri))
                    && unchanged(kept) && unchanged(target)
                    && !ExclusionStore.isExcluded(context,target);
        } catch (Exception unavailable) {
            return false;
        }
    }

    private boolean unchanged(MediaItem item) {
        // Scanned SAF entries come exclusively from buildDocumentUriUsingTree.
        // Provider discovery via PackageManager can miss a valid tree grant.
        boolean doc = DocumentsContract.isTreeUri(item.uri);
        if (!doc && !MediaStore.AUTHORITY.equals(item.uri.getAuthority())) return false;
        String id = doc ? DocumentsContract.Document.COLUMN_DOCUMENT_ID : MediaStore.MediaColumns._ID;
        String modified = doc ? DocumentsContract.Document.COLUMN_LAST_MODIFIED : MediaStore.MediaColumns.DATE_MODIFIED;
        String[] columns = {id, OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE, modified};
        String expected = doc ? DocumentsContract.getDocumentId(item.uri)
                : Long.toString(ContentUris.parseId(item.uri));
        try (Cursor c = context.getContentResolver().query(item.uri,columns,null,null,null)) {
            return c != null && c.getCount() == 1 && c.moveToFirst()
                    && expected.equals(c.getString(0)) && item.name.equals(c.getString(1))
                    && !c.isNull(2) && item.size == c.getLong(2)
                    && !c.isNull(3) && item.modified > 0
                    && item.modified == c.getLong(3) / (doc ? 1000L : 1L);
        }
    }

    boolean absent(MediaItem item) {
        try (Cursor c = context.getContentResolver().query(item.uri,
                new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)) {
            return c != null && c.getCount() == 0
                    && !c.getExtras().getBoolean(DocumentsContract.EXTRA_LOADING);
        } catch (RuntimeException unavailable) {
            return false;
        }
    }
}
