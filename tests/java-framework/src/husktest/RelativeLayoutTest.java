// SPDX-License-Identifier: GPL-2.0-or-later
package husktest;

import static husktest.Assert.eq;
import static husktest.Views.*;

import android.view.View;
import android.widget.RelativeLayout;
import android.widget.RelativeLayout.LayoutParams;

public class RelativeLayoutTest {
    private static RelativeLayout laidOut(View... children) {
        RelativeLayout r = new RelativeLayout(CONTEXT);
        for (View c : children) r.addView(c);
        r.measure(exactly(828), exactly(1792));
        r.layout(0, 0, 828, 1792);
        return r;
    }
    private static View child(int id, int w, int h, int... rules) {
        View v = sized(w, h);
        v.setId(id);
        LayoutParams lp = new LayoutParams(-2, -2);
        for (int i = 0; i < rules.length; i += 2) lp.addRule(rules[i], rules[i + 1]);
        v.setLayoutParams(lp);
        return v;
    }
    public void testAlignParentBottomAndRight() {
        View v = child(1, 100, 50, RelativeLayout.ALIGN_PARENT_BOTTOM, RelativeLayout.TRUE, RelativeLayout.ALIGN_PARENT_RIGHT, RelativeLayout.TRUE);
        laidOut(v);
        eq(1742, v.getTop(), "top");
        eq(728, v.getLeft(), "left");
    }
    public void testCenterInParent() {
        View v = child(1, 100, 50, RelativeLayout.CENTER_IN_PARENT, RelativeLayout.TRUE);
        laidOut(v);
        eq(364, v.getLeft(), "left");
        eq(871, v.getTop(), "top");
    }
    public void testBelowAndRightOf() {
        View a = child(1, 200, 96);
        View b = child(2, 100, 40, RelativeLayout.BELOW, 1);
        View c = child(3, 50, 40, RelativeLayout.RIGHT_OF, 1);
        laidOut(a, b, c);
        eq(96, b.getTop(), "below");
        eq(200, c.getLeft(), "right of");
    }
}
