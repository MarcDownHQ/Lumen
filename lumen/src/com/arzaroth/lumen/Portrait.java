package com.arzaroth.lumen;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Shader;

final class Portrait {
    private Portrait() {
    }

    static Bitmap frame(Bitmap source) {
        int w = Math.round(source.getWidth() * 1.75f), h = Math.round(w * 9f / 16);
        Bitmap framed = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        framed.setHasAlpha(false);
        Canvas canvas = new Canvas(framed);
        Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
        int navy = 0xFF0B1321;
        canvas.drawColor(navy);
        int sw = source.getWidth(), sh = source.getHeight();
        Rect landscape = new Rect(0, sh / 5, sw / 4, sh / 2);
        canvas.drawBitmap(source, landscape, new Rect(sw, 0, w, h), paint);
        canvas.drawBitmap(source, 0, h * 0.18f, paint);
        paint.setShader(new LinearGradient(0, 0, w, 0,
                new int[] {0xAA0B1321, 0x000B1321, 0x000B1321, navy, 0xD90B1321, 0xF00B1321},
                new float[] {0, 0.23f, 0.41f, sw / (float) w, 0.76f, 1}, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, paint);
        paint.setShader(new LinearGradient(0, 0, 0, h,
                new int[] {navy, navy, 0x000B1321, 0x000B1321, 0xEA0B1321, navy},
                new float[] {0, 0.18f, 0.41f, 0.50f, 0.73f, 1}, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, paint);
        return framed;
    }
}
