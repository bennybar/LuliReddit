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
}
