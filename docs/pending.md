# Pending

Work started in one place and not yet carried to another.

## Library folders and hidden apps on the experimental home screen

The tabs' Library has folders, hiding apps and folders, and the hidden apps behind Face ID
(`src/app/Husk/LibraryFolders.swift`). On the experimental home screen (Settings > Appearance > iOS Home Screen):

- Hidden apps are left out, as everywhere that lists the library (`Launcher.items`).
- **Pending:** folders. An app in a folder shows as its own icon on the home screen.
- **Pending:** a way to the hidden apps. They can only be reached from the Library in the tabs.
