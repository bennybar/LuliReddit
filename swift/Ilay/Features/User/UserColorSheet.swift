import SwiftUI

/*
 * Users you've coloured (#406): their name on a pill of their colour in comments and
 * on posts, in a darker or lighter shade of it (#407). Set from their profile's ⋯, or a
 * comment's or post's ⋯ (Colour user).
 */

private func rgbColor(_ rgb: Int) -> Color {
    Color(red: Double((rgb >> 16) & 0xFF) / 255, green: Double((rgb >> 8) & 0xFF) / 255, blue: Double(rgb & 0xFF) / 255)
}

private func rgbOf(_ color: Color) -> Int {
    let r = color.resolve(in: EnvironmentValues())
    func c(_ v: Float) -> Int { Int((max(0, min(1, v)) * 255).rounded()) }
    return c(r.red) << 16 | c(r.green) << 8 | c(r.blue)
}

/// The name on its pill: a darker shade of a light colour, a lighter one of a dark colour (#407).
private func pillText(_ rgb: Int) -> Color {
    let r = Double((rgb >> 16) & 0xFF) / 255, g = Double((rgb >> 8) & 0xFF) / 255, b = Double(rgb & 0xFF) / 255
    func lin(_ v: Double) -> Double { v <= 0.03928 ? v / 12.92 : pow((v + 0.055) / 1.055, 2.4) }
    let light = 0.2126 * lin(r) + 0.7152 * lin(g) + 0.0722 * lin(b) > 0.4
    let (to, t) = light ? (0.0, 0.7) : (1.0, 0.85)
    return Color(red: r + (to - r) * t, green: g + (to - g) * t, blue: b + (to - b) * t)
}

/// The shade for a coloured user's name (give it to a name that sets its own colour), or nil.
@MainActor func userPillText(_ username: String) -> Color? {
    app.userColors.colors[username.lowercased()].map(pillText)
}

/// A coloured user's name on its pill; unchanged for anyone else.
private struct UserPill: ViewModifier {
    let username: String

    func body(content: Content) -> some View {
        if let rgb = app.userColors.colors[username.lowercased()] {
            content
                .foregroundStyle(pillText(rgb))
                .padding(.horizontal, 6)
                .background(rgbColor(rgb), in: .capsule)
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

/// Colour u/`username`: a preset or any colour (the system picker or a hex code), or Remove. Saved on the device.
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
    @State private var hex: String

    init(username: String, current: Int?, done: @escaping (ColorPick?) -> Void) {
        self.username = username
        self.current = current
        self.done = done
        let start = current ?? presets[5]
        _pick = State(initialValue: start)
        _hex = State(initialValue: String(format: "%06X", start))
    }

    private func set(_ rgb: Int) {
        pick = rgb
        hex = String(format: "%06X", rgb)
    }

    var body: some View {
        NavigationStack {
            Form {
                Section {
                    Text(verbatim: "u/\(username)")
                        .font(.body.weight(.semibold))
                        .foregroundStyle(pillText(pick))
                        .padding(.horizontal, 6)
                        .background(rgbColor(pick), in: .capsule)
                } footer: {
                    Text("Their name shows on this colour in comments and on posts. Only on this device.")
                }
                Section {
                    LazyVGrid(columns: Array(repeating: GridItem(.flexible()), count: 5), spacing: 12) {
                        ForEach(presets, id: \.self) { rgb in
                            Button {
                                set(rgb)
                            } label: {
                                Circle().fill(rgbColor(rgb)).frame(width: 40, height: 40)
                                    .overlay { if pick == rgb { Image(systemName: "checkmark").font(.body.weight(.bold)).foregroundStyle(pillText(rgb)) } }
                            }
                            .buttonStyle(.plain)
                            .accessibilityAddTraits(pick == rgb ? .isSelected : [])
                        }
                    }
                    .padding(.vertical, 4)
                    ColorPicker("Any colour", selection: Binding(get: { rgbColor(pick) }, set: { set(rgbOf($0)) }), supportsOpacity: false)
                    LabeledContent("Hex code") {
                        HStack(spacing: 2) {
                            Text(verbatim: "#").foregroundStyle(.secondary)
                            TextField("RRGGBB", text: $hex)
                                .textInputAutocapitalization(.characters)
                                .autocorrectionDisabled()
                                .monospaced()
                                .fixedSize()
                                .onChange(of: hex) { _, t in
                                    let clean = String(t.uppercased().filter(\.isHexDigit).prefix(6))
                                    if clean != t { hex = clean }
                                    if clean.count == 6, let rgb = Int(clean, radix: 16) { pick = rgb }
                                }
                        }
                    }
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
