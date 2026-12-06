package com.arzaroth.lumen;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;

/** Draws quad meshes: four vertices per quad in ring order, indexed (0, 1, 2) (0, 2, 3), each textured with the whole sprite when there is one. */
final class Quads {
    private final Bitmap sprite;

    /** {@code sprite} is the bitmap the quads' paint samples, or null for colour-only quads. */
    Quads(Bitmap sprite) {
        this.sprite = sprite;
    }

    void draw(Canvas c, int q, float[] verts, float[] texs, int[] colors, short[] indices, Paint p) {
        if (q <= 0) return;
        c.drawVertices(Canvas.VertexMode.TRIANGLES, q * 8, verts, 0, texs, 0, colors, 0, indices, 0, q * 6, p);
    }
}
