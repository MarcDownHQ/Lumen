package com.arzaroth.lumen;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.os.Build;

/**
 * Draws quad meshes: four vertices per quad in ring order, indexed (0, 1, 2) (0, 2, 3), each textured
 * with the whole sprite when there is one. Before Android 10 the GPU renderer skips drawVertices and
 * its JNI aborts unless the colours are as long as the coordinates, so there the quads go out as
 * one-row bitmap meshes, joined by zero-area cells, over a strip holding the sprite in every quad's
 * cell.
 */
final class Quads {
    static final int SPRITES = 32;
    static final int COLOURS = 2048;
    private static final int SLOT = 32;
    static boolean always;
    private static Bitmap white;

    private final Bitmap sprite;
    private final int run;
    private Bitmap strip;
    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
    final float[] meshV;
    final int[] meshC;
    private int stride;

    /** {@code sprite} is the bitmap the quads' paint samples, or null for colour-only quads. */
    Quads(Bitmap sprite) {
        this.sprite = sprite;
        run = sprite == null ? COLOURS : SPRITES;
        meshV = new float[run * 4 * 2 * 2];
        meshC = new int[run * 4 * 2];
    }

    static boolean meshed() {
        return always || Build.VERSION.SDK_INT < 29;
    }

    void draw(Canvas c, int q, float[] verts, float[] texs, int[] colors, short[] indices, Paint p) {
        if (q <= 0) return;
        if (!meshed()) {
            c.drawVertices(Canvas.VertexMode.TRIANGLES, q * 8, verts, 0, texs, 0, colors, 0, indices, 0, q * 6, p);
            return;
        }
        paint.set(p);
        paint.setShader(null);
        Bitmap b = strip();
        for (int first = 0; first < q; first += run) {
            int n = Math.min(run, q - first), slots = sprite == null ? n : run;
            fill(first, n, slots, verts, colors);
            c.drawBitmapMesh(b, slots * 4 - 1, 1, meshV, 0, meshC, 0, paint);
        }
    }

    /** Lays quads {@code first} to {@code first + n} out in a mesh of {@code slots} quads, the rest collapsed. */
    void fill(int first, int n, int slots, float[] v, int[] col) {
        stride = slots * 4;
        float lx = 0, ly = 0;
        for (int j = 0; j < slots; j++) {
            int a = j * 4;
            if (j >= n) {
                for (int k = 0; k < 4; k++) put(a + k, lx, ly, lx, ly, 0, 0);
                continue;
            }
            int o = (first + j) * 8, ci = (first + j) * 4;
            put(a, v[o], v[o + 1], v[o], v[o + 1], 0, 0);
            put(a + 1, v[o], v[o + 1], v[o + 6], v[o + 7], col[ci], col[ci + 3]);
            put(a + 2, v[o + 2], v[o + 3], v[o + 4], v[o + 5], col[ci + 1], col[ci + 2]);
            put(a + 3, v[o + 2], v[o + 3], v[o + 2], v[o + 3], 0, 0);
            lx = v[o + 2];
            ly = v[o + 3];
        }
    }

    private void put(int column, float tx, float ty, float bx, float by, int tc, int bc) {
        int t = column * 2, b = (stride + column) * 2;
        meshV[t] = tx;
        meshV[t + 1] = ty;
        meshV[b] = bx;
        meshV[b + 1] = by;
        meshC[column] = tc;
        meshC[stride + column] = bc;
    }

    private Bitmap strip() {
        if (sprite == null) {
            if (white == null) {
                white = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888);
                white.eraseColor(Color.WHITE);
            }
            return white;
        }
        if (strip == null) {
            strip = Bitmap.createBitmap((SPRITES * 4 - 1) * SLOT, SLOT, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(strip);
            Paint p = new Paint(Paint.FILTER_BITMAP_FLAG);
            Rect slot = new Rect();
            for (int j = 0; j < SPRITES; j++) {
                int x = (j * 4 + 1) * SLOT;
                slot.set(x, 0, x + SLOT, SLOT);
                c.drawBitmap(sprite, null, slot, p);
            }
        }
        return strip;
    }
}
