package com.nexvary.smartcleaner;

import android.content.ContentResolver;
import android.graphics.Bitmap;
import android.graphics.ImageDecoder;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** Visual review is separate from the exact duplicate and keeper lists. */
public final class SimilarImageFinder {
    private static final int BATCH = 64;
    static final int QUICK_LIMIT = 800;
    private static final Map<String, PerceptualIndex.Fingerprint> CACHE = Collections.synchronizedMap(
            new LinkedHashMap<String, PerceptualIndex.Fingerprint>(128, 0.75f, true) {
                @Override protected boolean removeEldestEntry(Map.Entry<String, PerceptualIndex.Fingerprint> entry) {
                    return size() > 4096;
                }
            });

    private SimilarImageFinder() {}
    static void clearCache() { CACHE.clear(); }

    public static void populate(ContentResolver resolver, ScanResult result) {
        populate(resolver, result, 6, false);
    }

    public static void populate(ContentResolver resolver, ScanResult result, int threshold, boolean quick) {
        populate(resolver, result, threshold, quick, false);
    }

    public static void populate(ContentResolver resolver, ScanResult result, int threshold,
                                boolean quick, boolean incremental) {
        scan(result, threshold, quick, incremental, item -> decode(resolver, item));
    }

    interface Decoder {
        PerceptualIndex.Fingerprint read(MediaItem item) throws Exception;
    }

    static void scan(ScanResult result, int threshold, boolean quick, boolean incremental, Decoder decoder) {
        PerceptualIndex<MediaItem> index = new PerceptualIndex<>(threshold);
        Set<MediaItem> matches = new LinkedHashSet<>();
        result.similarImages.clear();
        result.similarityCacheHits = 0;
        int images = 0;
        long total=0;
        for (MediaItem candidate:result.all) if (candidate.mime.startsWith("image/")) total++;
        result.coverage.visualTotal=quick?Math.min(total,QUICK_LIMIT):total;
        result.coverage.visualDone=0;
        for (int start = 0; start < result.all.size(); start += BATCH) {
            int end = Math.min(result.all.size(), start + BATCH);
            for (int i = start; i < end; i++) {
                if (result.coverage.interrupted()) return;
                MediaItem item = result.all.get(i);
                if (!item.mime.startsWith("image/")) continue;
                if (quick && images >= QUICK_LIMIT) {
                    result.coverage.skipped++;
                    result.coverage.incomplete(item);
                    continue;
                }
                result.coverage.visualDone=images++;
                String key = incremental && MediaIndex.versioned(item)
                        ? FileIdentity.key(item) + "|" + item.volumeVersion + "|" + item.generation
                        + "|" + item.size + "|" + item.modified : null;
                PerceptualIndex.Fingerprint hash = key == null ? null : CACHE.get(key);
                if (hash == null) {
                    try {
                        hash = decoder.read(item);
                    } catch (Exception error) {
                        result.coverage.incomplete(item);
                        if (result.coverage.interrupted()) return;
                        result.coverage.error(error);
                        continue;
                    }
                    if (result.coverage.interrupted()) return;
                    if (key != null) CACHE.put(key, hash);
                } else {
                    result.similarityCacheHits++;
                }
                item.width = hash.width;
                item.height = hash.height;
                index.add(item, hash, matches::add);
            }
        }
        if (result.coverage.interrupted()) return;
        result.coverage.visualDone=result.coverage.visualTotal;
        result.similarImages.addAll(matches);
        // Resolution is a review aid, never a recommendation to remove a file.
        result.similarImages.sort((a,b) -> Long.compare((long)b.width * b.height, (long)a.width * a.height));
    }

    private static PerceptualIndex.Fingerprint decode(ContentResolver resolver, MediaItem item)
            throws java.io.IOException {
        int[] size = new int[2];
        int n = PerceptualIndex.SIZE;
        Bitmap bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, item.uri),
                (decoder, info, source) -> {
                    size[0] = info.getSize().getWidth();
                    size[1] = info.getSize().getHeight();
                    decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                    decoder.setTargetSize(n, n);
                });
        try {
            int[] pixels = new int[n * n];
            bitmap.getPixels(pixels, 0, n, 0, 0, n, n);
            return new PerceptualIndex.Fingerprint(size[0], size[1], pixels);
        } finally {
            bitmap.recycle();
        }
    }
}
