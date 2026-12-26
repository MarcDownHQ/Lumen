package com.arzaroth.lumen;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;

final class Cloth {
    private static final int COLS = 16, ROWS = 12, POINTS = (COLS + 1) * (ROWS + 1);
    private final Bitmap patch;
    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final int left, top;
    private final float period, amplitude;
    private final float[] vertices = new float[POINTS * 2], weight = new float[POINTS];
    private final int[] light = new int[POINTS];

    Cloth(Bitmap picture, Pack.Layer layer) {
        float[] center = layer.pair("center", 0.5f, 0.5f), radius = layer.pair("radius", 0.1f, 0.1f);
        int w = picture.getWidth(), h = picture.getHeight();
        left = Math.max(0, Math.min(w - 1, Math.round((center[0] - radius[0]) * w)));
        top = Math.max(0, Math.min(h - 1, Math.round((center[1] - radius[1]) * h)));
        int width = Math.max(1, Math.min(w - left, Math.round(2 * radius[0] * w)));
        int height = Math.max(1, Math.min(h - top, Math.round(2 * radius[1] * h)));
        patch = Bitmap.createBitmap(picture, left, top, width, height);
        period = Math.max(0.5f, layer.num("period", 6f));
        amplitude = Math.min(width, height) * layer.num("amplitude", 0.06f);
        for (int i = 0; i < POINTS; i++) {
            float x = 2f * (i % (COLS + 1)) / COLS - 1, y = 2f * (i / (COLS + 1)) / ROWS - 1;
            weight[i] = 1 - Noise.smooth(0.04f, 1, x * x + y * y);
        }
    }

    void draw(Canvas c, float clock, float fade) {
        double phase = (clock % period) * (2 * Math.PI / period);
        double gust = Math.sin(phase);
        for (int i = 0; i < POINTS; i++) {
            float u = (i % (COLS + 1)) / (float) COLS, v = (i / (COLS + 1)) / (float) ROWS;
            double wave = phase * 2 + u * 7 - v * 3;
            float lift = (float) (0.65 * Math.sin(wave) + 0.35 * Math.sin(phase * 3 + u * 10 + v * 2));
            float swell = (float) Math.cos(wave + gust);
            vertices[2 * i] = left + u * patch.getWidth() + weight[i] * amplitude * swell * 0.55f;
            vertices[2 * i + 1] = top + v * patch.getHeight() + weight[i] * amplitude * lift;
            int shade = Math.round(fade * (255 - 22 * weight[i] * (1 + swell)));
            light[i] = Color.rgb(shade, shade, shade);
        }
        c.drawBitmapMesh(patch, COLS, ROWS, vertices, 0, light, 0, paint);
    }
}
