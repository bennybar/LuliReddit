import Foundation

/// Double tap to seek in the full-screen video (#379), as video players do: the left
/// third goes back, the right third forward, the middle zooms as before.
enum TapZone: Equatable {
    case back, middle, forward

    init(x: Double, width: Double) {
        if width <= 0 { self = .middle }
        else if x < width / 3 { self = .back }
        else if x > width * 2 / 3 { self = .forward }
        else { self = .middle }
    }
}

/// The "−10 s" / "+10 s" shown on that side: `seconds` is the total of the taps in a row.
struct SeekFlash: Equatable {
    let zone: TapZone
    let seconds: Int
    let at: Date
}

let seekStepSeconds = 10
/// Taps closer together than this, on the same side, add up (10, 20, 30 s).
let seekChain: TimeInterval = 0.8

/// The flash after one more seek in `zone` at `now`.
func nextSeek(_ prev: SeekFlash?, _ zone: TapZone, now: Date) -> SeekFlash {
    if let prev, prev.zone == zone, now.timeIntervalSince(prev.at) <= seekChain {
        return SeekFlash(zone: zone, seconds: prev.seconds + seekStepSeconds, at: now)
    }
    return SeekFlash(zone: zone, seconds: seekStepSeconds, at: now)
}

/// Whether a single tap at `now` in `zone` carries on a run of seeks (instead of toggling the controls).
func continuesSeek(_ prev: SeekFlash?, _ zone: TapZone, now: Date) -> Bool {
    guard let prev, zone != .middle else { return false }
    return prev.zone == zone && now.timeIntervalSince(prev.at) <= seekChain
}
