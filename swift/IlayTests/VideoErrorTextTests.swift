import AVFoundation
import XCTest
@testable import Ilay

/// #371: a failed video says what happened, not always "format isn't supported".
final class VideoErrorTextTests: XCTestCase {
    func testRefusedByReddit() {
        let http = NSError(domain: "CoreMediaErrorDomain", code: -12660, userInfo: [NSLocalizedDescriptionKey: "HTTP 403: Forbidden"])
        let wrapped = NSError(domain: AVFoundationErrorDomain, code: AVError.Code.unknown.rawValue, userInfo: [NSUnderlyingErrorKey: http])
        XCTAssertTrue(videoErrorText(wrapped).hasPrefix("Reddit didn't let Ilay load"))
    }

    func testOffline() {
        XCTAssertTrue(videoErrorText(URLError(.notConnectedToInternet)).hasPrefix("Couldn't load this video"))
    }

    func testFormat() {
        let e = NSError(domain: AVFoundationErrorDomain, code: AVError.Code.decoderNotFound.rawValue)
        XCTAssertTrue(videoErrorText(e).contains("format isn't supported"))
    }

    func testUnknown() {
        XCTAssertEqual(videoErrorText(nil), "This video couldn't be played in the app.")
        XCTAssertEqual(videoErrorText(NSError(domain: "x", code: 1)), "This video couldn't be played in the app.")
    }
}
