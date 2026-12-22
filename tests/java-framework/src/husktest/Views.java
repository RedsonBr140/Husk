// SPDX-License-Identifier: GPL-2.0-or-later
package husktest;

import android.content.Context;
import android.content.ContextWrapper;
import android.view.View;

/** Views of known sizes for layout tests: they need no resources or theme. */
public final class Views {
    private Views() {}
    public static final Context CONTEXT = new ContextWrapper(null);

    public static int exactly(int size) { return View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY); }
    public static int atMost(int size) { return View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.AT_MOST); }
    public static int unspecified() { return View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED); }

    /** Wants w x h, and takes what the spec allows of it (View.resolveSize). */
    public static View sized(int w, int h) {
        return new View(CONTEXT) {
            @Override protected void onMeasure(int ws, int hs) { setMeasuredDimension(resolveSize(w, ws), resolveSize(h, hs)); }
        };
    }
    /** Takes all the spec offers, as a SlidingUpPanelLayout does (it requires EXACTLY specs). */
    public static View filling() {
        return new View(CONTEXT) {
            @Override protected void onMeasure(int ws, int hs) { setMeasuredDimension(MeasureSpec.getSize(ws), MeasureSpec.getSize(hs)); }
        };
    }
}
