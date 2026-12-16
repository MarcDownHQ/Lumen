package com.arzaroth.lumen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class SquaresTest {
    @After
    public void reset() {
        Squares.always = false;
    }

    private static Bitmap render(Squares squares, Paint paint, int background) {
        Bitmap b = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888);
        b.eraseColor(background);
        squares.draw(new Canvas(b), paint);
        return b;
    }

    @Test
    public void onlyTheRendererBeforeAndroid9TakesPoints() {
        assertFalse(Squares.pointed());
        Squares.always = true;
        assertTrue(Squares.pointed());
    }

    @Test
    @Config(sdk = 26)
    public void android8TakesPoints() {
        assertTrue(Squares.pointed());
    }

    @Test
    public void squaresOfAColourAndSizeGoOutTogether() {
        Squares squares = new Squares();
        render(squares, new Paint(), Color.BLACK);
        squares.add(12, 12, 4, Color.RED, 255);
        squares.add(52, 52, 4, Color.BLUE, 255);
        squares.add(12, 52, 4, Color.RED, 255);
        squares.add(40, 16, 8, Color.RED, 255);
        assertEquals(4, squares.count());
        assertEquals(3, squares.groups());
        Bitmap b = render(squares, new Paint(), Color.BLACK);
        assertEquals(Color.RED, b.getPixel(12, 12));
        assertEquals(Color.RED, b.getPixel(9, 14));
        assertEquals(Color.RED, b.getPixel(12, 52));
        assertEquals(Color.RED, b.getPixel(34, 10));
        assertEquals(Color.RED, b.getPixel(46, 22));
        assertEquals(Color.BLUE, b.getPixel(52, 52));
        assertEquals(Color.BLACK, b.getPixel(20, 12));
        assertEquals(Color.BLACK, b.getPixel(52, 12));
        assertEquals(Color.BLACK, b.getPixel(32, 40));

        squares.clear();
        assertEquals(0, squares.count());
        assertEquals(Color.BLACK, render(squares, new Paint(), Color.BLACK).getPixel(12, 12));
    }

    @Test
    public void alphaComesInEightSteps() {
        Squares squares = new Squares();
        squares.add(12, 12, 4, Color.WHITE, 10);
        assertEquals(0, squares.count());
        squares.add(12, 12, 4, Color.WHITE, 100);
        squares.add(40, 12, 4, Color.WHITE, 90);
        squares.add(12, 40, 4, Color.WHITE, 250);
        assertEquals(2, squares.groups());
        Bitmap b = render(squares, new Paint(), Color.BLACK);
        assertEquals(96, Color.red(b.getPixel(12, 12)), 1);
        assertEquals(96, Color.red(b.getPixel(40, 12)), 1);
        assertEquals(Color.WHITE, b.getPixel(12, 40));
    }

    @Test
    public void overlappingSquaresKeepTheirOrderWhicheverCameFirst() {
        Squares one = new Squares(), other = new Squares();
        one.add(20, 20, 8, Color.RED, 255);
        one.add(26, 26, 8, Color.GREEN, 255);
        other.add(26, 26, 8, Color.GREEN, 255);
        other.add(20, 20, 8, Color.RED, 255);
        int first = render(one, new Paint(), Color.BLACK).getPixel(23, 23);
        assertEquals(first, render(other, new Paint(), Color.BLACK).getPixel(23, 23));
        assertEquals(first, render(other, new Paint(), Color.BLACK).getPixel(23, 23));
    }

    @Test
    public void pointsTakeThePaintsBlending() {
        Squares squares = new Squares();
        squares.add(12, 12, 4, Color.RED, 255);
        Paint add = new Paint(Paint.ANTI_ALIAS_FLAG);
        add.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.ADD));
        assertEquals(Color.MAGENTA, render(squares, add, Color.BLUE).getPixel(12, 12));
    }

    @Test
    public void manySquaresAndColoursGrowTheTables() {
        Squares squares = new Squares();
        for (int round = 0; round < 2; round++) {
            squares.clear();
            for (int i = 0; i < 1500; i++) {
                int colour = 0xFF000000 | (i % 300) * 0x030201;
                squares.add(2.5f + i % 60, 2.5f + i / 60 * 2, 0.5f, colour, 255);
            }
            assertEquals(1500, squares.count());
            assertEquals(300, squares.groups());
            Bitmap b = render(squares, new Paint(), Color.BLACK);
            assertEquals(0xFF000000 | 5 * 0x030201, b.getPixel(7, 2));
            assertEquals(0xFF000000 | 299 * 0x030201, b.getPixel(2 + 1499 % 60, 2 + 1499 / 60 * 2));
        }
    }
}
