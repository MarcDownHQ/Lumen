package com.arzaroth.lumen;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.Shader;

final class Portrait {
    private Portrait() {
    }

    static Bitmap frame(Bitmap source, Bitmap landscape) {
        source.setHasAlpha(true);
        Canvas mask = new Canvas(source);
        int sw = source.getWidth();
        Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
        paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        feather(mask, paint, 0, 0, 0, sw * 0.115f);
        feather(mask, paint, sw, 0, sw * 0.8f, 0);
        feather(mask, paint, sw * 0.73f, 0, sw * 0.60f, sw * 0.19f);

        Canvas canvas = new Canvas(landscape);
        int w = landscape.getWidth(), h = landscape.getHeight();
        float scale = w / (1.75f * sw);
        paint.setShader(null);
        paint.setXfermode(null);
        canvas.save();
        canvas.translate(0, h * 0.18f);
        canvas.scale(scale, scale);
        canvas.drawBitmap(source, 0, 0, paint);
        canvas.restore();
        paint.setShader(new RadialGradient(w * 0.12f, h * 0.17f, w * 0.23f, 0xA0000000, 0, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, paint);
        paint.setShader(new RadialGradient(w * 0.15f, h * 0.74f, w * 0.29f, 0xC8000000, 0, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, paint);
        return landscape;
    }

    private static void feather(Canvas mask, Paint paint, float x0, float y0, float x1, float y1) {
        paint.setShader(new LinearGradient(x0, y0, x1, y1,
                new int[] {0, 0x28000000, 0x80000000, 0xD7000000, 0xFF000000}, null, Shader.TileMode.CLAMP));
        mask.drawRect(0, 0, mask.getWidth(), mask.getHeight(), paint);
    }
}
