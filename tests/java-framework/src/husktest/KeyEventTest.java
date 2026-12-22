// SPDX-License-Identifier: GPL-2.0-or-later
package husktest;

import static husktest.Assert.no;
import static husktest.Assert.yes;

import android.view.KeyEvent;

/** isPrintingKey as Android has it: SDL sends a printing key as text only, so Enter counted as one never reached a game. */
public class KeyEventTest {
    private static boolean printing(int code) { return new KeyEvent(KeyEvent.ACTION_DOWN, code).isPrintingKey(); }

    public void testEnterTabAndSpaceAreNotPrinting() {
        no(printing(KeyEvent.KEYCODE_ENTER), "Enter");
        no(printing(KeyEvent.KEYCODE_TAB), "Tab");
        no(printing(KeyEvent.KEYCODE_SPACE), "Space");
    }
    public void testLettersDigitsAndPunctuationArePrinting() {
        yes(printing(KeyEvent.KEYCODE_A), "A");
        yes(printing(KeyEvent.KEYCODE_Z), "Z");
        yes(printing(KeyEvent.KEYCODE_0), "0");
        yes(printing(KeyEvent.KEYCODE_COMMA), ",");
    }
}
