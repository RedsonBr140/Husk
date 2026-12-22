// SPDX-License-Identifier: GPL-2.0-or-later
import SwiftUI

/// Phone storages, as Wine has prefixes. Each prefix is a folder in Files (Prefixes, in Husk's folder), and what is changed in
/// one, from an app or from Files, shows on the other side. An app has one as its root, its phone's storage (/sdcard), picked when
/// it is added: a new one, or one other apps have. Other prefixes can be mounted in it: each is then a folder at the top of its
/// storage, by the prefix's name, so an app can reach more than one and share each with different apps.
///
/// Every app from before prefixes has Default as its root: the folder that was Shared Storage, moved into Prefixes.
enum StoragePrefixes {
    static let defaultName = "Default"

    /// Where the prefixes are: Prefixes, in Husk's folder in Files, one folder each.
    static var root: URL {
        FileManager.default.urls(for: .documentDirectory, in: .userDomainMask)[0]
            .appendingPathComponent("Prefixes", isDirectory: true)
    }

    /// Shared Storage, from before prefixes, becomes Default: moved, once, with all it holds.
    private static let migrated: Void = {
        let fm = FileManager.default
        let old = fm.urls(for: .documentDirectory, in: .userDomainMask)[0].appendingPathComponent("Shared Storage", isDirectory: true)
        let new = root.appendingPathComponent(defaultName, isDirectory: true)
        try? fm.createDirectory(at: root, withIntermediateDirectories: true)
        guard fm.fileExists(atPath: old.path) else { return }
        if !fm.fileExists(atPath: new.path) {
            do { try fm.moveItem(at: old, to: new); HuskLog.log("tl", "prefix: Shared Storage is now the prefix \(defaultName)") }
            catch { HuskLog.log("tl", "prefix: could not move Shared Storage to \(defaultName): \(error.localizedDescription)") }
            return
        }
        // Both there (a Husk from before put something back): what Default has not got by that name goes into it.
        for item in (try? fm.contentsOfDirectory(at: old, includingPropertiesForKeys: nil)) ?? [] {
            let dest = new.appendingPathComponent(item.lastPathComponent)
            if !fm.fileExists(atPath: dest.path) { try? fm.moveItem(at: item, to: dest) }
        }
        if ((try? fm.contentsOfDirectory(atPath: old.path)) ?? []).isEmpty { try? fm.removeItem(at: old) }
    }()

    /// The folder of the prefix by this name; Default's for none, and for one whose folder is gone.
    static func url(_ name: String?) -> URL {
        _ = migrated
        let fallback = root.appendingPathComponent(defaultName, isDirectory: true)
        try? FileManager.default.createDirectory(at: fallback, withIntermediateDirectories: true)
        guard let name, name != defaultName else { return fallback }
        let url = root.appendingPathComponent(name, isDirectory: true)
        return FileManager.default.fileExists(atPath: url.path) ? url : fallback
    }

    /// Every prefix's name, Default first.
    static func all() -> [String] {
        _ = url(nil)
        let names = ((try? FileManager.default.contentsOfDirectory(at: root, includingPropertiesForKeys: [.isDirectoryKey],
                                                                    options: [.skipsHiddenFiles])) ?? [])
            .filter { (try? $0.resourceValues(forKeys: [.isDirectoryKey]).isDirectory) == true }
            .map(\.lastPathComponent)
            .filter { $0 != defaultName }
            .sorted { $0.localizedCaseInsensitiveCompare($1) == .orderedAscending }
        return [defaultName] + names
    }

    /// Makes a prefix and gives its name, or nil for a name that cannot be one. A name already taken is that prefix. Android is
    /// not one: it is the name of the folder at the top of every phone's storage, where a prefix mounted by that name would go.
    static func create(_ raw: String) -> String? {
        let name = raw.trimmingCharacters(in: .whitespacesAndNewlines)
            .replacingOccurrences(of: "/", with: "-").replacingOccurrences(of: ":", with: "-")
        guard !name.isEmpty, !name.hasPrefix("."), name.lowercased() != "android" else { return nil }
        _ = url(nil)
        do {
            try FileManager.default.createDirectory(at: root.appendingPathComponent(name, isDirectory: true),
                                                    withIntermediateDirectories: true)
        } catch {
            HuskLog.log("tl", "prefix: could not make \(name): \(error.localizedDescription)")
            return nil
        }
        HuskLog.log("tl", "prefix: made \(name)")
        return name
    }

