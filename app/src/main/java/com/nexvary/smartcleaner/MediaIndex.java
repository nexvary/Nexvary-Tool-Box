package com.nexvary.smartcleaner;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.util.Locale;

/**
 * Opt-in, app-private metadata only. Never feed a historical row directly to
 * the user or a deletion request. Live discovery and grant checks always run.
 */
final class MediaIndex extends SQLiteOpenHelper {
    private static final String NAME = "media-index-161.db";
    private static final int BATCH = 128;
    private long revision;

    MediaIndex(Context context) { this(context,NAME); }
    MediaIndex(Context context,String name) { super(context,name,null,1); }
    static boolean clear(Context context) {
        SimilarImageFinder.clearCache();
        return !context.getDatabasePath(NAME).exists() || context.deleteDatabase(NAME);
    }
    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE media (identity TEXT PRIMARY KEY, uri TEXT NOT NULL, volume TEXT, "+
                "name TEXT, extension TEXT, mime TEXT, size INTEGER, modified INTEGER, width INTEGER, height INTEGER, "+
                "generation INTEGER, version TEXT, digest TEXT, revision INTEGER, excluded INTEGER)");
        db.execSQL("CREATE TABLE state (revision INTEGER PRIMARY KEY, complete INTEGER NOT NULL)");
    }
    @Override public void onUpgrade(SQLiteDatabase db,int from,int to) {
        throw new IllegalStateException("Unsupported media index version");
    }

    static boolean versioned(MediaItem item) {
        return !item.volume.isEmpty() && !item.volumeVersion.isEmpty() && item.generation > 0
                && item.size >= 0 && item.modified > 0;
    }

    void start() {
        SQLiteDatabase db = getWritableDatabase();
        db.execSQL("INSERT INTO state(complete) VALUES (0)");
        try (Cursor c = db.rawQuery("SELECT max(revision) FROM state",null)) {
            c.moveToFirst();
            revision = c.getLong(0);
        }
    }

    String lookup(MediaItem item) {
        if (!versioned(item)) return null;
        String[] keys = {FileIdentity.key(item),item.volumeVersion,Long.toString(item.generation),
                Long.toString(item.size),Long.toString(item.modified)};
        try (Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT digest FROM media WHERE identity=? AND version=? AND generation=? AND size=? AND modified=?",keys)) {
            if (!cursor.moveToFirst()) return null;
            String digest = cursor.getString(0);
            return digest != null && digest.matches("[0-9a-f]{64}") ? digest : null;
        }
    }

    void checkpoint(Context context, ScanResult scan, java.util.Map<MediaItem,String> hashes,
                    int first, int end) {
        SQLiteDatabase db = getWritableDatabase();
        for (int start=first; start<end; start+=BATCH) {
            if (scan.coverage.interrupted()) return;
            db.beginTransaction();
            try {
                for (int i=start; i<Math.min(end,start+BATCH); i++) {
                    MediaItem item=scan.all.get(i);
                    if (item.volume.isEmpty()) continue;
                    ContentValues row=new ContentValues();
                    int dot=item.name.lastIndexOf('.');
                    row.put("identity",FileIdentity.key(item));
                    row.put("uri",item.uri.toString());
                    row.put("volume",item.volume);
                    row.put("name",item.name);
                    row.put("extension",dot>0?item.name.substring(dot+1).toLowerCase(Locale.ROOT):"");
                    row.put("mime",item.mime);
                    row.put("size",item.size);
                    row.put("modified",item.modified);
                    row.put("width",item.width);
                    row.put("height",item.height);
                    row.put("generation",item.generation);
                    row.put("version",item.volumeVersion);
                    row.put("digest",hashes.get(item));
                    row.put("revision",revision);
                    row.put("excluded",ExclusionStore.isExcluded(context,item));
                    if (db.replaceOrThrow("media",null,row)==-1) throw new IllegalStateException();
                }
                db.setTransactionSuccessful();
            } finally { db.endTransaction(); }
        }
    }

    void complete(boolean allVolumes) {
        SQLiteDatabase db=getWritableDatabase();
        db.beginTransaction();
        try {
            if (allVolumes) db.delete("media","revision<>?",new String[]{Long.toString(revision)});
            db.execSQL("UPDATE state SET complete=1 WHERE revision=?",new Object[]{revision});
            db.delete("state","revision<?",new String[]{Long.toString(revision)});
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
    }
}
