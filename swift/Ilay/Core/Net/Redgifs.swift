import Foundation

// RedGifs links point at a web page, not a playable file. Their public API
// hands out an anonymous temporary token, which then resolves a clip id to
// its HD (with sound) / SD mp4.
actor Redgifs {
    static let shared = Redgifs()

    private let session = URLSession(configuration: Http.configuration(timeout: 8))
    private var token: String?
    /// Resolved clips by id: (HD, SD) and when, so a feed scrolled back and forth asks once.
    /// Not for good: the addresses are signed for the token's network and stop working.
    private var resolved: [String: (hd: String?, sd: String?, at: Date)] = [:]
    private let keepSeconds: TimeInterval = 2 * 60 * 60

    /// Drops `url`'s resolved addresses (they stopped playing), so the next `resolve` asks
    /// again, with a new token: the old one may be for another network.
    func forget(_ url: String) {
        if let id = Redgifs.id(url) { resolved[id] = nil }
        token = nil
    }

    /// The clip id in a RedGifs URL (`/watch/<id>`, `/ifr/<id>`, `i.redgifs.com/i/<id>.jpg`).
    nonisolated static func id(_ url: String) -> String? {
        guard let u = URL(string: url), u.host?.lowercased().hasSuffix("redgifs.com") == true else { return nil }
        let segs = u.segments
        guard segs.count >= 2, ["watch", "ifr", "i"].contains(segs[0]) else { return nil }
        return segs[1].substringBefore(".").substringBefore("-").lowercased().nilIfEmpty
    }

    /// The best playable mp4 for a RedGifs URL, or nil if it can't be resolved.
    /// Both files carry the clip's sound; `hd` false picks the smaller mobile one,
    /// for the feed (#310). Reddit's own copy of the clip is silent.
    func resolve(_ url: String, hd: Bool = true) async -> String? {
        guard let id = Redgifs.id(url) else { return nil }
        let r: (hd: String?, sd: String?)?
        if let done = resolved[id], Date().timeIntervalSince(done.at) < keepSeconds {
            r = (done.hd, done.sd)
        } else if let running = lookups[id] {
            r = await running.value
        } else {
            // The feed card and the full-screen viewer often ask for the same clip at
            // once: one lookup (and one token) for both.
            let task = Task { await lookup(id) }
            lookups[id] = task
            r = await task.value
            lookups[id] = nil
        }
        guard let r else { return nil }
        // Some HD files are more than a phone can decode ("format isn't supported", #469)
        // while the feed plays the SD one: the players fall back to it, same sound.
        if hd, let h = r.hd, let s = r.sd { VideoFallbacks.remember(h, [s]) }
        return hd ? r.hd ?? r.sd : r.sd ?? r.hd
    }

    private var lookups: [String: Task<(hd: String?, sd: String?)?, Never>] = [:]

    /// (HD, SD) for clip `id`. A slow or refused moment (a dropped connection, a 429 or a
    /// 5xx) is tried again: giving up played Reddit's silent copy instead (#323). An
    /// expired token (temporary ones last a day, tied to the network) gets a fresh one.
    private func lookup(_ id: String) async -> (hd: String?, sd: String?)? {
        for attempt in 0..<3 {
            if attempt > 0 { try? await Task.sleep(for: .milliseconds(600 * attempt)) }
            do {
                var t = token
                if t == nil {
                    let res = try await session.send(URLRequest(url: URL(string: "https://api.redgifs.com/v2/auth/temporary")!))
                    guard (200..<300).contains(res.status) else { continue }
                    t = try AppJson.parse(res.body)["token"].str()
                    token = t
                }
                guard let t else { continue }
                var req = URLRequest(url: URL(string: "https://api.redgifs.com/v2/gifs/\(id)")!)
                req.setValue("Bearer \(t)", forHTTPHeaderField: "Authorization")
                let res = try await session.send(req)
                if res.status == 401 {
                    token = nil
                    continue
                }
                if res.status == 429 || res.status >= 500 { continue }
                guard (200..<300).contains(res.status) else { return nil } // Gone, or never was.
                let urls = try AppJson.parse(res.body)["gif"]["urls"]
                let h = urls["hd"].str(), s = urls["sd"].str()
                guard h != nil || s != nil else { return nil }
                resolved[id] = (h, s, Date())
                return (h, s)
            } catch {
                continue
            }
        }
        return nil
    }
}
