import AVFoundation
import UIKit

/// A comment video's shape (width / height) and first frame, when it could be read.
struct VideoStill {
    let aspect: CGFloat
    let frame: UIImage?
}

/// A still for a video uploaded into a comment (#385). Reddit sends nothing about these but the
/// `reddit.com/link/…/video/<id>/player` link in the text: no size, no thumbnail. The video's
/// DASH manifest has its size and its mp4s; the first frame is read from the smallest of them
/// (only its start is downloaded). Kept for the session.
@MainActor
enum CommentVideoStills {
    private static let cache: NSCache<NSString, Box> = {
        let c = NSCache<NSString, Box>()
        c.countLimit = 40
        return c
    }()

    private final class Box {
        let still: VideoStill
        init(_ still: VideoStill) { self.still = still }
    }

    static func cached(_ id: String) -> VideoStill? { cache.object(forKey: id as NSString)?.still }

    /// The still for v.redd.it video `id`, or nil when its manifest can't be read.
    static func load(_ id: String) async -> VideoStill? {
        if let hit = cached(id) { return hit }
        let base = "https://v.redd.it/\(id)"
        guard let url = URL(string: "\(base)/DASHPlaylist.mpd"),
              let (data, response) = try? await Http.session.data(from: url),
              (response as? HTTPURLResponse)?.statusCode == 200,
              let manifest = String(data: data, encoding: .utf8) else { return nil }
        let reps = dashVideoRepresentations(manifest)
        guard let largest = reps.max(by: { $0.width * $0.height < $1.width * $1.height }) else { return nil }
        // The smallest file that still makes a sharp enough card.
        let source = reps.sorted { $0.height < $1.height }.first { min($0.width, $0.height) >= 270 } ?? largest
        var frame: UIImage?
        if let file = URL(string: "\(base)/\(source.file)") {
            let generator = AVAssetImageGenerator(asset: AVURLAsset(url: file))
            generator.appliesPreferredTrackTransform = true
            generator.maximumSize = CGSize(width: 720, height: 720)
            frame = (try? await generator.image(at: .zero).image).map(UIImage.init(cgImage:))
        }
        let still = VideoStill(aspect: CGFloat(largest.width) / CGFloat(largest.height), frame: frame)
        cache.setObject(Box(still), forKey: id as NSString)
        return still
    }
}

struct DashRepresentation: Equatable {
    let width: Int
    let height: Int
    let file: String
}

/// A DASH manifest's video representations (those with a size), in file order.
func dashVideoRepresentations(_ manifest: String) -> [DashRepresentation] {
    guard let rep = try? Regex(#"<Representation\b([^>]*)>\s*<BaseURL>([^<]+)</BaseURL>"#) else { return [] }
    func attr(_ attrs: Substring, _ name: String) -> Int? {
        guard let re = try? Regex("\\b\(name)=\"(\\d+)\""),
              let m = attrs.firstMatch(of: re), let s = m.output[1].substring else { return nil }
        return Int(s)
    }
    return manifest.matches(of: rep).compactMap { m in
        guard let attrs = m.output[1].substring, let file = m.output[2].substring,
              let w = attr(attrs, "width"), let h = attr(attrs, "height"), w > 0, h > 0 else { return nil }
        return DashRepresentation(width: w, height: h, file: file.trimmingCharacters(in: .whitespaces))
    }
}
