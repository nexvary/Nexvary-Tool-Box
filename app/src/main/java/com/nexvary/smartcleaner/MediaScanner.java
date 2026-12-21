package com.nexvary.smartcleaner;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.MediaStore;

import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MediaScanner {
    private static final long LARGE_FILE = 100L * 1024L * 1024L;
    private static final long OLD_SECONDS = 180L * 24L * 60L * 60L;
    private final Context context;

    public MediaScanner(Context context) { this.context = context.getApplicationContext(); }

    public ScanResult scan() {
        ScanResult result = new ScanResult();

        if (canReadImages()) {
            queryCollection(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, result);
        }
        if (canReadVideo()) {
            queryCollection(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, result);
        }
        if (canReadAudio()) {
            queryCollection(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, result);
        }

        queryGeneralFiles(result);
        findExactDuplicates(result);
        SimilarImageFinder.populate(context.getContentResolver(), result);
        return result;
    }

    private boolean granted(String permission) {
        return context.checkSelfPermission(permission) == android.content.pm.PackageManager.PERMISSION_GRANTED;
    }

    private boolean hasSelectedVisualAccess() {
        return android.os.Build.VERSION.SDK_INT >= 34
                && granted(android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED);
    }

    private boolean canReadImages() {
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            return granted(android.Manifest.permission.READ_MEDIA_IMAGES) || hasSelectedVisualAccess();
        }
        return granted(android.Manifest.permission.READ_EXTERNAL_STORAGE);
    }

    private boolean canReadVideo() {
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            return granted(android.Manifest.permission.READ_MEDIA_VIDEO) || hasSelectedVisualAccess();
        }
        return granted(android.Manifest.permission.READ_EXTERNAL_STORAGE);
    }

    private boolean canReadAudio() {
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            return granted(android.Manifest.permission.READ_MEDIA_AUDIO);
        }
        return granted(android.Manifest.permission.READ_EXTERNAL_STORAGE);
    }

    private void queryCollection(Uri collection, ScanResult result) {
        String[] projection = {
                MediaStore.MediaColumns._ID,
                MediaStore.MediaColumns.DISPLAY_NAME,
                MediaStore.MediaColumns.SIZE,
                MediaStore.MediaColumns.DATE_MODIFIED,
                MediaStore.MediaColumns.MIME_TYPE,
                MediaStore.MediaColumns.RELATIVE_PATH
        };
        try (Cursor c = context.getContentResolver().query(collection, projection, null, null, MediaStore.MediaColumns.DATE_MODIFIED + " DESC")) {
            if (c == null) return;
            int idCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns._ID);
            int nameCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME);
            int sizeCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE);
            int dateCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED);
            int mimeCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE);
            int pathCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.RELATIVE_PATH);
            while (c.moveToNext()) {
                long id = c.getLong(idCol);
                Uri uri = ContentUris.withAppendedId(collection, id);
                MediaItem item = new MediaItem(uri, c.getString(nameCol), c.getLong(sizeCol), c.getLong(dateCol), c.getString(mimeCol), c.getString(pathCol));
                addClassifications(item, result);
            }
        } catch (SecurityException error) {
            appendWarning(result, "Media access denied for " + collection);
        } catch (Exception error) {
            appendWarning(result, "Media query failed: " + error.getClass().getSimpleName());
        }
    }

    private void queryGeneralFiles(ScanResult result) {
        Uri collection = MediaStore.Files.getContentUri("external");
        String[] projection = { MediaStore.Files.FileColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME, MediaStore.MediaColumns.SIZE,
                MediaStore.MediaColumns.DATE_MODIFIED, MediaStore.MediaColumns.MIME_TYPE, MediaStore.MediaColumns.RELATIVE_PATH };
        String selection = MediaStore.MediaColumns.MIME_TYPE + "=? OR " + MediaStore.MediaColumns.RELATIVE_PATH + " LIKE ?";
        String[] args = {"application/vnd.android.package-archive", "%Download%"};
        try (Cursor c = context.getContentResolver().query(collection, projection, selection, args, MediaStore.MediaColumns.DATE_MODIFIED + " DESC")) {
            if (c == null) return;
            int idCol = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID);
            int nameCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME);
            int sizeCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE);
            int dateCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED);
            int mimeCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE);
            int pathCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.RELATIVE_PATH);
            while (c.moveToNext()) {
                Uri uri = ContentUris.withAppendedId(collection, c.getLong(idCol));
                MediaItem item = new MediaItem(uri, c.getString(nameCol), c.getLong(sizeCol), c.getLong(dateCol), c.getString(mimeCol), c.getString(pathCol));
                String key = item.uri.toString();
                boolean exists = false;
                for (MediaItem i : result.all) if (i.uri.toString().equals(key)) { exists = true; break; }
                if (!exists) addClassifications(item, result);
            }
        } catch (SecurityException error) {
            appendWarning(result, "General file index is restricted by Android");
        } catch (Exception error) {
            appendWarning(result, "General file query failed: " + error.getClass().getSimpleName());
        }
    }

    private void appendWarning(ScanResult result, String message) {
        if (message == null || message.trim().isEmpty()) return;
        if (result.warning == null || result.warning.isEmpty()) result.warning = message;
        else if (!result.warning.contains(message)) result.warning += " • " + message;
    }

    private void addClassifications(MediaItem item, ScanResult result) {
        result.all.add(item);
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
        Map<Long, List<MediaItem>> sameSize = new HashMap<>();
        for (MediaItem item : result.all) {
            if (item.size <= 0 || !(item.mime.startsWith("image/") || item.mime.startsWith("video/"))) continue;
            sameSize.computeIfAbsent(item.size, k -> new ArrayList<>()).add(item);
        }
        ContentResolver resolver = context.getContentResolver();
        for (List<MediaItem> group : sameSize.values()) {
            if (group.size() < 2) continue;
            Map<String, List<MediaItem>> byHash = new HashMap<>();
            for (MediaItem item : group) {
                String hash = sha256(resolver, item.uri);
                if (hash != null) byHash.computeIfAbsent(hash, k -> new ArrayList<>()).add(item);
            }
            for (List<MediaItem> duplicates : byHash.values()) {
                if (duplicates.size() > 1) result.duplicates.addAll(duplicates);
            }
        }
    }

    private String sha256(ContentResolver resolver, Uri uri) {
        try (java.io.InputStream in = resolver.openInputStream(uri)) {
            if (in == null) return null;
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = in.read(buffer)) != -1) {
                if(Thread.currentThread().isInterrupted())return null;
                digest.update(buffer,0,read);
            }
            StringBuilder out = new StringBuilder();
            for (byte b : digest.digest()) out.append(String.format(Locale.US, "%02x", b));
            return out.toString();
        } catch (Exception e) { return null; }
    }
}
