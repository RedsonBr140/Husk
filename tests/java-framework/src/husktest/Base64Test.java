// SPDX-License-Identifier: GPL-2.0-or-later
package husktest;

import static husktest.Assert.eq;
import static husktest.Assert.yes;

import android.util.Base64;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

public class Base64Test {
    private static byte[] b(String s) { return s.getBytes(StandardCharsets.UTF_8); }
    public void testEncodeFlags() {
        eq("aGVsbG8=\n", Base64.encodeToString(b("hello"), Base64.DEFAULT), "DEFAULT ends with a newline");
        eq("aGVsbG8=", Base64.encodeToString(b("hello"), Base64.NO_WRAP), "NO_WRAP");
        eq("aGVsbG8", Base64.encodeToString(b("hello"), Base64.NO_WRAP | Base64.NO_PADDING), "NO_PADDING");
        eq("+/8=", Base64.encodeToString(new byte[] { (byte) 0xfb, (byte) 0xff }, Base64.NO_WRAP), "standard alphabet");
        eq("-_8=", Base64.encodeToString(new byte[] { (byte) 0xfb, (byte) 0xff }, Base64.NO_WRAP | Base64.URL_SAFE), "URL_SAFE");
        eq("aGVsbG8=\r\n", Base64.encodeToString(b("hello"), Base64.CRLF), "CRLF");
    }
    public void testDefaultWrapsAt76() {
        String s = Base64.encodeToString(new byte[100], Base64.DEFAULT);
        eq(76, s.indexOf('\n'), "first line");
        yes(s.endsWith("\n"), "last newline");
    }
    public void testDecode() {
        eq("hello", new String(Base64.decode("aGVsbG8=", Base64.DEFAULT), StandardCharsets.UTF_8), "padded");
        eq("hello", new String(Base64.decode("aGVsbG8", Base64.DEFAULT), StandardCharsets.UTF_8), "unpadded");
        eq("hello", new String(Base64.decode("aGVs\nbG8=\n", Base64.DEFAULT), StandardCharsets.UTF_8), "with newlines");
        yes(Arrays.equals(new byte[] { (byte) 0xfb, (byte) 0xff }, Base64.decode("-_8=", Base64.URL_SAFE)), "URL_SAFE");
    }
    public void testBadInputThrows() {
        try { Base64.decode("a$b=", Base64.DEFAULT); throw new AssertionError("decoded"); } catch (IllegalArgumentException expected) {}
    }
    public void testRoundTrip() {
        byte[] all = new byte[256];
        for (int i = 0; i < 256; i++) all[i] = (byte) i;
        yes(Arrays.equals(all, Base64.decode(Base64.encode(all, Base64.DEFAULT), Base64.DEFAULT)), "every byte");
    }
}
