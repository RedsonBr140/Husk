// SPDX-License-Identifier: GPL-2.0-or-later
package husktest;

import static husktest.Assert.eq;
import static husktest.Assert.no;
import static husktest.Assert.yes;

import android.text.TextUtils;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class TextUtilsTest {
    public void testIsEmpty() {
        yes(TextUtils.isEmpty(null), "null");
        yes(TextUtils.isEmpty(""), "empty");
        no(TextUtils.isEmpty(" "), "a space");
    }
    public void testSplitKeepsEmptyPieces() {
        eq(Arrays.asList("a", "b", "", "c", ""), Arrays.asList(TextUtils.split("a,b,,c,", ",")), "pieces");
        eq(0, TextUtils.split("", ",").length, "nothing to split");
    }
    public void testJoin() {
        eq("a, b, c", TextUtils.join(", ", Arrays.asList("a", "b", "c")), "list");
        eq("1-2", TextUtils.join("-", new Object[] { 1, 2 }), "array");
        eq("", TextUtils.join(",", new ArrayList<String>()), "none");
    }
    public void testEquals() {
        yes(TextUtils.equals(null, null), "both null");
        no(TextUtils.equals("a", null), "one null");
        yes(TextUtils.equals("ab", new StringBuilder("ab")), "different CharSequences");
    }
    public void testHtmlEncode() {
        eq("&lt;a href=&quot;x&quot;&gt;&amp;&#39;", TextUtils.htmlEncode("<a href=\"x\">&'"), "encoded");
    }
    public void testSmallHelpers() {
        yes(TextUtils.isDigitsOnly("0123"), "digits");
        no(TextUtils.isDigitsOnly("12a"), "not digits");
        eq(2, TextUtils.getTrimmedLength("  ab \n"), "trimmed length");
        eq("x and y", TextUtils.expandTemplate("^1 and ^2", "x", "y").toString(), "template");
        eq(3, TextUtils.indexOf("abcd", 'd'), "indexOf");
    }
    public void testSimpleStringSplitter() {
        TextUtils.SimpleStringSplitter s = new TextUtils.SimpleStringSplitter(':');
        s.setString("a:b:c");
        List<String> out = new ArrayList<>();
        for (String p : s) out.add(p);
        eq(Arrays.asList("a", "b", "c"), out, "pieces");
    }
}
