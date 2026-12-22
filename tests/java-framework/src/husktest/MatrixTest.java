// SPDX-License-Identifier: GPL-2.0-or-later
package husktest;

import static husktest.Assert.eq;
import static husktest.Assert.yes;

import android.graphics.Matrix;

public class MatrixTest {
    private static float[] map(Matrix m, float x, float y) { float[] p = { x, y }; m.mapPoints(p); return p; }
    private static void near(float expected, float actual, String what) {
        if (Math.abs(expected - actual) > 1e-4f) throw new AssertionError(what + ": expected " + expected + ", got " + actual);
    }
    public void testTranslateThenScale() {
        Matrix m = new Matrix();
        m.setTranslate(10, 20);
        m.postScale(2, 3);
        float[] p = map(m, 1, 1);
        near(22, p[0], "x");
        near(63, p[1], "y");
    }
    public void testPreAppliesFirst() {
        Matrix m = new Matrix();
        m.setTranslate(10, 20);
        m.preScale(2, 3);
        float[] p = map(m, 1, 1);
        near(12, p[0], "x");
        near(23, p[1], "y");
    }
    public void testRotateAroundAPoint() {
        Matrix m = new Matrix();
        m.setRotate(90, 50, 50);
        float[] p = map(m, 100, 50);
        near(50, p[0], "x");
        near(100, p[1], "y");
    }
    public void testInvert() {
        Matrix m = new Matrix();
        m.setScale(2, 4);
        m.postTranslate(5, 6);
        Matrix inv = new Matrix();
        yes(m.invert(inv), "invertible");
        float[] p = map(inv, 7, 10);
        near(1, p[0], "x");
        near(1, p[1], "y");
        Matrix zero = new Matrix();
        zero.setScale(0, 1);
        yes(!zero.invert(new Matrix()), "a flat matrix is not invertible");
    }
    public void testIdentity() {
        yes(new Matrix().isIdentity(), "new matrix");
        Matrix m = new Matrix(); m.setTranslate(1, 0);
        yes(!m.isIdentity(), "translated");
        m.reset();
        yes(m.isIdentity(), "reset");
    }
}
