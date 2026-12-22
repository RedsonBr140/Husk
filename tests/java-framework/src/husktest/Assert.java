// SPDX-License-Identifier: GPL-2.0-or-later
package husktest;

import java.util.Objects;

public final class Assert {
    private Assert() {}
    public static void eq(Object expected, Object actual, String what) {
        if (!Objects.equals(expected, actual)) throw new AssertionError(what + ": expected " + expected + ", got " + actual);
    }
    public static void yes(boolean cond, String what) { if (!cond) throw new AssertionError(what); }
    public static void no(boolean cond, String what) { if (cond) throw new AssertionError(what); }
}
