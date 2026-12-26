package com.nexvary.smartcleaner;

import android.content.Context;
import android.content.UriPermission;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;
import android.os.storage.StorageManager;
import android.os.storage.StorageVolume;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Executor;

/** Per-activity snapshot of Android volumes and files attributable to each one. */
final class StorageVolumePanel {
    private static final String LOCAL = "com.android.externalstorage.documents";
    private LinearLayout panel;
    private int generation;

    void refresh(android.app.Activity activity, android.view.View categories, Executor executor) {
        if (panel == null) {
            panel = new LinearLayout(activity);
            panel.setOrientation(LinearLayout.VERTICAL);
            LinearLayout page = (LinearLayout) categories.getParent();
            page.addView(panel, page.indexOfChild(categories) + 1, new LinearLayout.LayoutParams(-1,-2));
        }
        panel.removeAllViews();
        int token = ++generation;
        ScanResult result = ScanStore.latest;
        long timestamp = ScanStore.completedAt;
        boolean partial = result.coverage.partial() || result.mediaChanged;
        // The cleanup flow removes results on the main thread. Copy only references.
        MediaItem[] snapshot = result.all.toArray(new MediaItem[0]);
        executor.execute(() -> {
            List<String> cards = new ArrayList<>();
            try {
                StorageManager manager = activity.getSystemService(StorageManager.class);
                Map<String,int[]> types = count(snapshot);
                Map<String,Integer> grants = grants(activity);
                for (StorageVolume volume : manager.getStorageVolumes()) {
                    if (Thread.currentThread().isInterrupted()) return;
                    try {
                        cards.add(describe(activity, manager, volume, grants, types, timestamp, partial));
                    } catch (RuntimeException detached) {
                        cards.add(activity.getString(R.string.volume_unavailable161));
                    }
                }
            } catch (RuntimeException unavailable) {
                cards.add(activity.getString(R.string.volume_unavailable161));
            }
            if (cards.isEmpty()) cards.add(activity.getString(R.string.volume_unavailable161));
            activity.runOnUiThread(() -> {
                if (token != generation || activity.isFinishing() || activity.isDestroyed()
                        || result != ScanStore.latest || timestamp != ScanStore.completedAt) return;
                int pad = UiPolish.dp(panel, 14);
                for (String text : cards) {
                    TextView card = new TextView(activity);
                    card.setText(text);
                    card.setTextSize(15);
                    card.setTextColor(activity.getColor(R.color.white));
                    card.setBackgroundResource(R.drawable.bg_panel);
                    card.setPadding(pad,pad,pad,pad);
                    LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1,-2);
                    params.topMargin = pad;
                    panel.addView(card, params);
                }
            });
        });
    }

    // The merged MediaStore "external" view cannot be assigned to any drive.
    static String mediaKey(String volume) {
        if (volume == null || volume.isEmpty() || "external".equalsIgnoreCase(volume)
                || "internal".equalsIgnoreCase(volume)) return null;
        return volume.toLowerCase(Locale.ROOT);
    }

    static String documentKey(String authority, String id) {
        if (!LOCAL.equals(authority) || id == null || id.indexOf(':') < 1) return null;
        String root = id.substring(0,id.indexOf(':'));
        if ("primary".equalsIgnoreCase(root)) return "external_primary";
        if ("external_primary".equalsIgnoreCase(root)) return null;
        return mediaKey(root);
    }

    private static Map<String,Integer> grants(Context context) {
        Map<String,Integer> result = new HashMap<>();
        try {
            for (UriPermission permission : context.getContentResolver().getPersistedUriPermissions()) {
                Uri uri = permission.getUri();
                if (!permission.isReadPermission() || !DocumentsContract.isTreeUri(uri)) continue;
                String key = documentKey(uri.getAuthority(), DocumentsContract.getTreeDocumentId(uri));
                if (key != null) result.merge(key, 1, Integer::sum);
            }
        } catch (RuntimeException unavailable) {
            return null;
        }
        return result;
    }

    static int bucket(String mime) {
        if (mime == null) return 3;
        if (mime.startsWith("image/")) return 0;
        if (mime.startsWith("video/")) return 1;
        if (mime.startsWith("audio/")) return 2;
        return 3;
    }

    private static Map<String,int[]> count(MediaItem[] snapshot) {
        Map<String,int[]> groups = new HashMap<>();
        for (MediaItem item : snapshot) {
            if (Thread.currentThread().isInterrupted()) break;
            Uri uri = item.uri;
            if (uri == null || !"content".equals(uri.getScheme())) continue;
            String key;
            if (MediaStore.AUTHORITY.equals(uri.getAuthority())) {
                List<String> segments = uri.getPathSegments();
                if (segments.isEmpty()) continue;
                key = mediaKey(segments.get(0));
            } else if (LOCAL.equals(uri.getAuthority())) {
                try {
                    key = documentKey(LOCAL, DocumentsContract.getDocumentId(uri));
                } catch (IllegalArgumentException unknown) {
                    continue;
                }
            } else continue;
            if (key != null) groups.computeIfAbsent(key, ignored -> new int[4])[bucket(item.mime)]++;
        }
        return groups;
    }

    private static String describe(Context c, StorageManager manager, StorageVolume v,
            Map<String,Integer> grants, Map<String,int[]> types, long timestamp, boolean partial) {
        String key = v.isPrimary() ? "external_primary" : mediaKey(v.getUuid());
        String name = v.isPrimary() && !v.isRemovable() ? c.getString(R.string.phone_storage) : v.getDescription(c);
        String state = v.getState();
        boolean readOnly = Environment.MEDIA_MOUNTED_READ_ONLY.equals(state);
        boolean mounted = readOnly || Environment.MEDIA_MOUNTED.equals(state);
        StringBuilder text = new StringBuilder(name).append(" · ").append(c.getString(
                v.isRemovable() ? R.string.volume_removable161 :
                v.isEmulated() ? R.string.volume_emulated161 : R.string.volume_fixed161));
        text.append('\n').append(c.getString(!mounted ? R.string.volume_unavailable161 :
                readOnly ? R.string.volume_readonly161 : R.string.volume_mounted161));
        if (mounted) text.append('\n').append(capacity(c,manager,v));
        text.append('\n').append(key == null || grants == null
                ? c.getString(R.string.volume_grants_unknown161)
                : c.getString(R.string.volume_grants161,grants.getOrDefault(key,0)));
        int[] totals = types.get(key);
        if (totals == null || timestamp <= 0 || !mounted) {
            text.append('\n').append(c.getString(R.string.volume_no_scan161));
        } else {
            Locale locale = c.getResources().getConfiguration().getLocales().get(0);
            String time = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, locale)
                    .format(new Date(timestamp));
            text.append('\n').append(c.getString(partial ? R.string.volume_partial161 :
                    R.string.volume_latest161,time));
            text.append('\n').append(c.getString(R.string.volume_types161,
                    totals[0],totals[1],totals[2],totals[3]));
        }
        return text.toString();
    }

    static int percent(long total, long available) {
        if (total <= 0 || available < 0 || available > total) return -1;
        return (int) ((total - available) * 100.0 / total);
    }

    private static String capacity(Context c, StorageManager manager, StorageVolume volume) {
        try {
            File root = null;
            if (Build.VERSION.SDK_INT >= 30) {
                root = volume.getDirectory();
            } else {
                for (File dir : c.getExternalFilesDirs(null)) {
                    if (dir != null && volume.equals(manager.getStorageVolume(dir))) {
                        root = dir;
                        break;
                    }
                }
            }
            if (root != null && root.isDirectory() && volume.equals(manager.getStorageVolume(root))) {
                StatFs stats = new StatFs(root.getAbsolutePath());
                long total = stats.getTotalBytes();
                long free = stats.getAvailableBytes();
                int used = percent(total,free);
                if (used >= 0 && volume.equals(manager.getStorageVolume(root))) {
                    return c.getString(R.string.volume_space161, android.text.format.Formatter.formatShortFileSize(c,total),
                            android.text.format.Formatter.formatShortFileSize(c,total-free), used, android.text.format.Formatter.formatShortFileSize(c,free));
                }
            }
        } catch (RuntimeException detached) {
            // Never substitute the data partition for an unreadable volume.
        }
        return c.getString(R.string.volume_no_space161);
    }
}
