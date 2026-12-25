import XCTest
@testable import Ilay

/// Port of Kotlin's VideoFallbacksTest (#371). Android's chain has Reddit's DASH manifest
/// too; AVPlayer doesn't play it, so here the plain mp4 follows the HLS playlist.
final class VideoFallbacksTests: XCTestCase {
    override func tearDown() { VideoFallbacks.clear() }

    private let hls = "https://v.redd.it/abc/HLSPlaylist.m3u8?a=1&v=1&f=sd"
    private let mp4 = "https://v.redd.it/abc/CMAF_720.mp4?source=fallback"
    private let other = "https://v.redd.it/abc/CMAF_480.mp4?source=fallback"

    func testTriesTheOtherAddressesInOrderThenGivesUp() {
        VideoFallbacks.remember(hls, [mp4, other])
        XCTAssertEqual(VideoFallbacks.next(hls, hls), mp4)
        XCTAssertEqual(VideoFallbacks.next(hls, mp4), other)
        XCTAssertNil(VideoFallbacks.next(hls, other))
    }

    func testSkipsRepeatsBlanksAndTheFirstAddressItself() {
        VideoFallbacks.remember(hls, [hls, mp4, mp4, " "])
        XCTAssertEqual(VideoFallbacks.next(hls, hls), mp4)
        XCTAssertNil(VideoFallbacks.next(hls, mp4))
    }

    func testNothingKnownMeansNoFallback() {
        XCTAssertNil(VideoFallbacks.next(hls, hls))
        VideoFallbacks.remember(hls, [mp4])
        // An address that isn't one of this video's.
        XCTAssertNil(VideoFallbacks.next(hls, "https://elsewhere/x.mp4"))
    }

    func testAPostsStreamFallsBackToItsPlainMp4() {
        var p = Post(
            id: "a", fullname: "t3_a", title: "t", subreddit: "pics", subredditPrefixed: "r/pics", author: "a",
            score: 1, numComments: 0, upvoteRatio: 1, createdUtc: 0, permalink: "/p/a", url: "https://v.redd.it/abc", domain: "v.redd.it", type: .video
        )
        p.hlsUrl = hls
        p.fallbackVideoUrl = mp4
        XCTAssertEqual(postVideoUrl(p), hls)
        XCTAssertEqual(VideoFallbacks.next(hls, hls), mp4)
    }
}
