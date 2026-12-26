package com.nexvary.smartcleaner;

import android.content.ContentUris;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.MediaStore;

import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MediaScanner {
    private static final long LARGE_FILE = 100L * 1024L * 1024L;
    private static final long OLD_SECONDS = 180L * 24L * 60L * 60L;
    private final Context context;
    private final Map<String,String> versions = new HashMap<>();
    private String scope = "";
    private MediaIndex index;

    public MediaScanner(Context context) { this.context = context.getApplicationContext(); }

    public ScanResult scan() {
        ScanResult result = new ScanResult();
        discover(result, "");
        analyze(result);
        return result;
    }

    void discover(ScanResult result, String scope) {
        this.scope=scope;
        boolean modern = android.os.Build.VERSION.SDK_INT >= 33;
        boolean selected = android.os.Build.VERSION.SDK_INT >= 34
                && granted(android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED);
        boolean legacy = !modern && granted(android.Manifest.permission.READ_EXTERNAL_STORAGE);
        boolean images = legacy || (modern && granted(android.Manifest.permission.READ_MEDIA_IMAGES));
        boolean video = legacy || (modern && granted(android.Manifest.permission.READ_MEDIA_VIDEO));
        boolean audio = legacy || (modern && granted(android.Manifest.permission.READ_MEDIA_AUDIO));
        if (!images) result.coverage.permissionDenied++;
        if (!video) result.coverage.permissionDenied++;
        if (!audio) result.coverage.permissionDenied++;
        if (images || selected) queryCollection(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, result, false);
        if (video || selected) queryCollection(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, result, false);
        if (audio) queryCollection(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, result, false);
        queryCollection(MediaStore.Files.getContentUri("external"), result, true);
    }

    void analyze(ScanResult result) { analyze(result,6,false,false); }

    void analyze(ScanResult result,int threshold,boolean quick,boolean incremental) {
        result.coverage.beginPhase(1);
        try (MediaIndex cache=incremental?new MediaIndex(context):null) {
            if (cache!=null) {
                try { cache.start(); index=cache; }
                catch (RuntimeException unavailable) { result.indexFailed=true; }
            }
            findExactDuplicates(result);
            result.coverage.beginPhase(2);
            if (!result.coverage.interrupted())
                SimilarImageFinder.populate(context.getContentResolver(),result,threshold,quick,incremental);
            result.finish(context);
            if (index!=null && !result.coverage.partial()) {
                try { index.complete(scope.isEmpty()); }
                catch (RuntimeException unavailable) { result.indexFailed=true; }
            }
        } finally { index=null; }
    }

    private boolean granted(String permission) {
        return context.checkSelfPermission(permission) == android.content.pm.PackageManager.PERMISSION_GRANTED;
    }

    private void queryCollection(Uri collection, ScanResult result, boolean general) {
        if (result.coverage.interrupted()) return;
        String[] projection = {
                MediaStore.MediaColumns._ID,
                MediaStore.MediaColumns.DISPLAY_NAME,
                MediaStore.MediaColumns.SIZE,
                MediaStore.MediaColumns.DATE_MODIFIED,
                MediaStore.MediaColumns.MIME_TYPE,
                MediaStore.MediaColumns.RELATIVE_PATH,
                MediaStore.MediaColumns.VOLUME_NAME, MediaStore.MediaColumns.WIDTH, MediaStore.MediaColumns.HEIGHT
        };
        if (android.os.Build.VERSION.SDK_INT>=30) {
            projection=java.util.Arrays.copyOf(projection,projection.length+1);
            projection[projection.length-1]=MediaStore.MediaColumns.GENERATION_MODIFIED;
        }
        String selection = general ? MediaStore.MediaColumns.MIME_TYPE + "=? OR "
                + MediaStore.MediaColumns.RELATIVE_PATH + " LIKE ?" : null;
        String[] args = general ? new String[]{"application/vnd.android.package-archive", "%Download%"} : null;
        try (Cursor c = context.getContentResolver().query(collection, projection, selection, args,
                MediaStore.MediaColumns.DATE_MODIFIED + " DESC")) {
            if (c == null) throw new IOException();
            int idCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns._ID);
            int nameCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME);
            int sizeCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE);
            int dateCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED);
            int mimeCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE);
            int pathCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.RELATIVE_PATH);
            int volumeCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.VOLUME_NAME);
            while (!result.coverage.interrupted() && c.moveToNext()) {
                String volume = c.getString(volumeCol);
                if (volume == null || volume.isEmpty() || c.isNull(idCol)) {
                    result.coverage.skipped++;
                    continue;
                }
                if (!scope.isEmpty() && !scope.equals(volume)
                        && !("removable".equals(scope) && !"external_primary".equals(volume))) continue;
                Uri.Builder builder = collection.buildUpon().path(null).appendPath(volume);
                List<String> segments = collection.getPathSegments();
                for (int i = 1; i < segments.size(); i++) builder.appendPath(segments.get(i));
                Uri uri = ContentUris.withAppendedId(builder.build(), c.getLong(idCol));
                MediaItem item = new MediaItem(uri, c.getString(nameCol), c.isNull(sizeCol) ? -1 : c.getLong(sizeCol),
                        c.getLong(dateCol), c.getString(mimeCol), c.getString(pathCol));
                item.volume=volume;
                item.width=c.getInt(c.getColumnIndexOrThrow(MediaStore.MediaColumns.WIDTH));
                item.height=c.getInt(c.getColumnIndexOrThrow(MediaStore.MediaColumns.HEIGHT));
                if (android.os.Build.VERSION.SDK_INT>=30) {
                    item.generation=c.getLong(c.getColumnIndexOrThrow(MediaStore.MediaColumns.GENERATION_MODIFIED));
                    if (!versions.containsKey(volume)) {
                        try { versions.put(volume,MediaStore.getVersion(context,volume)); }
                        catch (RuntimeException unavailable) { versions.put(volume,""); }
                    }
                    String version=versions.get(volume);
                    if (version!=null) item.volumeVersion=version;
                }
                if (result.index(item)) classify(item, result);
            }
        } catch (Exception error) {
            result.coverage.error(error);
        }
    }

    static void classify(MediaItem item, ScanResult result) {
        String path = item.relativePath.toLowerCase(Locale.ROOT);
        String name = item.name.toLowerCase(Locale.ROOT);
        long nowSeconds = System.currentTimeMillis() / 1000L;
        if (item.size >= LARGE_FILE) result.largeFiles.add(item);
        if (path.contains("screenshot") || name.contains("screenshot")) result.screenshots.add(item);
        if (path.contains("download")) result.downloads.add(item);
        if (item.mime.equals("application/vnd.android.package-archive") || name.endsWith(".apk")) result.apkFiles.add(item);
        if (item.modified > 0 && nowSeconds - item.modified >= OLD_SECONDS) result.oldMedia.add(item);
    }

    void findExactDuplicates(ScanResult result) {
        result.duplicates.clear();
        result.duplicateGroups.clear();
        Map<Long, Integer> counts = new HashMap<>();
        boolean unknown = false;
        for (MediaItem item : result.all) {
            if (item.size < 0) unknown = true;
            else counts.merge(item.size, 1, Integer::sum);
        }
        // Unknown lengths may match any bucket. Never assume an unknown length is zero.
        Map<String, List<MediaItem>> hashes = new LinkedHashMap<>();
        Map<MediaItem,String> checkpoint=new HashMap<>();
        int start=0;
        byte[] buffer = new byte[64 * 1024];
        for (MediaItem item : result.all) {
            if (result.coverage.interrupted()) break;
            result.coverage.scanned++;
            try {
                if (unknown || counts.get(item.size) > 1) {
                    String hash=null;
                    if (index!=null) {
                        try { hash=index.lookup(item); }
                        catch (RuntimeException unavailable) { index=null; result.indexFailed=true; }
                    }
                    if (hash==null) hash=sha256(item,buffer);
                    else result.digestCacheHits++;
                    if (index!=null) checkpoint.put(item,hash);
                    hashes.computeIfAbsent(hash, k -> new ArrayList<>()).add(item);
                }
            } catch (Exception error) {
                result.unreadable.add(item);
                result.coverage.incomplete(item);
                if (result.coverage.interrupted()) break;
                result.coverage.error(error);
            }
            int end=(int)++result.coverage.processed;
            if (index!=null && (end-start>=128 || end==result.all.size())) {
                try { index.checkpoint(context,result,checkpoint,start,end); }
                catch (RuntimeException unavailable) { index=null; result.indexFailed=true; }
                start=end;
                checkpoint.clear();
            }
        }
        for (Map.Entry<String,List<MediaItem>> entry : hashes.entrySet()) {
            List<MediaItem> group = entry.getValue();
            if (group.size() < 2) continue;
            result.duplicateGroups.put(entry.getKey(), group);
            result.duplicates.addAll(group);
        }
    }

    private String sha256(MediaItem item, byte[] buffer) throws Exception {
        try (InputStream in = context.getContentResolver().openInputStream(item.uri)) {
            if (in == null) throw new IOException();
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            long bytes = 0;
            int read;
            while ((read = in.read(buffer)) != -1) {
                if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
                if (read == 0) throw new IOException();
                bytes = Math.addExact(bytes, read);
                digest.update(buffer, 0, read);
            }
            if (item.size >= 0 && bytes != item.size) throw new IOException();
            StringBuilder out = new StringBuilder();
            for (byte b : digest.digest()) {
                out.append(Character.forDigit((b & 255) >>> 4, 16)).append(Character.forDigit(b & 15, 16));
            }
            return out.toString();
        }
    }
}