    /// The folder an app sees as its phone's storage: its root prefix.
    static func url(of appID: String) -> URL { url(TLAppSettings.load(appID).prefix) }

    /// The prefixes mounted in an app's storage, by name and folder: only those still there, and not its root.
    static func mounts(of appID: String) -> [(name: String, url: URL)] {
        let settings = TLAppSettings.load(appID)
        let root = settings.prefix ?? defaultName
        return settings.mounts.filter { $0 != root && $0.lowercased() != "android" }.compactMap { name in
            let url = Self.root.appendingPathComponent(name, isDirectory: true)
            return FileManager.default.fileExists(atPath: url.path) ? (name, url) : nil
        }
    }
}

/// The list of prefixes to pick one from, and a new one by name: when an app is added, and on its settings page.
struct PrefixPicker: View {
    /// What was picked: a prefix's name.
    let onPick: (String) -> Void
    var current: String? = nil

    @State private var names = StoragePrefixes.all()
    @State private var newName = ""
    @FocusState private var naming: Bool

    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            ForEach(names, id: \.self) { name in
                Button { onPick(name) } label: {
                    HStack(spacing: 12) {
                        Image(systemName: "internaldrive").foregroundStyle(Color.accentColor).frame(width: 24)
                        Text(name).foregroundStyle(.primary)
                        Spacer(minLength: 0)
                        if name == current { Image(systemName: "checkmark").foregroundStyle(Color.accentColor) }
                    }
                    .padding(12)
                    .background(Color(uiColor: .secondarySystemBackground), in: RoundedRectangle(cornerRadius: 12, style: .continuous))
                }
                .buttonStyle(.plain)
            }
            HStack(spacing: 10) {
                TextField("New prefix", text: $newName)
                    .focused($naming)
                    .submitLabel(.done)
                    .onSubmit(make)
                    .textFieldStyle(.roundedBorder)
                Button("Create", action: make)
                    .disabled(newName.trimmingCharacters(in: .whitespaces).isEmpty)
            }
        }
    }

    private func make() {
        guard let name = StoragePrefixes.create(newName) else { return }
        newName = ""
        naming = false
        names = StoragePrefixes.all()
        onPick(name)
    }
}

/// The prefixes mounted in one app's storage: each one on is a folder at the top of it.
struct PrefixMountsPage: View {
    let root: String
    @Binding var mounts: [String]
    @State private var names = StoragePrefixes.all()
    @State private var newName = ""

    var body: some View {
        HuskForm {
            Section {
                ForEach(names.filter { $0 != root }, id: \.self) { name in
                    Toggle(name, isOn: Binding(get: { mounts.contains(name) },
                                               set: { on in mounts.removeAll { $0 == name }; if on { mounts.append(name) } }))
                }
                HStack(spacing: 10) {
                    TextField("New prefix", text: $newName).submitLabel(.done).onSubmit(make)
                    Button("Create", action: make).disabled(newName.trimmingCharacters(in: .whitespaces).isEmpty)
                }
            } footer: {
                Text("Each prefix that is on shows as a folder by its name at the top of the app's storage, holding what that prefix "
                   + "holds. Applies the next time the app starts.")
            }
        }
        .huskForm()
        .navigationTitle("Mounted Prefixes")
        .navigationBarTitleDisplayMode(.inline)
    }

    private func make() {
        guard let name = StoragePrefixes.create(newName), name != root else { return }
        newName = ""
        names = StoragePrefixes.all()
        if !mounts.contains(name) { mounts.append(name) }
    }
}
