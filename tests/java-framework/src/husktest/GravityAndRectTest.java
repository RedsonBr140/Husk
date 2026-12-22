// SPDX-License-Identifier: GPL-2.0-or-later
package husktest;

import static husktest.Assert.eq;
import static husktest.Assert.no;
import static husktest.Assert.yes;

import android.graphics.Rect;
import android.view.Gravity;

public class GravityAndRectTest {
    private static Rect apply(int g, int w, int h) { Rect out = new Rect(); Gravity.apply(g, w, h, new Rect(0, 0, 300, 200), out); return out; }
    public void testApply() {
        eq(new Rect(100, 75, 200, 125).toShortString(), apply(Gravity.CENTER, 100, 50).toShortString(), "center");
        eq(new Rect(200, 150, 300, 200).toShortString(), apply(Gravity.BOTTOM | Gravity.RIGHT, 100, 50).toShortString(), "bottom right");
        eq(new Rect(0, 0, 300, 50).toShortString(), apply(Gravity.FILL_HORIZONTAL | Gravity.TOP, 100, 50).toShortString(), "fill horizontal");
        eq(new Rect(100, 150, 200, 200).toShortString(), apply(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL, 100, 50).toShortString(), "a bottom sheet");
    }
    public void testRect() {
        Rect r = new Rect(10, 10, 50, 40);
        eq(40, r.width(), "width");
        eq(30, r.height(), "height");
        yes(r.contains(10, 10), "top left is in");
        no(r.contains(50, 40), "bottom right is out");
        Rect i = new Rect(r);
        yes(i.intersect(30, 0, 100, 20), "intersects");
        eq(new Rect(30, 10, 50, 20), i, "intersection");
        no(new Rect(r).intersect(60, 60, 70, 70), "apart");
        Rect u = new Rect(r);
        u.union(0, 0, 5, 5);
        eq(new Rect(0, 0, 50, 40), u, "union");
        r.offsetTo(0, 0);
        eq(new Rect(0, 0, 40, 30), r, "offsetTo");
        yes(new Rect(5, 5, 5, 10).isEmpty(), "no width is empty");
    }
}
