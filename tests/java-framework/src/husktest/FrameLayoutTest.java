// SPDX-License-Identifier: GPL-2.0-or-later
package husktest;

import static husktest.Assert.eq;
import static husktest.Views.*;

import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;

public class FrameLayoutTest {
    public void testWrapsItsLargestChild() {
        FrameLayout f = new FrameLayout(CONTEXT);
        f.addView(sized(300, 40), new FrameLayout.LayoutParams(-2, -2));
        f.addView(sized(120, 90), new FrameLayout.LayoutParams(-2, -2));
        f.measure(atMost(828), atMost(1792));
        eq(300, f.getMeasuredWidth(), "width");
        eq(90, f.getMeasuredHeight(), "height");
    }
    public void testBottomGravityPutsAChildAtTheBottom() {
        FrameLayout f = new FrameLayout(CONTEXT);
        View c = sized(828, 400);
        f.addView(c, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
        f.measure(exactly(828), exactly(1792));
        f.layout(0, 0, 828, 1792);
        eq(1392, c.getTop(), "top");
        eq(1792, c.getBottom(), "bottom");
    }
    public void testMatchParentFillsAnExactFrame() {
        FrameLayout f = new FrameLayout(CONTEXT);
        View c = sized(10, 10);
        f.addView(c, new FrameLayout.LayoutParams(-1, -1));
        f.measure(exactly(828), exactly(1792));
        eq(828, c.getMeasuredWidth(), "width");
        eq(1792, c.getMeasuredHeight(), "height");
    }
}
