package com.arzaroth.lumen;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class QuadsTest {
    private static final short[] INDICES = {0, 1, 2, 0, 2, 3, 4, 5, 6, 4, 6, 7};

    @After
    public void reset() {
        Quads.always = false;
    }

    private static float[] square(float x, float y, float size) {
        return new float[] {x, y, x + size, y, x + size, y + size, x, y + size};
    }

    private static float[] two() {
        float[] v = new float[16];
        System.arraycopy(square(4, 4, 16), 0, v, 0, 8);
        System.arraycopy(square(44, 44, 16), 0, v, 8, 8);
        return v;
    }

    private static int[] colours(int a, int b) {
        return new int[] {a, a, a, a, b, b, b, b};
    }

    private static Bitmap render(Quads quads, float[] texs) {
        Bitmap b = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888);
        b.eraseColor(Color.BLACK);
        quads.draw(new Canvas(b), 2, two(), texs, colours(Color.RED, Color.BLUE), INDICES, new Paint());
        return b;
    }

    private static Bitmap whiteSprite() {
        Bitmap s = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888);
        s.eraseColor(Color.WHITE);
        return s;
    }

    @Test
    public void eachQuadIsItsOwnCellAndTheJoinsHaveNoArea() {
        Quads quads = new Quads(null);
        quads.fill(0, 2, 2, two(), colours(Color.RED, Color.BLUE));
        int row = 8;
        float[] top = new float[row * 2], bottom = new float[row * 2];
        System.arraycopy(quads.meshV, 0, top, 0, row * 2);
        System.arraycopy(quads.meshV, row * 2, bottom, 0, row * 2);
        assertArrayEquals(new float[] {4, 4, 4, 4, 20, 4, 20, 4, 44, 44, 44, 44, 60, 44, 60, 44}, top, 0f);
        assertArrayEquals(new float[] {4, 4, 4, 20, 20, 20, 20, 4, 44, 44, 44, 60, 60, 60, 60, 44}, bottom, 0f);
        assertEquals(Color.RED, quads.meshC[1]);
        assertEquals(Color.BLUE, quads.meshC[row + 6]);
        assertEquals(0, quads.meshC[0]);
    }

    @Test
    public void unusedSlotsCollapseOnTheLastQuad() {
        Quads quads = new Quads(whiteSprite());
        quads.fill(0, 1, Quads.SPRITES, square(4, 4, 16), new int[] {Color.RED, Color.RED, Color.RED, Color.RED});
        int row = Quads.SPRITES * 4;
        for (int col = 4; col < row; col++) {
            assertEquals(20f, quads.meshV[col * 2], 0f);
            assertEquals(4f, quads.meshV[(row + col) * 2 + 1], 0f);
            assertEquals(0, quads.meshC[row + col]);
        }
    }

    @Test
    public void colourQuadsDrawTheSameAsMeshesAndAsVertices() {
        Bitmap vertices = render(new Quads(null), null);
        Quads.always = true;
        Bitmap mesh = render(new Quads(null), null);
        for (Bitmap b : new Bitmap[] {vertices, mesh}) {
            assertEquals(Color.RED, b.getPixel(12, 12));
            assertEquals(Color.BLUE, b.getPixel(52, 52));
            assertEquals(Color.BLACK, b.getPixel(32, 32));
            assertEquals(Color.BLACK, b.getPixel(52, 12));
        }
    }

    @Test
    public void spriteQuadsSampleTheSprite() {
        Quads.always = true;
        float[] texs = new float[16];
        for (int t = 0; t < 16; t += 8) {
            texs[t + 2] = 32;
            texs[t + 4] = 32;
            texs[t + 5] = 32;
            texs[t + 7] = 32;
        }
        Quads quads = new Quads(whiteSprite());
        Bitmap b = render(quads, texs);
        assertEquals(Color.RED, b.getPixel(12, 12));
        assertEquals(Color.BLUE, b.getPixel(52, 52));
        assertEquals(Color.BLACK, b.getPixel(32, 32));
        render(quads, texs);
    }

    @Test
    public void runsLongerThanAMeshSplit() {
        Quads.always = true;
        int q = Quads.SPRITES + 1;
        float[] v = new float[q * 8];
        int[] c = new int[q * 4];
        for (int i = 0; i < q; i++) {
            System.arraycopy(square(i * 2 % 60, i * 2 / 60 * 2, 1), 0, v, i * 8, 8);
            for (int k = 0; k < 4; k++) c[i * 4 + k] = Color.GREEN;
        }
        Bitmap b = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888);
        new Quads(whiteSprite()).draw(new Canvas(b), q, v, null, c, null, new Paint());
        new Quads(null).draw(new Canvas(b), 0, v, null, c, null, new Paint());
        assertEquals(Color.GREEN, b.getPixel(0, 0) | 0xFF000000);
    }
}
