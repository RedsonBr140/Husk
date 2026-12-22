// SPDX-License-Identifier: GPL-2.0-or-later
package husktest;

import static husktest.Assert.eq;
import static husktest.Views.*;

import android.view.View;
import android.widget.LinearLayout;
import android.widget.LinearLayout.LayoutParams;

/** LinearLayout's measuring, against what Android does for apps that target API 24 or later. */
public class LinearLayoutTest {
    private static LinearLayout layout(int orientation, View... children) {
        LinearLayout l = new LinearLayout(CONTEXT);
        l.setOrientation(orientation);
        for (View c : children) l.addView(c, (LayoutParams) c.getLayoutParams());
        return l;
    }
    private static View with(View v, int w, int h, float weight) { v.setLayoutParams(new LayoutParams(w, h, weight)); return v; }

    /** A dialog's window that wraps its content: the weighted content gets the space once, not its size plus the space again
     *  (ZArchiver's file menu was laid out at twice the screen's height, below its bottom edge). */
    public void testWeightedChildInWrappingLayoutGetsOnlyItsShare() {
        View sheet = with(filling(), -1, 0, 1);
        LinearLayout l = layout(LinearLayout.VERTICAL, sheet);
        l.measure(exactly(828), atMost(1792));
        eq(1792, sheet.getMeasuredHeight(), "child height");
        eq(1792, l.getMeasuredHeight(), "layout height");
    }
    public void testWeightedChildInWrappingLayoutKeepsItsOwnSize() {
        View c = with(sized(100, 300), -1, 0, 1);
        LinearLayout l = layout(LinearLayout.VERTICAL, c);
        l.measure(exactly(828), atMost(1792));
        eq(300, c.getMeasuredHeight(), "child height");
        eq(300, l.getMeasuredHeight(), "layout height");
    }
    public void testWeightedChildInWrappingLayoutHorizontal() {
        View c = with(filling(), 0, -1, 1);
        LinearLayout l = layout(LinearLayout.HORIZONTAL, c);
        l.measure(atMost(828), exactly(400));
        eq(828, c.getMeasuredWidth(), "child width");
        eq(828, l.getMeasuredWidth(), "layout width");
    }
    public void testWeightsSplitAnExactHeight() {
        View a = with(sized(10, 10), -1, 0, 1), b = with(sized(10, 10), -1, 0, 3);
        LinearLayout l = layout(LinearLayout.VERTICAL, a, b);
        l.measure(exactly(100), exactly(1000));
        eq(250, a.getMeasuredHeight(), "first");
        eq(750, b.getMeasuredHeight(), "second");
        l.layout(0, 0, 100, 1000);
        eq(250, b.getTop(), "second's top");
    }
    public void testWeightedChildTakesWhatAFixedOneLeaves() {
        View fixed = with(sized(10, 10), -1, 200, 0), rest = with(sized(10, 10), -1, 0, 1);
        LinearLayout l = layout(LinearLayout.VERTICAL, fixed, rest);
        l.measure(exactly(100), exactly(1000));
        eq(200, fixed.getMeasuredHeight(), "fixed");
        eq(800, rest.getMeasuredHeight(), "weighted");
        l.layout(0, 0, 100, 1000);
        eq(200, rest.getTop(), "weighted's top");
    }
    public void testWeightSumLeavesSpaceOver() {
        View half = with(sized(10, 10), 0, -1, 1);
        LinearLayout l = layout(LinearLayout.HORIZONTAL, half);
        l.setWeightSum(2);
        l.measure(exactly(1000), exactly(100));
        eq(500, half.getMeasuredWidth(), "half");
    }
    public void testWrapContentChildrenStack() {
        View a = with(sized(50, 120), -2, -2, 0), b = with(sized(80, 30), -2, -2, 0);
        LinearLayout l = layout(LinearLayout.VERTICAL, a, b);
        l.measure(atMost(828), atMost(1792));
        eq(150, l.getMeasuredHeight(), "height");
        eq(80, l.getMeasuredWidth(), "width");
        l.layout(0, 0, 80, 150);
        eq(120, b.getTop(), "second's top");
    }
}
