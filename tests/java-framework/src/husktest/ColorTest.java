// SPDX-License-Identifier: GPL-2.0-or-later
package husktest;

import static husktest.Assert.eq;
import static husktest.Assert.yes;

import android.graphics.Color;

public class ColorTest {
    public void testParseColor() {
        eq(Color.RED, Color.parseColor("#FF0000"), "#RRGGBB");
        eq(0x80FF0000, Color.parseColor("#80ff0000"), "#AARRGGBB");
        eq(Color.BLUE, Color.parseColor("blue"), "name");
        eq(0xFF008080, Color.parseColor("teal"), "teal");
        eq(Color.LTGRAY, Color.parseColor("lightgrey"), "lightgrey");
    }
    public void testParseColorRejectsBadInput() {
        for (String bad : new String[] { "#f00", "FF0000", "#GG0000", "notacolor" }) {
            try { Color.parseColor(bad); throw new AssertionError(bad + " parsed"); } catch (IllegalArgumentException expected) {}
        }
    }
    public void testComponents() {
        int c = Color.argb(0x12, 0x34, 0x56, 0x78);
        eq(0x12345678, c, "argb");
        eq(0x12, Color.alpha(c), "alpha");
        eq(0x34, Color.red(c), "red");
        eq(0x56, Color.green(c), "green");
        eq(0x78, Color.blue(c), "blue");
        eq(0xFF345678, Color.rgb(0x34, 0x56, 0x78), "rgb");
    }
    public void testHsv() {
        float[] hsv = new float[3];
        Color.colorToHSV(Color.RED, hsv);
        yes(hsv[0] == 0 && hsv[1] == 1 && hsv[2] == 1, "red is 0,1,1");
        eq(Color.GREEN, Color.HSVToColor(new float[] { 120, 1, 1 }), "120 degrees is green");
        eq(0x80FFFF00, Color.HSVToColor(0x80, new float[] { 60, 1, 1 }), "with alpha");
    }
    public void testPackRoundTrip() { eq(0xFF123456, Color.toArgb(Color.pack(0xFF123456)), "pack"); }
}
