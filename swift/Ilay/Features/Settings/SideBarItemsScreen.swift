import SwiftUI

/// Settings › Side bar entries (#109): which entries show under the side bar's tabs, and
/// in what order. Each change applies at once. Settings can't be switched off: the side
/// bar may be the only way back to it.
struct SideBarItemsScreen: View {
    @State private var editMode = EditMode.active

    var body: some View {
        let s = app.settings.value
        let entries = s.sideBarItems
        List {
            Section {
                ForEach(Array(entries.enumerated()), id: \.element.item) { i, entry in
                    let locked = entry.item == .settings
                    Toggle(isOn: Binding(get: { entry.shown }, set: { v in
                        var next = entries
                        next[i].shown = v
                        app.settings.setSideBarItems(next)
                    })) {
                        VStack(alignment: .leading, spacing: 2) {
                            Text(entry.item.label)
                            if locked || (entry.item == .recentlyVisited && !s.showRecentlyVisited) {
                                Text(locked ? "Always shown" : "Hidden everywhere while Data & storage › Recently visited is off")
                                    .font(.footnote)
                                    .foregroundStyle(.secondary)
                            }
                        }
                    }
                    .tint(IlayTheme.accent)
                    .disabled(locked)
                }
                .onMove { from, to in
                    var next = entries
                    next.move(fromOffsets: from, toOffset: to)
                    app.settings.setSideBarItems(next)
                }
            } footer: {
                Text("Shown under the tabs, in this order. Drag to reorder.")
            }
            Section {
                Button("Reset to default") { app.settings.setSideBarItems(nil) }
            }
        }
        .environment(\.editMode, $editMode)
        .navigationTitle("Side bar entries")
        .navigationBarTitleDisplayMode(.inline)
    }
}
