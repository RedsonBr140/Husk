// SPDX-License-Identifier: GPL-2.0-or-later
package husktest;

import static husktest.Assert.eq;
import static husktest.Assert.yes;

import android.os.ServiceManager;
import java.lang.reflect.Method;

/** Apps look android.os.ServiceManager up by reflection (ZArchiver did at start and crashed without it): it is there, with nothing in it. */
public class ServiceManagerTest {
    public void testFoundByReflectionAndEmpty() throws Exception {
        Method get = Class.forName("android.os.ServiceManager").getMethod("getService", String.class);
        eq(null, get.invoke(null, "package"), "getService");
        eq(0, ServiceManager.listServices().length, "listServices");
    }
    public void testGetServiceOrThrowThrows() {
        try { ServiceManager.getServiceOrThrow("window"); } catch (ServiceManager.ServiceNotFoundException e) { return; }
        yes(false, "no ServiceNotFoundException");
    }
}
