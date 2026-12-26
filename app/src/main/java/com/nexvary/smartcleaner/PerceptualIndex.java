package com.nexvary.smartcleaner;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Review candidates only. A perceptual match must never authorize deletion. */
final class PerceptualIndex<T> {
    static final int SIZE = 32;
    private static final double[][] COS = new double[8][SIZE];
    static {
        for (int k = 0; k < 8; k++) {
            for (int x = 0; x < SIZE; x++) {
                COS[k][x] = Math.cos(Math.PI * (x + 0.5) * k / SIZE);
            }
        }
    }

    /** Four rotations, retaining no pixels. Contrast is a coarse detail estimate. */
    static final class Fingerprint {
        final int width, height, contrast;
        final long[] average = new long[4], difference = new long[4], perceptual = new long[4];
        final int red, green, blue;

        Fingerprint(int width, int height, int[] pixels) {
            if (pixels.length != SIZE * SIZE || width <= 0 || height <= 0) throw new IllegalArgumentException();
            this.width = width;
            this.height = height;
            int[] gray = new int[pixels.length];
            int r = 0, g = 0, b = 0, light = 0, detail = 0;
            for (int i = 0; i < pixels.length; i++) {
                int cr = (pixels[i] >>> 16) & 255, cg = (pixels[i] >>> 8) & 255, cb = pixels[i] & 255;
                r += cr;
                g += cg;
                b += cb;
                gray[i] = (77 * cr + 150 * cg + 29 * cb) >> 8;
                light += gray[i];
                if (i % SIZE != 0) detail += Math.abs(gray[i] - gray[i - 1]);
                if (i >= SIZE) detail += Math.abs(gray[i] - gray[i - SIZE]);
            }
            contrast = detail / (2 * SIZE * (SIZE - 1));
            red = r / pixels.length;
            green = g / pixels.length;
            blue = b / pixels.length;
            int[] blocks = new int[64];
            double[] horizontal = new double[8 * SIZE], spectrum = new double[64];
            for (int y = 0; y < SIZE; y++) {
                for (int x = 0; x < SIZE; x++) {
                    int intensity = gray[y * SIZE + x];
                    blocks[(y / 4) * 8 + x / 4] += intensity;
                    for (int u = 0; u < 8; u++) horizontal[y * 8 + u] += intensity * COS[u][x];
                }
            }
            for (int i = 1; i < 64; i++) {
                for (int y = 0; y < SIZE; y++) spectrum[i] += horizontal[y * 8 + i % 8] * COS[i / 8][y];
                spectrum[i] = Math.rint(spectrum[i] * 100) / 100;
            }
            // Rotating a DCT swaps the axes and changes the sign of odd frequencies.
            double[] ordered = new double[64];
            for (int turn = 0; turn < 4; turn++) {
                for (int i = 0; i < 64; i++) {
                    int x = i % 8, y = i / 8;
                    if (64 * blocks[at(x, y, 8, turn)] >= light) average[turn] |= 1L << i;
                    // Sample cell interiors. A small border crop shifts edges across
                    // the old single-column probes, creating spurious gradients.
                    int left = interior(gray,x,y,turn);
                    int right = x<7 ? interior(gray,x+1,y,turn) : interior(gray,7,(y+1)%8,turn);
                    if (left - right > 4 * 3) difference[turn] |= 1L << i;
                    int sign = turn == 1 ? x : turn == 2 ? x + y : turn == 3 ? y : 0;
                    ordered[i] = spectrum[turn % 2 == 0 ? i : 8 * x + y] * ((sign & 1) == 0 ? 1 : -1);
                }
                double[] sorted = ordered.clone();
                Arrays.sort(sorted, 1, 64);
                for (int i = 1; i < 64; i++) if (ordered[i] > sorted[32]) perceptual[turn] |= 1L << i;
            }
        }

