package com.arzaroth.lumen;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Build;

import java.util.Arrays;

/**
 * Draws plain squares as points, one drawPoints per colour and size. Before Android 9 the renderer
 * builds every cell of a bitmap mesh on the processor, 24 vertices a quad, where a point costs it 6
 * small ones: callers keep the colours and sizes few, and alpha comes in eight steps. The groups
 * are drawn in the order of their colours, so overlapping squares never swap places between frames.
 */
final class Squares {
    static boolean always;

    private final Paint paint = new Paint();
    private float[] xy = new float[1024], sorted = new float[1024];
    private int[] of = new int[512];
    private int count;

    private long[] keys = new long[64];
    private int[] members = new int[64], start = new int[64], order = new int[64];
    private int[] table = new int[256];
    private int groups;
    private boolean ready;

    static boolean pointed() {
        return always || Build.VERSION.SDK_INT < 28;
    }

    void clear() {
        count = 0;
        groups = 0;
        ready = false;
        Arrays.fill(table, 0);
    }

    int count() {
        return count;
    }

    int groups() {
        return groups;
    }

    /** A square centred on (x, y), {@code half} to each side. */
    void add(float x, float y, float half, int rgb, int alpha) {
        alpha = Math.min(255, ((alpha + 16) >> 5) << 5);
        if (alpha <= 0) return;
        if (count == of.length) {
            of = Arrays.copyOf(of, count * 2);
            xy = Arrays.copyOf(xy, count * 4);
        }
        int g = group(((long) Apps.withAlpha(rgb, alpha) << 32) | (Float.floatToIntBits(half) & 0xFFFFFFFFL));
        xy[count * 2] = x;
        xy[count * 2 + 1] = y;
        of[count++] = g;
        members[g]++;
        ready = false;
    }

    private int slot(long key) {
        return (int) ((key ^ (key >>> 29)) * 0x9E3779B1L >>> 16) & (table.length - 1);
    }

    private int group(long key) {
        int at = slot(key);
        for (int g; (g = table[at]) != 0; at = (at + 1) & (table.length - 1)) {
            if (keys[g - 1] == key) return g - 1;
        }
        if (groups == keys.length) {
            keys = Arrays.copyOf(keys, groups * 2);
            members = Arrays.copyOf(members, groups * 2);
            start = new int[groups * 2];
            order = new int[groups * 2];
        }
        keys[groups] = key;
        members[groups] = 0;
        table[at] = ++groups;
        if (groups * 2 > table.length) {
            table = new int[table.length * 2];
            for (int g = 0; g < groups; g++) {
                at = slot(keys[g]);
                while (table[at] != 0) at = (at + 1) & (table.length - 1);
                table[at] = g + 1;
            }
        }
        return groups - 1;
    }

    private void sort() {
        for (int i = 0; i < groups; i++) {
            int j = i;
            for (; j > 0 && keys[order[j - 1]] > keys[i]; j--) order[j] = order[j - 1];
            order[j] = i;
        }
        int at = 0;
        for (int i = 0; i < groups; i++) {
            start[order[i]] = at;
            at += members[order[i]];
        }
        if (sorted.length < count * 2) sorted = new float[xy.length];
        for (int i = 0; i < count; i++) {
            int o = start[of[i]]++ * 2;
            sorted[o] = xy[i * 2];
            sorted[o + 1] = xy[i * 2 + 1];
        }
        ready = true;
    }

    /** Draws every square with {@code p}'s blending and colour filter. */
    void draw(Canvas c, Paint p) {
        if (count == 0) return;
        if (!ready) sort();
        paint.set(p);
        paint.setAntiAlias(false);
        paint.setShader(null);
        paint.setStrokeCap(Paint.Cap.BUTT);
        for (int i = 0; i < groups; i++) {
            int g = order[i];
            paint.setColor((int) (keys[g] >>> 32));
            paint.setStrokeWidth(2f * Float.intBitsToFloat((int) keys[g]));
            c.drawPoints(sorted, (start[g] - members[g]) * 2, members[g] * 2, paint);
        }
    }
}
