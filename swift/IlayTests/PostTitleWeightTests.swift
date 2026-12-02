import SwiftUI
import XCTest
@testable import Ilay

/// Settings › Post title weight (#378): each style's own weight, or one for all.
final class PostTitleWeightTests: XCTestCase {
    func testEachStyleKeepsItsOwnByDefault() {
        XCTAssertEqual(Settings().postTitleWeight, 0)
        XCTAssertNil(postTitleWeight(0))
    }

    func testBoldAndRegularApplyEverywhere() {
        XCTAssertEqual(postTitleWeight(1), .semibold)
        XCTAssertEqual(postTitleWeight(2), .regular)
    }
}
