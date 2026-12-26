package com.nexvary.smartcleaner;

import android.content.ContentResolver;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Lightweight on-device perceptual image similarity finder (average hash). */
public final class SimilarImageFinder {
    private SimilarImageFinder() {}

    public static void populate(ContentResolver resolver, ScanResult result) {
        List<MediaItem> images = new ArrayList<>();
        for (MediaItem i : result.all) if (i.mime != null && i.mime.startsWith("image/") && i.size > 0) images.add(i);
        // Bound work to protect low-memory devices. Most recent 800 indexed images are enough for the first release.
        if (images.size() > 800) {
            result.coverage.skipped += images.size() - 800;
            for (int i = 800; i < images.size(); i++) result.coverage.incomplete(images.get(i));
            images = images.subList(0, 800);
        }
        Map<Integer, List<Entry>> buckets = new HashMap<>();
        for (MediaItem item : images) {
            if (result.coverage.interrupted()) return;
            Long hash = aHash(resolver, item);
            if (hash == null) {
                result.coverage.failed++;
                result.coverage.incomplete(item);
                continue;
            }
            int prefix = (int)(hash >>> 52); // coarse bucket before Hamming distance
            buckets.computeIfAbsent(prefix, k -> new ArrayList<>()).add(new Entry(item, hash));
        }
        Set<String> added = new HashSet<>();
        for (List<Entry> group : buckets.values()) {
            for (int a=0; a<group.size(); a++) {
                if (result.coverage.interrupted()) return;
                for (int b=a+1; b<group.size(); b++) {
                    Entry x=group.get(a), y=group.get(b);
                    if (Long.bitCount(x.hash ^ y.hash) <= 6) {
                        if (added.add(x.item.uri.toString())) result.similarImages.add(x.item);
                        if (added.add(y.item.uri.toString())) result.similarImages.add(y.item);
                    }
                }
            }
        }
    }

    private static Long aHash(ContentResolver resolver, MediaItem item) {
        try {
            Bitmap b=android.graphics.ImageDecoder.decodeBitmap(android.graphics.ImageDecoder.createSource(resolver,item.uri),
                (decoder,info,source)->{
                    decoder.setAllocator(android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE);
                    decoder.setTargetSize(8,8);
                });
            int[] gray = new int[64]; long sum=0;
            for (int y=0;y<8;y++) for (int x=0;x<8;x++) {
                int c=b.getPixel(x,y); int g=(int)(0.299*((c>>16)&255)+0.587*((c>>8)&255)+0.114*(c&255));
                gray[y*8+x]=g; sum+=g;
            }
            b.recycle(); int avg=(int)(sum/64L); long h=0L;
            for (int i=0;i<64;i++) if (gray[i]>=avg) h |= (1L<<i);
            return h;
        } catch (Exception t) { return null; }
    }
    private static final class Entry { final MediaItem item; final long hash; Entry(MediaItem i,long h){item=i;hash=h;} }
}
