import XCTest
@testable import Ilay

/// Settings › AI › My prompts: storage, which prompt summaries use, and backups.
@MainActor
final class SummaryPromptsTests: XCTestCase {
    private let pros = SummaryPrompt(id: "a1", name: "Pros and cons", instruction: "List the arguments for and against.")

    func testPromptsSurviveEncodeAndParseAndBadEntriesAreDropped() {
        let list = [pros, SummaryPrompt(id: "b2", name: "Haiku", instruction: "Sum it up as a haiku.")]
        XCTAssertEqual(SummaryPrompts.parse(SummaryPrompts.encode(list)), list)
        let messy = #"""
        [{"id":"a1","name":"Pros","instruction":"x"},{"id":"a1","name":"Dup","instruction":"y"},
         {"id":"","name":"No id","instruction":"z"},{"id":"c","name":"  ","instruction":"z"},{"id":"d","name":"No text"},
         {"id":"builtin:0","name":"Fake","instruction":"z"},"junk"]
        """#
        XCTAssertEqual(SummaryPrompts.parse(messy), [SummaryPrompt(id: "a1", name: "Pros", instruction: "x")])
        XCTAssertEqual(SummaryPrompts.parse(nil), [])
        XCTAssertEqual(SummaryPrompts.parse("not json"), [])
    }

    func testTheSelectedOwnPromptWinsElseTheBuiltInStyle() {
        XCTAssertEqual(SummaryPrompts.resolve(styleIndex: 1, selectedId: "a1", prompts: [pros]), pros)
        XCTAssertEqual(SummaryPrompts.resolve(styleIndex: 1, selectedId: "", prompts: [pros]).name, "Key points")
        XCTAssertEqual(SummaryPrompts.resolve(styleIndex: 0, selectedId: "gone", prompts: [pros]).name, "TL;DR", "a deleted prompt falls back")
        XCTAssertEqual(SummaryPrompts.resolve(styleIndex: 99, selectedId: "", prompts: []).name, "Explain like I'm 5")
        XCTAssertTrue(SummaryPrompts.builtIns.allSatisfy(\.builtIn))
    }

    func testUpsertReplacesByIdOrAdds() {
        var edited = pros
        edited.name = "Pros & cons"
        XCTAssertEqual(SummaryPrompts.upsert([pros], edited), [edited])
        let other = SummaryPrompt(id: "z", name: "Z", instruction: "z")
        XCTAssertEqual(SummaryPrompts.upsert([pros], other), [pros, other])
    }

    func testSettingsKeepPromptsAndDeletingTheOneInUseHandsBackToTheBuiltIn() {
        let p = testPrefs()
        let store = SettingsStore(prefs: p)
        store.setAiPrompts([pros])
        store.setAiSummaryPrompt("a1")
        XCTAssertEqual(SettingsStore(prefs: p).value.aiPrompts, [pros])
        XCTAssertEqual(SettingsStore(prefs: p).value.aiSummaryPrompt, "a1")
        store.setAiPrompts([])
        XCTAssertEqual(store.value.aiSummaryPrompt, "")
        XCTAssertEqual(SettingsStore(prefs: p).value.aiSummaryPrompt, "")
        store.setAiPrompts([pros])
        store.setAiSummaryPrompt("a1")
        store.setAiSummaryStyle(0)
        let v = store.value
        XCTAssertEqual(SummaryPrompts.resolve(styleIndex: v.aiSummaryStyle, selectedId: v.aiSummaryPrompt, prompts: v.aiPrompts).name, "TL;DR")
    }

    func testBackupsCarryThePromptsAndTheSelection() throws {
        let from = testPrefs()
        let store = SettingsStore(prefs: from)
        store.setAiPrompts([pros])
        store.setAiSummaryPrompt("a1")
        let to = testPrefs()
        _ = try Backup.import(to, Backup.export(from))
        let restored = SettingsStore(prefs: to).value
        XCTAssertEqual(restored.aiPrompts, [pros])
        XCTAssertEqual(restored.aiSummaryPrompt, "a1")
    }
}
