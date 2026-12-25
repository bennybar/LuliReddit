import SwiftUI
import XCTest
@testable import Ilay

/// #356: dark mode can have its own accent; off, one accent applies to both, as before.
final class DarkAccentTests: XCTestCase {
    func testOffByDefault() { XCTAssertFalse(Settings().separateDarkColors) }

    func testOffBothModesUseTheAccent() {
        var s = Settings()
        s.seedColor = 0xFF1E88E5
        s.darkSeedColor = 0xFFEA4335
        XCTAssertEqual(s.accentSeed(dark: false), 0xFF1E88E5)
        XCTAssertEqual(s.accentSeed(dark: true), 0xFF1E88E5)
    }

    func testOnDarkModeUsesItsOwn() {
        var s = Settings()
        s.seedColor = 0xFF1E88E5
        s.darkSeedColor = 0xFFEA4335
        s.separateDarkColors = true
        XCTAssertEqual(s.accentSeed(dark: false), 0xFF1E88E5)
        XCTAssertEqual(s.accentSeed(dark: true), 0xFFEA4335)
    }

    /// On a bright accent (Amber: white is 1.7:1 on it) text is black; on the others, white.
    func testTextOnAnAccentIsReadable() {
        XCTAssertEqual(IlayTheme.on(UIColor(Color(argb: 0xFFFFB300))), .black)
        XCTAssertEqual(IlayTheme.on(UIColor(Color(argb: 0xFFFF7043))), .black)
        XCTAssertEqual(IlayTheme.on(UIColor(Color(argb: 0xFF6750A4))), .white)
        XCTAssertEqual(IlayTheme.on(UIColor(Color(argb: 0xFF1E88E5))), .white)
    }

    /// #84: a Custom colour is stored as Kotlin stores it (`customSeedColor`, an ARGB long, and
    /// the accent of the mode it was picked for), so a backup from either build restores on the other.
    @MainActor func testACustomColourIsStoredAsKotlinStoresIt() throws {
        let p = testPrefs()
        let store = SettingsStore(prefs: p)
        XCTAssertNil(store.value.customSeedColor)
        store.setCustomSeedColor(0xFF12AB56)
        XCTAssertEqual(p.getLong("customSeedColor"), 0xFF12AB56)
        XCTAssertEqual(p.getLong("seedColor"), 0xFF12AB56)
        store.setSeedColor(0xFF1E88E5) // back to a preset: the Custom swatch keeps its colour
        store.setDarkCustomSeedColor(0xFFFFEE00)
        XCTAssertEqual(p.getLong("seedColor"), 0xFF1E88E5)
        XCTAssertEqual(p.getLong("darkSeedColor"), 0xFFFFEE00)
        let restored = testPrefs()
        _ = try Backup.import(restored, Backup.export(p))
        let s = SettingsStore(prefs: restored).value
        XCTAssertEqual(s.customSeedColor, 0xFFFFEE00)
        XCTAssertEqual(s.seedColor, 0xFF1E88E5)
        XCTAssertEqual(s.darkSeedColor, 0xFFFFEE00)
        // A file from Kotlin.
        _ = try Backup.import(restored, #"{"app":"ilay_for_reddit","version":1,"data":{"customSeedColor":{"t":"i","v":4279085910}}}"#)
        XCTAssertEqual(SettingsStore(prefs: restored).value.customSeedColor, 0xFF0DAB56)
    }

    func testAColourFromThePickerIsAnOpaqueArgb() {
        XCTAssertEqual(Color(argb: 0xFF12AB56).argb, 0xFF12AB56)
        XCTAssertEqual(Color(.sRGB, red: 1, green: 0, blue: 0, opacity: 0.5).argb, 0xFFFF0000)
    }

    /// A Custom colour gets the presets' treatment: a bright one is darkened in light mode
    /// until it has 3:1 on white, one that already has it is kept, a dark one is lifted in dark mode.
    func testACustomColourIsMadeReadable() {
        let light = UITraitCollection(userInterfaceStyle: .light), dark = UITraitCollection(userInterfaceStyle: .dark)
        let yellow = IlayTheme.accentColor(light: 0xFFFFEE00, dark: 0xFFFFEE00).resolvedColor(with: light)
        XCTAssertGreaterThanOrEqual(1.05 / (IlayTheme.luminance(yellow) + 0.05), 3)
        XCTAssertEqual(IlayTheme.on(yellow), .white)
        XCTAssertEqual(Color(uiColor: IlayTheme.accentColor(light: 0xFF12508C, dark: 0xFF12508C).resolvedColor(with: light)).argb, 0xFF12508C)
        var b: CGFloat = 0
        IlayTheme.accentColor(light: 0xFF12508C, dark: 0xFF101030).resolvedColor(with: dark).getHue(nil, saturation: nil, brightness: &b, alpha: nil)
        XCTAssertEqual(b, 0.9, accuracy: 0.001)
    }
}
