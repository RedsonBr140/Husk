// SPDX-License-Identifier: GPL-2.0-or-later
package husktest;

import static husktest.Assert.eq;
import static husktest.Assert.no;
import static husktest.Assert.yes;

import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;
import android.os.Parcel;
import java.util.ArrayList;
import java.util.Arrays;

public class BundleIntentParcelTest {
    public void testBundleTypesAndDefaults() {
        Bundle b = new Bundle();
        b.putString("s", "x"); b.putInt("i", 7); b.putBoolean("z", true); b.putLong("l", 1L << 40);
        b.putStringArrayList("list", new ArrayList<>(Arrays.asList("a", "b")));
        eq("x", b.getString("s"), "string");
        eq(7, b.getInt("i"), "int");
        eq(5, b.getInt("missing", 5), "int default");
        eq(0, b.getInt("s"), "wrong type gives the default");
        yes(b.getBoolean("z"), "boolean");
        eq(1L << 40, b.getLong("l"), "long");
        eq(Arrays.asList("a", "b"), b.getStringArrayList("list"), "string list");
        eq("d", b.getString("missing", "d"), "string default");
        yes(b.containsKey("i"), "containsKey");
        b.remove("i");
        no(b.containsKey("i"), "removed");
        eq(4, b.size(), "size");
    }
    public void testBundleCopyIsSeparate() {
        Bundle a = new Bundle(); a.putString("k", "1");
        Bundle c = new Bundle(a); c.putString("k", "2");
        eq("1", a.getString("k"), "original");
    }
    public void testIntentExtrasAndComponent() {
        Intent i = new Intent("com.example.ACTION");
        i.putExtra("n", 3).putExtra("s", "v").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        i.setClassName("com.example", "com.example.Main");
        eq("com.example.ACTION", i.getAction(), "action");
        eq(3, i.getIntExtra("n", 0), "int extra");
        eq(9, i.getIntExtra("none", 9), "int default");
        eq("v", i.getStringExtra("s"), "string extra");
        yes(i.hasExtra("s"), "hasExtra");
        yes((i.getFlags() & Intent.FLAG_ACTIVITY_NEW_TASK) != 0, "flag");
        eq(new ComponentName("com.example", "com.example.Main"), i.getComponent(), "component");
        eq("v", i.getExtras().getString("s"), "extras bundle");
    }
    public void testParcelRoundTrip() {
        Parcel p = Parcel.obtain();
        p.writeInt(-5); p.writeLong(Long.MIN_VALUE); p.writeString("h\u00e9llo"); p.writeString(null); p.writeFloat(1.5f);
        p.writeDouble(Math.PI); p.writeBoolean(true);
        p.setDataPosition(0);
        eq(-5, p.readInt(), "int");
        eq(Long.MIN_VALUE, p.readLong(), "long");
        eq("h\u00e9llo", p.readString(), "string");
        eq(null, p.readString(), "null string");
        eq(1.5f, p.readFloat(), "float");
        eq(Math.PI, p.readDouble(), "double");
        yes(p.readBoolean(), "boolean");
        eq(0, p.dataAvail(), "all read");
        p.recycle();
    }
    public void testBundleThroughAParcel() {
        Bundle b = new Bundle(); b.putString("k", "v"); b.putInt("n", 42);
        Parcel p = Parcel.obtain();
        p.writeBundle(b);
        p.setDataPosition(0);
        Bundle r = p.readBundle();
        eq("v", r.getString("k"), "string");
        eq(42, r.getInt("n"), "int");
    }
}
