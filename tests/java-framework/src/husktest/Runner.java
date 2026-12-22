// SPDX-License-Identifier: GPL-2.0-or-later
package husktest;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.Comparator;

/** Runs every public void test*() method of the classes named, each on a new instance; exits 1 if any fails. */
public final class Runner {
    public static void main(String[] classes) throws Exception {
        int run = 0, failed = 0;
        for (String name : classes) {
            Class<?> c = Class.forName(name);
            Method[] ms = c.getMethods();
            Arrays.sort(ms, Comparator.comparing(Method::getName));
            for (Method m : ms) {
                if (!m.getName().startsWith("test") || m.getParameterCount() != 0 || Modifier.isStatic(m.getModifiers())) continue;
                run++;
                String id = c.getSimpleName() + "." + m.getName();
                try {
                    m.invoke(c.getDeclaredConstructor().newInstance());
                    System.out.println("ok   " + id);
                } catch (InvocationTargetException e) {
                    failed++;
                    Throwable t = e.getCause();
                    System.out.println("FAIL " + id + ": " + t);
                    if (!(t instanceof AssertionError)) t.printStackTrace(System.out);
                }
            }
        }
        System.out.println(failed == 0 ? "all " + run + " passed" : failed + " of " + run + " FAILED");
        System.exit(failed == 0 && run > 0 ? 0 : 1);
    }
}
