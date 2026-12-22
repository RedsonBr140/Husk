// SPDX-License-Identifier: GPL-2.0-or-later
package husktest;

import static husktest.Assert.eq;
import static husktest.Assert.no;
import static husktest.Assert.yes;

import android.net.Uri;
import java.io.File;
import java.util.Arrays;

/** android.net.Uri, as Android parses, decodes and builds them. */
public class UriTest {
    public void testHierarchicalParts() {
        Uri u = Uri.parse("https://user@example.com:8080/a/b%20c?x=1&y=2&x=3#frag");
        eq("https", u.getScheme(), "scheme");
        eq("user", u.getUserInfo(), "user info");
        eq("example.com", u.getHost(), "host");
        eq(8080, u.getPort(), "port");
        eq("user@example.com:8080", u.getAuthority(), "authority");
        eq("/a/b c", u.getPath(), "path");
        eq("/a/b%20c", u.getEncodedPath(), "encoded path");
        eq(Arrays.asList("a", "b c"), u.getPathSegments(), "segments");
        eq("b c", u.getLastPathSegment(), "last segment");
        eq("x=1&y=2&x=3", u.getQuery(), "query");
        eq("frag", u.getFragment(), "fragment");
        yes(u.isHierarchical() && u.isAbsolute(), "hierarchical and absolute");
    }
    public void testQueryParameters() {
        Uri u = Uri.parse("app://host/p?x=1&y=a+b%26c&x=3&flag=true&empty=");
        eq("1", u.getQueryParameter("x"), "first x");
        eq(Arrays.asList("1", "3"), u.getQueryParameters("x"), "all x");
        eq("a b&c", u.getQueryParameter("y"), "plus and escape decoded");
        eq("", u.getQueryParameter("empty"), "empty value");
        eq(null, u.getQueryParameter("missing"), "missing");
        yes(u.getBooleanQueryParameter("flag", false), "flag");
        eq(4, u.getQueryParameterNames().size(), "names");
    }
    public void testNoPortIsMinusOne() { eq(-1, Uri.parse("http://example.com/").getPort(), "port"); }
    public void testOpaque() {
        Uri u = Uri.parse("mailto:someone@example.com");
        yes(u.isOpaque(), "opaque");
        eq("mailto", u.getScheme(), "scheme");
        eq("someone@example.com", u.getSchemeSpecificPart(), "scheme-specific part");
        eq(null, u.getPath(), "path");
    }
    public void testRelative() {
        Uri u = Uri.parse("a/b");
        yes(u.isRelative(), "relative");
        eq(null, u.getScheme(), "scheme");
        eq("a/b", u.getPath(), "path");
    }
    public void testBuilderEncodes() {
        Uri u = new Uri.Builder().scheme("content").authority("com.example.provider")
                .appendPath("files").appendPath("a b").appendQueryParameter("k", "v w&z").build();
        eq("content://com.example.provider/files/a%20b?k=v%20w%26z", u.toString(), "built");
        eq("v w&z", u.getQueryParameter("k"), "read back");
    }
    public void testEncodeAndDecode() {
        eq("a%20b%2Fc", Uri.encode("a b/c"), "encode");
        eq("a%20b/c", Uri.encode("a b/c", "/"), "encode, allowing /");
        eq("%C3%A9", Uri.encode("\u00e9"), "UTF-8");
        eq("a b+c", Uri.decode("a%20b+c"), "decode keeps +");
    }
    public void testFromFileAndAppendedPath() {
        if (File.separatorChar == (char) 47) eq("file:///sdcard/x%20y.txt", Uri.fromFile(new File("/sdcard/x y.txt")).toString(), "fromFile");
        eq("content://auth/a/b", Uri.withAppendedPath(Uri.parse("content://auth/a"), "b").toString(), "withAppendedPath");
    }
    public void testNormalizeSchemeAndEquality() {
        eq("http://Example.com/x", Uri.parse("HTTP://Example.com/x").normalizeScheme().toString(), "normalized");
        eq(Uri.parse("a://b/c"), Uri.parse("a://b/c"), "equal");
        no(Uri.parse("a://b/c").equals(Uri.parse("a://b/d")), "not equal");
    }
}
