package husk;

import java.util.HashSet;

/**
 * Debug logging (Settings > Troubleshooting, on by default in dev builds): HUSK_DEBUG in the environment.
 *
 * What it adds to the log is what usually explains an app that misbehaves without an exception: a framework member that is
 * only a placeholder (it returns null, 0 or false where the app expects a real answer), a main thread that stopped
 * answering, a lookup that found nothing. Each kind of thing is said once, with the app's code that asked.
 */
public final class Debug {
    public static final boolean ON = System.getenv("HUSK_DEBUG") != null;
    private static final HashSet<String> sSaid = new HashSet<>();
    private Debug() {}

    /** Once per key: false if it was said before. */
    private static boolean first(String key) {
        synchronized (sSaid) { return sSaid.size() < 4000 && sSaid.add(key); }
    }

    private static final java.util.BitSet sSeen = new java.util.BitSet();
    private static final ThreadLocal<Boolean> sInside = new ThreadLocal<>();
    private static int sStubsSaid;

    /**
     * Called first thing in every generated placeholder member (tools/DebugStubs.java numbers them at build time): the member,
     * and the app code that called it, the first time each is reached. Off, it costs a static read.
     */
    public static void huskDebugStub(int id) {
        if (!ON) return;
        synchronized (sSeen) { if (sSeen.get(id) || sStubsSaid >= 3000) return; sSeen.set(id); sStubsSaid++; }
        if (sInside.get() != null) return;          /* a placeholder reached while saying one */
        sInside.set(Boolean.TRUE);
        try {
            StackTraceElement[] st = new Throwable().getStackTrace();
            if (st.length < 2) return;
            StackTraceElement m = st[1];
            StringBuilder b = new StringBuilder("placeholder ").append(m.getClassName()).append('.').append(m.getMethodName()).append("() answered with a default");
            String caller = callerOutsideFramework(st, 2);
            if (caller != null) b.append(", called from ").append(caller);
            android.util.Log.w("HuskDebug", b.toString());
        } catch (Throwable t) { /* never break the app for a log line */ }
        finally { sInside.remove(); }
    }

    /** A lookup that came back empty (a service, a resource, a class...): what and the app code that asked, once per what. */
    public static void missing(String what) {
        if (!ON) return;
        try {
            if (!first("missing " + what)) return;
            String caller = callerOutsideFramework(new Throwable().getStackTrace(), 2);
            android.util.Log.w("HuskDebug", "not found: " + what + (caller != null ? ", asked by " + caller : ""));
        } catch (Throwable t) {}
    }

    /** Something the framework swallowed and went on from: logged with its trace, once per place. */
    public static void swallowed(String where, Throwable e) {
        if (!ON) return;
        try { if (first("swallowed " + where + " " + e.getClass().getName())) android.util.Log.w("HuskDebug", "ignored in " + where, e); } catch (Throwable t) {}
    }

    /** The first frame below `from` that is not the framework's own: the app's (or its library's) code. */
    private static String callerOutsideFramework(StackTraceElement[] st, int from) {
        String fallback = null;
        for (int i = from; i < st.length; i++) {
            String c = st[i].getClassName();
            String at = c + "." + st[i].getMethodName() + (st[i].getLineNumber() > 0 ? ":" + st[i].getLineNumber() : "");
            if (fallback == null) fallback = at;
            if (c.startsWith("android.") || c.startsWith("husk.") || c.startsWith("java.") || c.startsWith("javax.") || c.startsWith("dalvik.")
                || c.startsWith("libcore.") || c.startsWith("com.android.internal.") || c.startsWith("sun.")) continue;
            return at;
        }
        return fallback;
    }

    // ---- the main thread's watchdog
    private static volatile long sBusySince;           /* uptime the main looper's current message started, 0 between messages */
    private static volatile Object sBusyTarget, sBusyCallback;
    private static volatile int sBusyWhat;
    private static Thread sMain;

    /** Looper.loop on the main thread, around each message. */
    public static void mainBusy(Object target, Object callback, int what) {
        if (!ON) return;
        sBusyTarget = target; sBusyCallback = callback; sBusyWhat = what;
        sBusySince = android.os.SystemClock.uptimeMillis();
        if (sMain == null) startWatchdog();
    }
    public static void mainIdle() { if (ON) sBusySince = 0; }

    private static synchronized void startWatchdog() {
        if (sMain != null) return;
        sMain = Thread.currentThread();
        Thread w = new Thread(() -> {
            long reported = 0;
            for (;;) {
                try { Thread.sleep(1000); } catch (InterruptedException e) { return; }
                long since = sBusySince;
                if (since == 0 || since == reported) continue;
                long busy = android.os.SystemClock.uptimeMillis() - since;
                if (busy < 3000) continue;
                reported = since;
                StringBuilder b = new StringBuilder("the main thread has been busy for ").append(busy).append(" ms with ")
                    .append(sBusyCallback != null ? sBusyCallback.getClass().getName() : "message " + sBusyWhat + " to " + (sBusyTarget == null ? "?" : sBusyTarget.getClass().getName())).append(':');
                try { for (StackTraceElement e : sMain.getStackTrace()) b.append("\n\tat ").append(e); } catch (Throwable t) { b.append(" (its stack could not be read: ").append(t).append(')'); }
                android.util.Log.w("HuskDebug", b.toString());
            }
        }, "husk-debug-watchdog");
        w.setDaemon(true);
        w.start();
    }
}
