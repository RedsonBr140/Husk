// SPDX-License-Identifier: GPL-2.0-or-later
package husktest;

import static husktest.Assert.eq;

import android.util.TypedValue;

/** Dimensions as aapt packs them into resources. (DisplayMetrics asks the device for its density, so the conversions to
 *  pixels are not tested here.) */
public class TypedValueTest {
    private static int complex(int mantissa, int radix, int unit) {
        return (mantissa << TypedValue.COMPLEX_MANTISSA_SHIFT) | (radix << TypedValue.COMPLEX_RADIX_SHIFT) | unit;
    }
    public void testComplexToFloat() {
        eq(16f, TypedValue.complexToFloat(complex(16, TypedValue.COMPLEX_RADIX_23p0, TypedValue.COMPLEX_UNIT_DIP)), "16dp");
        eq(0.5f, TypedValue.complexToFloat(complex(1 << 22, TypedValue.COMPLEX_RADIX_0p23, TypedValue.COMPLEX_UNIT_PX)), "0.5px");
        eq(-3f, TypedValue.complexToFloat(complex(-3, TypedValue.COMPLEX_RADIX_23p0, TypedValue.COMPLEX_UNIT_SP)), "negative");
    }
    public void testComplexUnit() {
        TypedValue v = new TypedValue();
        v.data = complex(16, TypedValue.COMPLEX_RADIX_23p0, TypedValue.COMPLEX_UNIT_SP);
        eq(TypedValue.COMPLEX_UNIT_SP, v.getComplexUnit(), "unit");
    }
    public void testFloatAndColorTypes() {
        TypedValue v = new TypedValue();
        v.type = TypedValue.TYPE_FLOAT; v.data = Float.floatToIntBits(1.25f);
        eq(1.25f, v.getFloat(), "float");
        v.type = TypedValue.TYPE_INT_COLOR_ARGB8;
        eq(true, v.isColorType(), "color type");
    }
}
