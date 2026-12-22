import Foundation

/// Debug logging: Settings > Troubleshooting. On by default in a dev build (one built from any branch but main), off in a
/// release, and the setting wins either way.
///
/// On, an Android app is launched with the translation layer's traces that explain the usual failures and are not too heavy
/// to leave on (libraries and symbols, signals, constructors, the network, EGL, touches, web consoles...) and with
/// HUSK_DEBUG, which makes the Java framework say:
///  - each placeholder member an app reaches (an API that is there only as a signature and answers with a default), and the
///    app code that called it;
///  - a main thread that has been busy for 3 s, with its stack;
///  - lookups that came back empty (a system service, a theme attribute);
///  - every window's views, where it went and what it holds, when it opens and again 1.5 s later.
enum DebugMode {
    static let key = "debugLogging"

    /// The branch the build came from, stamped into Info.plist by the build; nil for a build that was not stamped.
    static var branch: String? { Bundle.main.infoDictionary?["HuskBuildBranch"] as? String }

    static var defaultOn: Bool {
        guard let b = branch, !b.isEmpty else { return false }
        return b != "main"
    }

    static var isOn: Bool { UserDefaults.standard.object(forKey: key) as? Bool ?? defaultOn }

    /// The switches set for a launch with debug logging on. Each costs little when the app does not reach the code it watches;
    /// the per-call floods (every syscall, file and GL call) stay off and are set by hand when one is needed.
    static let traces = [
        "HUSK_DEBUG",
        "TL_DL_TRACE",          // dlopen and dlsym, and what they found
        "TL_SIGNAL_TRACE",      // signals sent and handled
        "TL_INIT_TRACE",        // each library constructor before and after it runs: a hang at start names the library
        "TL_NET_TRACE",         // sockets and name lookups
        "TL_EGL_TRACE",         // EGL configs and the functions resolved
        "TL_LOOPER_TRACE",      // native loopers
        "TL_MEDIA_TRACE",       // audio tracks and media players
        "TL_TOUCH_LOG",         // each touch: the window, whether it was handled, the view under it
        "TL_WEB_CONSOLE",       // web views' console messages
        "TL_SDL_TRACE", "TL_GODOT_TRACE", "TL_FLUTTER_TRACE",   // engine bridges (only for those engines)
    ]

    /// The variables this process set, so turning the setting off takes back only those (not ones set for the process by hand).
    private static var setByUs = Set<String>()

    /// Before a launch: the switches set or taken back to match the setting.
    static func apply() {
        if isOn {
            for t in traces where getenv(t) == nil { setenv(t, "1", 0); setByUs.insert(t) }
            HuskLog.log("debug", "debug logging is on: \(traces.joined(separator: " "))")
        } else {
            for t in setByUs { unsetenv(t) }
            setByUs.removeAll()
        }
    }
}
