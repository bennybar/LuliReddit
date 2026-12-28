import XCTest
@testable import Ilay

/// Settings › Translation: typed language codes and the translation cache.
final class TranslationOptionsTests: XCTestCase {
    func testTypedLanguageCodesComeOutInTheirUsualFormOrAreRefused() {
        XCTAssertEqual(Translate.normalizeLanguageCode(" pt_br "), "pt-BR")
        XCTAssertEqual(Translate.normalizeLanguageCode("YUE"), "yue")
        XCTAssertEqual(Translate.normalizeLanguageCode("zh-hant"), "zh-Hant")
        XCTAssertEqual(Translate.normalizeLanguageCode("zh-HANT-tw"), "zh-Hant-TW")
        XCTAssertEqual(Translate.normalizeLanguageCode("es-419"), "es-419")
        XCTAssertEqual(Translate.normalizeLanguageCode("iw"), "he")
        for bad in ["", "p", "port", "pt-", "pt-B", "pt-BR-x", "pt-BR-Latn", "1a", "en US", "en-Latn-Latn", "פו", "es-٤١٩"] {
            XCTAssertNil(Translate.normalizeLanguageCode(bad), bad)
        }
    }

    func testLanguageNamesKeepARegionAndAnUnknownCodeShowsAsItself() {
        XCTAssertEqual(Translate.englishName("pt-BR"), "Portuguese (Brazil)")
        XCTAssertEqual(Translate.englishName("de"), "German")
        XCTAssertEqual(Translate.englishName("qq"), "qq")
    }

    func testThePhonesLanguageWithARegionIsntOfferedTwice() {
        XCTAssertEqual(Translate.offered("tr", "tr-TR"), ["tr-TR"])
        XCTAssertEqual(Translate.offered("en", "bn"), ["en", "bn"])
        XCTAssertEqual(Translate.offered("en", ""), ["en"])
        XCTAssertEqual(Translate.offered("zh", "zh-Hant"), ["zh", "zh-Hant"])
    }

    /// #547.
    func testAutoTranslateGoesIntoTheLanguageChosenAndLeavesWhatYouReadAlone() {
        func into(_ from: String, _ targets: [String], _ second: String, _ toSecond: Bool) -> String? {
            Translate.autoTarget(from: from, targets: targets, phone: "en", second: second, toSecond: toSecond)
        }
        XCTAssertEqual(into("de", ["en", "bn"], "bn", false), "en")
        XCTAssertEqual(into("de", ["en", "bn"], "bn", true), "bn")
        XCTAssertNil(into("bn", ["en"], "bn", false))
        XCTAssertNil(into("en", ["bn"], "bn", true))
        XCTAssertEqual(into("de", ["en"], "", true), "en")
        XCTAssertEqual(into("de", ["en-GB"], "en-GB", false), "en-GB")
        XCTAssertNil(into("de", ["en"], "bn", true), "nothing here can do the chosen one: not the other instead")
    }

    func testATranslationComesBackByServiceLanguageAndTextFromMemoryOrDisk() {
        let dir = tempDir()
        let cache = TranslationCache(directory: dir)
        XCTAssertNil(cache.get("deepl", "de", "Hello"))
        cache.put("deepl", "de", "Hello", "Hallo")
        XCTAssertEqual(cache.get("deepl", "de", "Hello"), "Hallo")
        XCTAssertNil(cache.get("azure", "de", "Hello"), "another service")
        XCTAssertNil(cache.get("deepl", "fr", "Hello"), "another language")
        XCTAssertNil(cache.get("deepl", "de", "Hello!"), "another text")
        XCTAssertEqual(TranslationCache(directory: dir).get("deepl", "de", "Hello"), "Hallo", "read back from disk")
        XCTAssertNotEqual(TranslationCache.key("a", "bc", "d"), TranslationCache.key("ab", "c", "d"))
    }

    func testOverTheCapTheLeastRecentlyUsedGoFirst() {
        let dir = tempDir()
        let cache = TranslationCache(directory: dir, maxBytes: 30)
        cache.put("s", "de", "one", "1111111111")
        Thread.sleep(forTimeInterval: 0.02)
        cache.put("s", "de", "two", "2222222222")
        Thread.sleep(forTimeInterval: 0.02)
        XCTAssertEqual(TranslationCache(directory: dir).get("s", "de", "one"), "1111111111") // used again: now the newest
        Thread.sleep(forTimeInterval: 0.02)
        cache.put("s", "de", "three", "3333333333")
        Thread.sleep(forTimeInterval: 0.02)
        cache.put("s", "de", "four", "4444444444") // 40 > 30: down to 80% (24)
        let fresh = TranslationCache(directory: dir)
        XCTAssertNil(fresh.get("s", "de", "two"), "the least recently used")
        XCTAssertNil(fresh.get("s", "de", "one"))
        XCTAssertEqual(fresh.get("s", "de", "four"), "4444444444")
        XCTAssertLessThanOrEqual(cache.bytes(), 30)
    }

    func testClearEmptiesMemoryAndDisk() {
        let dir = tempDir()
        let cache = TranslationCache(directory: dir)
        cache.put("s", "de", "a", "b")
        XCTAssertGreaterThan(cache.bytes(), 0)
        cache.clear()
        XCTAssertNil(cache.get("s", "de", "a"))
        XCTAssertEqual(cache.bytes(), 0)
        XCTAssertNil(TranslationCache(directory: dir).get("s", "de", "a"))
    }
}
