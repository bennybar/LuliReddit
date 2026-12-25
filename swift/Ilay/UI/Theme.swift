import SwiftUI

/// Upvote / downvote accent colors, brightness-correct.
struct VoteColors {
    let up: Color
    let down: Color
}

extension EnvironmentValues {
    @Entry var voteColors = IlayTheme.voteColors(dark: false)
}

/// The app's look: the accent setting drives `.tint`, the light / dark setting the
/// colour scheme, the font size setting the text size. Everything else is the
/// system's semantic colours.
enum IlayTheme {
    static func voteColors(dark: Bool) -> VoteColors {
        dark
            ? VoteColors(up: Color(argb: 0xFFFF7E54), down: Color(argb: 0xFFBFC0FF))
            : VoteColors(up: Color(argb: 0xFFD93900), down: Color(argb: 0xFF605BFF))
    }

    /// The accent setting's colour: dark mode's own when it has one (#356). In dark mode a
    /// dark seed is lifted so it stays readable on black; in light mode a bright one (Amber,
    /// Orange) is darkened until it has 3:1 on white, for tinted text, icons and switches.
    /// Any seed goes through it, a preset or a Custom colour (#84).
    static func accentColor(light seed: Int, dark: Int) -> UIColor {
        var h: CGFloat = 0, s: CGFloat = 0, b: CGFloat = 0, a: CGFloat = 0
        UIColor(Color(argb: seed)).getHue(&h, saturation: &s, brightness: &b, alpha: &a)
        while b > 0, 1.05 / (luminance(UIColor(hue: h, saturation: s, brightness: b, alpha: a)) + 0.05) < 3 { b -= 0.02 }
        let light = UIColor(hue: h, saturation: s, brightness: b, alpha: a)
        let darkSeed = UIColor(Color(argb: dark))
        return UIColor { traits in
            guard traits.userInterfaceStyle == .dark else { return light }
            var h: CGFloat = 0, s: CGFloat = 0, b: CGFloat = 0, a: CGFloat = 0
            darkSeed.getHue(&h, saturation: &s, brightness: &b, alpha: &a)
            return UIColor(hue: h, saturation: s, brightness: max(b, 0.9), alpha: a)
        }
    }

    @MainActor private static var accentColor: UIColor {
        let settings = app.settings.value
        return accentColor(light: settings.accentSeed(dark: false), dark: settings.accentSeed(dark: true))
    }

    @MainActor static var accent: Color { Color(uiColor: accentColor) }

    /// Text and icons on the accent: white, or black on one too bright for white.
    @MainActor static var onAccent: Color {
        let accent = accentColor
        return Color(uiColor: UIColor { traits in on(accent.resolvedColor(with: traits)) })
    }

    /// White while it has 3:1 on `color`, else black.
    static func on(_ color: UIColor) -> UIColor {
        1.05 / (luminance(color) + 0.05) >= 3 ? .white : .black
    }

    /// WCAG relative luminance: 0 black, 1 white.
    static func luminance(_ color: UIColor) -> CGFloat {
        var r: CGFloat = 0, g: CGFloat = 0, b: CGFloat = 0, a: CGFloat = 0
        color.getRed(&r, green: &g, blue: &b, alpha: &a)
        func linear(_ c: CGFloat) -> CGFloat { c <= 0.03928 ? c / 12.92 : pow((c + 0.055) / 1.055, 2.4) }
        return 0.2126 * linear(r) + 0.7152 * linear(g) + 0.0722 * linear(b)
    }

    /// The font size setting (a multiplier, 0.8–1.4) as Dynamic Type steps away from
    /// the system's own text size, which it used to replace: someone on an accessibility
    /// size who picked 110% got smaller text, not larger. At the default size the steps
    /// land where they always did (90% small … 130% xxxLarge). At 100% the system's size applies.
    /// #234's text sizes: [scale] (the app's size times one kind's) as one Dynamic Type
    /// step, from the phone's own size.
    static func typeStep(_ scale: Double) -> DynamicTypeSize {
        let steps = switch scale {
        case ..<0.85: -3
        case ..<0.95: -2
        case ..<1.05: 0
        case ..<1.15: 1
        case ..<1.25: 2
        case ..<1.4: 3
        case ..<1.6: 4
        default: 5
        }
        let base = DynamicTypeSize(UIApplication.shared.preferredContentSizeCategory) ?? .large
        let all = DynamicTypeSize.allCases
        return all[min(max((all.firstIndex(of: base) ?? 3) + steps, 0), all.count - 1)]
    }

    static func typeRange(_ scale: Double, system: DynamicTypeSize? = nil) -> ClosedRange<DynamicTypeSize> {
        let steps = switch scale {
        case ..<0.85: -3
        case ..<0.95: -2
        case ..<1.05: 0
        case ..<1.15: 1
        case ..<1.25: 2
        default: 3
        }
        if steps == 0 { return .xSmall ... .accessibility5 }
        let base = system ?? DynamicTypeSize(UIApplication.shared.preferredContentSizeCategory) ?? .large
        let all = DynamicTypeSize.allCases
        let i = min(max((all.firstIndex(of: base) ?? 3) + steps, 0), all.count - 1)
        return all[i] ... all[i]
    }
}

extension Color {
    init(argb: Int) {
        self.init(
            .sRGB,
            red: Double((argb >> 16) & 0xFF) / 255,
            green: Double((argb >> 8) & 0xFF) / 255,
            blue: Double(argb & 0xFF) / 255,
            opacity: Double((argb >> 24) & 0xFF) / 255
        )
    }

    /// An opaque ARGB int, as `seedColor` keeps it.
    var argb: Int {
        let c = UIColor(self).resolvedColor(with: UITraitCollection(userInterfaceStyle: .light))
        var r: CGFloat = 0, g: CGFloat = 0, b: CGFloat = 0, a: CGFloat = 0
        c.getRed(&r, green: &g, blue: &b, alpha: &a)
        func byte(_ v: CGFloat) -> Int { Int((min(max(v, 0), 1) * 255).rounded()) }
        return 0xFF00_0000 | byte(r) << 16 | byte(g) << 8 | byte(b)
    }
}

private struct ThemeModifier: ViewModifier {
    @Environment(\.colorScheme) private var systemScheme
    @Environment(\.dynamicTypeSize) private var systemTypeSize // outside the range set below

    func body(content: Content) -> some View {
        let settings = app.settings.value
        let scheme: ColorScheme? = switch settings.themeMode {
        case .system: nil
        case .light: .light
        case .dark: .dark
        }
        // A range rather than a branch: a branch would rebuild the whole app when the setting changes.
        content
            .dynamicTypeSize(IlayTheme.typeRange(settings.textScale, system: systemTypeSize))
            .tint(IlayTheme.accent)
            .environment(\.voteColors, IlayTheme.voteColors(dark: (scheme ?? systemScheme) == .dark))
            .preferredColorScheme(scheme)
    }
}

extension View {
    /// Applied once, at the root.
    func ilayTheme() -> some View { modifier(ThemeModifier()) }
}

extension View {
    /// Settings › Appearance › Post titles / Post text / Comments (#234): this text at the
    /// app's size times `kind`; at 100% it keeps the app's.
    func textSize(app appScale: Double, kind: Double) -> some View {
        dynamicTypeSize(kind == 1 ? IlayTheme.typeRange(appScale) : {
            let step = IlayTheme.typeStep(appScale * kind)
            return step ... step
        }())
    }
}
