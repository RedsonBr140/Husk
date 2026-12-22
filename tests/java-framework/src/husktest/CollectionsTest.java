// SPDX-License-Identifier: GPL-2.0-or-later
package husktest;

import static husktest.Assert.eq;
import static husktest.Assert.yes;

import android.util.LruCache;
import android.util.SparseArray;

/** Android's own collections: SparseArray, LruCache. */
public class CollectionsTest {
    public void testSparseArrayKeepsKeysSorted() {
        SparseArray<String> s = new SparseArray<>();
        s.put(30, "c"); s.put(10, "a"); s.put(20, "b"); s.put(10, "A");
        eq(3, s.size(), "size");
        eq(10, s.keyAt(0), "first key");
        eq(30, s.keyAt(2), "last key");
        eq("A", s.get(10), "replaced");
        eq("z", s.get(99, "z"), "default");
        yes(s.indexOfKey(15) < 0, "missing key");
        eq(1, ~s.indexOfKey(15), "where it would go");
        s.delete(20);
        eq(2, s.size(), "after delete");
        eq("c", s.valueAt(1), "shifted");
    }
    public void testLruCacheEvictsLeastRecentlyUsed() {
        LruCache<String, String> c = new LruCache<>(2);
        c.put("a", "1"); c.put("b", "2");
        eq("1", c.get("a"), "a");
        c.put("c", "3");
        eq(null, c.get("b"), "b evicted");
        eq("1", c.get("a"), "a kept");
        eq(1, c.evictionCount(), "evictions");
        eq(1, c.missCount(), "misses");
    }
    public void testLruCacheSizeOfAndCreate() {
        LruCache<String, String> c = new LruCache<String, String>(10) {
            @Override protected int sizeOf(String k, String v) { return v.length(); }
            @Override protected String create(String k) { return k.startsWith("new") ? "made" : null; }
        };
        c.put("a", "12345"); c.put("b", "123456");
        eq(6, c.size(), "a was evicted to fit b");
        eq("made", c.get("new1"), "created");
        eq(1, c.createCount(), "creations");
    }
}