        private static int interior(int[] gray,int x,int y,int turn) {
            int a=x*4+1,b=y*4+1;
            return gray[at(a,b,SIZE,turn)]+gray[at(a+1,b,SIZE,turn)]
                    +gray[at(a,b+1,SIZE,turn)]+gray[at(a+1,b+1,SIZE,turn)];
        }

        private static int at(int x, int y, int n, int turn) {
            switch (turn) {
                case 1: return (n - 1 - x) * n + y;
                case 2: return n * n - 1 - (y * n + x);
                case 3: return x * n + n - 1 - y;
                default: return y * n + x;
            }
        }

        boolean matches(Fingerprint previous, int turn, int limit) {
            if (Long.bitCount(average[turn] ^ previous.average[0]) > limit) return false;
            if (Long.bitCount(difference[turn] ^ previous.difference[0]) > limit
                    && Long.bitCount(perceptual[turn] ^ previous.perceptual[0]) > limit) return false;
            double ratio = turn % 2 == 0 ? (double) width / height : (double) height / width;
            double relative = ratio * previous.height / previous.width;
            if (relative > 1.15 || relative < 1/1.15) return false;
            // A flat field has little useful structure. Reject unrelated solid colors.
            return Math.min(contrast, previous.contrast) >= 2
                    || Math.max(Math.abs(red - previous.red), Math.max(Math.abs(green - previous.green),
                    Math.abs(blue - previous.blue))) <= 24;
        }

        boolean sameSignature(Fingerprint previous) {
            return width == previous.width && height == previous.height && contrast == previous.contrast
                    && red == previous.red && green == previous.green && blue == previous.blue
                    && average[0] == previous.average[0] && difference[0] == previous.difference[0]
                    && perceptual[0] == previous.perceptual[0];
        }
    }

    private static final class Entry<T> {
        final T value;
        final Fingerprint hash;
        long checked;
        Entry(T value, Fingerprint hash) { this.value = value; this.hash = hash; }
    }

    private final Map<Integer, List<Entry<T>>> bands = new HashMap<>();
    private final int[] probes;
    private final int threshold;
    private long search;

    PerceptualIndex(int threshold) {
        if (threshold < 0 || threshold > 10) throw new IllegalArgumentException("threshold");
        this.threshold = threshold;
        // Within Hamming radius r, at least one of four disjoint bands differs
        // in at most floor(r/4) bits. Probe those masks for every band.
        probes = new int[threshold < 4 ? 1 : threshold < 8 ? 17 : 137];
        int n = 1;
        for (int i = 0; i < 16 && threshold >= 4; i++) {
            probes[n++] = 1 << i;
            for (int j = 0; j < i && threshold >= 8; j++) probes[n++] = (1 << i) | (1 << j);
        }
    }

    private static int band(long bits, int index) {
        return (index << 16) | ((int)(bits >>> (index * 16)) & 65535);
    }

    void add(T item, Fingerprint hash, Consumer<T> matched) {
        boolean found = false;
        for (int turn = 0; turn < 4; turn++) {
            search++;
            for (int i = 0; i < 4; i++) {
                int key = band(hash.average[turn], i);
                for (int mask : probes) {
                    List<Entry<T>> group = bands.get(key ^ mask);
                    if (group == null) continue;
                    for (Entry<T> other : group) {
                        if (Thread.currentThread().isInterrupted()) return;
                        if (other.checked == search) continue;
                        other.checked = search;
                        if (!hash.matches(other.hash, turn, threshold)) continue;
                        if (!found) matched.accept(item);
                        matched.accept(other.value);
                        found = true;
                        // The representative already reported all earlier matches.
                        if (turn == 0 && hash.sameSignature(other.hash)) return;
                    }
                }
            }
        }
        Entry<T> entry = new Entry<>(item, hash);
        for (int i = 0; i < 4; i++) {
            bands.computeIfAbsent(band(hash.average[0], i), k -> new ArrayList<>()).add(entry);
        }
    }
}
