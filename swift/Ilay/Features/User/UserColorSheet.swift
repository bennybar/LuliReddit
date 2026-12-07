import SwiftUI

/*
 * Users you've coloured (#406): their name on a pill of their colour in comments and
 * on posts. Set from their profile's ⋯ (Colour user).
 */

private func rgbColor(_ rgb: Int) -> Color {
    Color(red: Double((rgb >> 16) & 0xFF) / 255, green: Double((rgb >> 8) & 0xFF) / 255, blue: Double(rgb & 0xFF) / 255)
}

private func rgbOf(_ color: Color) -> Int {
    let r = color.resolve(in: EnvironmentValues())
    func c(_ v: Float) -> Int { Int((max(0, min(1, v)) * 255).rounded()) }
    return c(r.red) << 16 | c(r.green) << 8 | c(r.blue)
}

/// A coloured user's name on its pill; unchanged for anyone else.
private struct UserPill: ViewModifier {
    let username: String

    func body(content: Content) -> some View {
        if let rgb = app.userColors.colors[username.lowercased()] {
            content
                .padding(.horizontal, 6)
                // Soft enough for the name's own colour to read on it, light or dark.
                .background(rgbColor(rgb).opacity(0.32), in: .capsule)
        } else {
            content
        }
    }
}

extension View {
    /// The name of `username` on the colour you gave them (#406).
    func userPill(_ username: String) -> some View { modifier(UserPill(username: username)) }
}

private let presets = [0xE53935, 0xFB8C00, 0xFDD835, 0x43A047, 0x00ACC1, 0x1E88E5, 0x5E35B1, 0xD81B60, 0x6D4C41, 0x757575]

private enum ColorPick { case color(Int), remove }

/// Colour u/`username`: a preset or any colour, or Remove. Saved on the device.
@MainActor func pickUserColor(_ username: String) async {
    let current = app.userColors.colors[username.lowercased()]
    let picked: ColorPick? = await Overlays.show(detents: [.medium]) { done in
        UserColorSheet(username: username, current: current, done: done)
    }
    switch picked {
    case .color(let rgb): app.userColors.set(username, rgb)
    case .remove: app.userColors.set(username, nil)
    case nil: break
    }
}

private struct UserColorSheet: View {
    let username: String
    let current: Int?
    let done: (ColorPick?) -> Void

    @State private var pick: Int

    init(username: String, current: Int?, done: @escaping (ColorPick?) -> Void) {
        self.username = username
        self.current = current
        self.done = done
        _pick = State(initialValue: current ?? presets[5])
    }

    var body: some View {
        NavigationStack {
            Form {
                Section {
                    Text(verbatim: "u/\(username)")
                        .font(.body.weight(.semibold))
                        .padding(.horizontal, 6)
                        .background(rgbColor(pick).opacity(0.32), in: .capsule)
                } footer: {
                    Text("Their name shows on this colour in comments and on posts. Only on this device.")
                }
                Section {
                    LazyVGrid(columns: Array(repeating: GridItem(.flexible()), count: 5), spacing: 12) {
                        ForEach(presets, id: \.self) { rgb in
                            Button {
                                pick = rgb
                            } label: {
                                Circle().fill(rgbColor(rgb)).frame(width: 40, height: 40)
                                    .overlay { if pick == rgb { Image(systemName: "checkmark").font(.body.weight(.bold)).foregroundStyle(.white) } }
                            }
                            .buttonStyle(.plain)
                            .accessibilityAddTraits(pick == rgb ? .isSelected : [])
                        }
                    }
                    .padding(.vertical, 4)
                    ColorPicker("Any colour", selection: Binding(get: { rgbColor(pick) }, set: { pick = rgbOf($0) }), supportsOpacity: false)
                }
                if current != nil {
                    Section {
                        Button("Remove", role: .destructive) { done(.remove) }
                    }
                }
            }
            .navigationTitle("Colour u/\(username)")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cancel", systemImage: "xmark") { done(nil) }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Save") { done(.color(pick)) }
                }
            }
        }
    }
}
