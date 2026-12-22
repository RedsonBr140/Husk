// SPDX-License-Identifier: GPL-2.0-or-later
package husktest;

import static husktest.Assert.eq;
import static husktest.Assert.yes;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** org.json as Android ships it: games read their settings and saves with it. */
public class JsonTest {
    public void testParseNested() throws Exception {
        JSONObject o = new JSONObject("{\"a\":1,\"b\":{\"c\":[true,\"x\",2.5,null]},\"s\":\"q\\\"\\u00e9\"}");
        eq(1, o.getInt("a"), "int");
        JSONArray arr = o.getJSONObject("b").getJSONArray("c");
        eq(4, arr.length(), "array length");
        yes(arr.getBoolean(0), "boolean");
        eq("x", arr.getString(1), "string");
        eq(2.5, arr.getDouble(2), "double");
        yes(arr.isNull(3), "null");
        eq("q\"\u00e9", o.getString("s"), "escapes");
    }
    public void testCoercion() throws Exception {
        JSONObject o = new JSONObject("{\"n\":\"5\",\"d\":3.9,\"t\":\"true\"}");
        eq(5, o.getInt("n"), "a number in a string");
        eq(3, o.getInt("d"), "a double, as an int");
        yes(o.getBoolean("t"), "a boolean in a string");
        eq("3.9", o.getString("d"), "a number, as a string");
    }
    public void testOptDefaults() {
        JSONObject o = new JSONObject();
        eq(0, o.optInt("x"), "optInt");
        eq(7, o.optInt("x", 7), "optInt with a default");
        eq("", o.optString("x"), "optString");
        eq(null, o.optJSONObject("x"), "optJSONObject");
    }
    public void testMissingKeyThrows() {
        try { new JSONObject().getString("x"); throw new AssertionError("no JSONException"); } catch (JSONException expected) {}
    }
    public void testBadJsonThrows() {
        try { new JSONObject("{\"a\":"); throw new AssertionError("no JSONException"); } catch (JSONException expected) {}
    }
    public void testWriteAndReadBack() throws Exception {
        JSONObject o = new JSONObject();
        o.put("name", "a/b \"c\"").put("n", 3).put("list", new JSONArray().put(1).put("two"));
        JSONObject r = new JSONObject(o.toString());
        eq("a/b \"c\"", r.getString("name"), "string");
        eq(3, r.getInt("n"), "int");
        eq("two", r.getJSONArray("list").getString(1), "array");
        eq("\"a\\/b\"", JSONObject.quote("a/b"), "quote escapes /");
    }
}
