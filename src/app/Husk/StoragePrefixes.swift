// SPDX-License-Identifier: GPL-2.0-or-later
import SwiftUI

/// Phone storages, as Wine has prefixes: each is a folder in Files that the apps in it see as their phone's storage (/sdcard), and
/// share. An app is put in one when it is added: a new one, or one that is there already. Shared Storage, the one Husk always had,
/// is the first, and every app from before prefixes is in it.
enum StoragePrefixes {
    /// The first prefix's name: its folder is Shared Storage, at the top of Husk's folder in Files.
    static let defaultName = "Shared Storage"

    /// Where the other prefixes are: Prefixes, in Husk's folder in Files, one folder each.
    static var root: URL {
        FileManager.default.urls(for: .documentDirectory, in: .userDomainMask)[0]
            .appendingPathComponent("Prefixes", isDirectory: true)
    }

    /// The folder of the prefix by this name; the first one's for none, and for one whose folder is gone.
    static func url(_ name: String?) -> URL {
        guard let name, name != defaultName else { return TranslationLayer.sharedStorage }
        let url = root.appendingPathComponent(name, isDirectory: true)
        guard FileManager.default.fileExists(atPath: url.path) else { return TranslationLayer.sharedStorage }
        return url
    }

    /// Every prefix's name, the first one first.
    static func all() -> [String] {
        let names = ((try? FileManager.default.contentsOfDirectory(at: root, includingPropertiesForKeys: [.isDirectoryKey],
                                                                    options: [.skipsHiddenFiles])) ?? [])
            .filter { (try? $0.resourceValues(forKeys: [.isDirectoryKey]).isDirectory) == true }
            .map(\.lastPathComponent)
            .sorted { $0.localizedCaseInsensitiveCompare($1) == .orderedAscending }
        return [defaultName] + names.filter { $0 != defaultName }
    }

    /// Makes a prefix and gives its name, or nil for a name that cannot be one. A name already taken is that prefix.
    static func create(_ raw: String) -> String? {
        let name = raw.trimmingCharacters(in: .whitespacesAndNewlines)
            .replacingOccurrences(of: "/", with: "-").replacingOccurrences(of: ":", with: "-")
        guard !name.isEmpty, !name.hasPrefix(".") else { return nil }
        if name == defaultName { return name }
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

    /// The prefix an app is in.
    static func name(of appID: String) -> String { TLAppSettings.load(appID).prefix ?? defaultName }

    /// The folder an app sees as its phone's storage.
    static func url(of appID: String) -> URL { url(TLAppSettings.load(appID).prefix) }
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
                        Image(systemName: name == StoragePrefixes.defaultName ? "internaldrive" : "folder")
                            .foregroundStyle(Color.accentColor).frame(width: 24)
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
