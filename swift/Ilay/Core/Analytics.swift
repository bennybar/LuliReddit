import Foundation
import MetricKit
import UIKit

/// Anonymous usage stats and crash reports, sent to our own Countly server
/// (countly.ibarak.org) with plain HTTP — no SDK, no ad ids, no account.
/// Off with Settings → About → Send anonymous usage stats: then nothing is
/// sent and anything waiting is dropped.
///
/// What's sent: sessions; the screen names used (never which post, community
/// or person); a few events (counts in coarse buckets); errors as kinds and
/// address templates ("/r/{sub}/hot"); load times; crashes (MetricKit's, and
/// uncaught exceptions), with links and names masked. The country is the
/// phone's region only: the server isn't given the IP to place it. One user
/// property: login_method (website, api or logged_out), never the username or
/// any account id.
@MainActor
enum Analytics {
    private static let flushEvery: Duration = .seconds(60)
    private static let batch = 50

    private static var started = false
    private static var queue: CountlyQueue!
    private static var crashFile: URL!
    private static var deviceId = ""
    private static var country: String?
    private static var metrics: [String: String] = [:]

    private static var events: [JsonElement] = []
    private static var sessionMark: Date? // the last session report; nil: no session
    private static var ticker: Task<Void, Never>?
    private static var flushing = false
    private static let errors = CountlyThrottle(perKey: 3, total: 30)
    private static let nonFatals = CountlyThrottle(perKey: 1, total: 5)
    private static var crashSubscriber: CrashSubscriber?

    private static var on: Bool { started && app.settings.value.analytics }

    /// At launch (not in unit tests): crash handlers, and last run's crash report.
    static func start() {
        guard !started, !isRunningTests else { return }
        let dir = (FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask).first ?? FileManager.default.temporaryDirectory)
        try? FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
        queue = CountlyQueue(file: dir.appendingPathComponent("countly_queue.jsonl"), cap: 300)
        crashFile = dir.appendingPathComponent("countly_crash.json")
        // A random id for this install, not tied to the Reddit account.
        let defaults = UserDefaults.standard
        if let id = defaults.string(forKey: "ilayAnalyticsDeviceId") {
            deviceId = id
        } else {
            #if DEBUG
            deviceId = "test-" + UUID().uuidString
            #else
            deviceId = UUID().uuidString
            #endif
            defaults.set(deviceId, forKey: "ilayAnalyticsDeviceId")
        }
        country = Locale.current.region?.identifier
        let screen = UIScreen.main.nativeBounds
        metrics = [
            "_os": "iOS",
            "_os_version": UIDevice.current.systemVersion,
            "_device": Countly.deviceModel(),
            "_resolution": "\(Int(screen.width))x\(Int(screen.height))",
            "_locale": Locale.current.identifier,
            "_app_version": RedditConstants.appVersion,
        ]
        started = true

        // Uncaught Objective-C exceptions: written now, sent on the next launch.
        crashContext = CrashContext(path: crashFile.path, appVersion: RedditConstants.appVersion, appBuild: RedditConstants.appBuild,
                                    osVersion: UIDevice.current.systemVersion, device: Countly.deviceModel())
        NSSetUncaughtExceptionHandler { exception in writeExceptionReport(exception) }
        // Swift traps, signals, watchdog kills: MetricKit reports them on a later launch.
        let subscriber = CrashSubscriber()
        crashSubscriber = subscriber
        MXMetricManager.shared.add(subscriber)

        if !app.settings.value.analytics { clearAll() }
        #if DEBUG
        // A deliberate crash to test the reports: launched with -IlayTestCrash (Debug builds only).
        if ProcessInfo.processInfo.arguments.contains("-IlayTestCrash") {
            DispatchQueue.main.asyncAfter(deadline: .now() + 3) {
                NSException(name: .internalInconsistencyException, reason: "Ilay test crash (debug build)").raise()
            }
        }
        #endif
    }

    /// Turned off: everything waiting goes, crash reports included.
    static func clearAll() {
        guard started else { return }
        events.removeAll()
        queue.clear()
        try? FileManager.default.removeItem(at: crashFile)
    }

    private static func base(_ now: Date = .now) -> [(String, String)] {
        Countly.base(deviceId: deviceId, countryCode: country, sdk: "ilay-ios", appVersion: RedditConstants.appVersion, now: now)
    }

    // MARK: - Sessions

    /// The app came to the screen (scene active).
    static func foreground() {
        guard on, sessionMark == nil else { return }
        // Last run's exception first, so it's in this session's batch.
        if let data = try? Data(contentsOf: crashFile), case .object(let crash)? = try? AppJson.parse(data) {
            let at = (try? FileManager.default.attributesOfItem(atPath: crashFile.path)[.modificationDate] as? Date) ?? .now
            queue.add(Countly.crash(base(at), crash))
        }
        try? FileManager.default.removeItem(at: crashFile)
        queue.add(Countly.beginSession(base(), metrics: metrics))
        sessionMark = .now
        errors.reset()
        nonFatals.reset()
        firstView = true
        switchView()
        ticker?.cancel()
        ticker = Task {
            while !Task.isCancelled {
                await flush()
                try? await Task.sleep(for: flushEvery)
                if Task.isCancelled { break }
                if let mark = sessionMark, on {
                    queue.add(Countly.sessionDuration(base(), seconds: Int(Date.now.timeIntervalSince(mark))))
                    sessionMark = .now
                }
            }
        }
    }

    /// The app left the screen (scene in the background).
    static func background() {
        ticker?.cancel()
        ticker = nil
        guard on, let mark = sessionMark else { return }
        endView()
        queueEvents()
        queue.add(Countly.endSession(base(), seconds: Int(Date.now.timeIntervalSince(mark))))
        sessionMark = nil
        // A moment in the background to send it.
        let task = UIApplication.shared.beginBackgroundTask(withName: "analytics")
        Task {
            await flush()
            UIApplication.shared.endBackgroundTask(task)
        }
    }

    // The events so far become one request in the queue (on disk).
    private static func queueEvents() {
        guard !events.isEmpty else { return }
        queue.add(Countly.events(base(), events))
        events.removeAll()
    }

    /// Sends what's queued, in batches; whatever fails waits for the next try.
    private static func flush() async {
        guard on, !flushing else { return }
        queueEvents()
        flushing = true
        defer { flushing = false }
        while true {
            let requests = queue.peek(batch)
            if requests.isEmpty { break }
            var req = URLRequest(url: URL(string: "\(Countly.server)/i/bulk")!)
            req.httpMethod = "POST"
            req.setValue("application/x-www-form-urlencoded", forHTTPHeaderField: "Content-Type")
            req.httpBody = Data(Countly.bulkBody(requests).utf8)
            let status = (try? await Http.session.send(req))?.status ?? -1
            #if DEBUG
            print("Countly: bulk of \(requests.count): HTTP \(status)")
            #endif
            if status != 200 { break }
            queue.drop(requests.count)
        }
    }

    // MARK: - Events

    /// Records an anonymous event.
    static func track(_ event: String, _ props: JsonObject = [:]) {
        guard on else { return }
        events.append(Countly.event(event, segmentation: props, now: .now))
        if events.count >= 20 { queueEvents() }
    }

    /// How this install is signed in: website, api, or logged_out (browsing without an account too).
    static func loginMethod() async -> String {
        let username = await app.secureStore.username()
        return (username ?? "").isEmpty ? "logged_out" : await app.secureStore.authMode() == "web" ? "website" : "api"
    }

    /// [method] as the install's login_method user property: Countly's Users view
    /// then counts installs per sign-in method, where app_started counts starts.
    static func setLoginMethod(_ method: String) {
        guard on else { return }
        queue.add(Countly.userDetails(base(), custom: ["login_method": method]))
    }

    // MARK: - Errors

    /// A Reddit request failed: its address as a template, the HTTP status (0: no connection).
    nonisolated static func apiError(url: URL, status: Int) {
        let endpoint = Countly.endpointTemplate(url.path)
        let kind = status == 0 ? "network" : status == 429 ? "rate_limit" : "http"
        Task { @MainActor in
            guard on, errors.allow("api|\(endpoint)|\(status)") else { return }
            track("api_error", ["endpoint": .string(endpoint), "status": .int(status), "kind": .string(kind)])
        }
    }

    /// An image or video didn't load: only which kind of host it was on.
    nonisolated static func mediaError(host: String?, type: String) {
        let kind = Countly.mediaHostKind(host)
        Task { @MainActor in
            guard on, errors.allow("media|\(kind)|\(type)") else { return }
            track("media_error", ["host": .string(kind), "type": .string(type)])
        }
    }

    /// An AI or translation service answered with an error ([status] 0: no answer).
    nonisolated static func aiError(baseUrl: String, status: Int, feature: String) {
        let provider = Countly.providerHost(baseUrl)
        Task { @MainActor in
            guard on, errors.allow("ai|\(provider)|\(status)|\(feature)") else { return }
            track("ai_error", ["provider": .string(provider), "status": .int(status), "feature": .string(feature)])
        }
    }

    /// Something went wrong that shouldn't: sent as a non-fatal crash, once per kind a session.
    static func nonFatal(_ error: Error) {
        let name = String(reflecting: type(of: error))
        guard on, nonFatals.allow(name) else { return }
        var crash = crashBase()
        crash["_name"] = .string(Countly.scrub("\(name): \(error)").prefix(300).description)
        crash["_error"] = .string(Countly.scrub("\(name): \(error)\n" + Thread.callStackSymbols.joined(separator: "\n")).prefix(12_000).description)
        crash["_nonfatal"] = .bool(true)
        queue.add(Countly.crash(base(), crash))
    }

    /// A crash MetricKit reported (from an earlier run).
    fileprivate static func metricKitCrash(_ name: String, _ error: String, at: Date) {
        guard on else { return }
        var crash = crashBase()
        crash["_name"] = .string(name)
        crash["_error"] = .string(String(error.prefix(60_000)))
        crash["_nonfatal"] = .bool(false)
        crash["_custom"] = ["source": "metrickit", "build": buildKind]
        queue.add(Countly.crash(base(at), crash))
    }

    private static var buildKind: JsonElement {
        #if DEBUG
        "debug"
        #else
        "release"
        #endif
    }

    private static func crashBase() -> JsonObject {
        var c = JsonObject()
        c["_os"] = "iOS"
        c["_os_version"] = .string(UIDevice.current.systemVersion)
        c["_device"] = .string(Countly.deviceModel())
        c["_app_version"] = .string(RedditConstants.appVersion)
        c["_app_build"] = .string(RedditConstants.appBuild)
        c["_run"] = .int(Int(Countly.processStart().map { Date.now.timeIntervalSince($0) } ?? 0))
        c["_background"] = .bool(sessionMark == nil)
        if let shownView { c["_view"] = .string(shownView) }
        c["_custom"] = ["build": buildKind]
        return c
    }

    // MARK: - Performance

    private static var coldStartDone = false
    private static var feedReadyDone = false

    private static func sinceProcessStart() -> Int? {
        Countly.processStart().map { Int(Date.now.timeIntervalSince($0) * 1000) }
    }

    /// The first screen is up, after the app process started.
    static func firstFrameDrawn() {
        guard !coldStartDone else { return }
        coldStartDone = true
        // Only a launch: the process may have started earlier in the background.
        if let ms = sinceProcessStart(), (0...30_000).contains(ms) { timed("cold_start", ms) }
    }

    /// A feed's first posts are on screen, the first time since the app started.
    static func feedShown() {
        guard !feedReadyDone else { return }
        feedReadyDone = true
        if let ms = sinceProcessStart(), (0...60_000).contains(ms) { timed("feed_ready", ms) }
    }

    /// A thread finished loading in [ms].
    nonisolated static func threadLoaded(ms: Int) {
        Task { @MainActor in timed("thread_load", ms) }
    }

    private static func timed(_ key: String, _ ms: Int) {
        guard on else { return }
        events.append(Countly.event(key, segmentation: ["bucket": .string(Countly.durationBucket(ms))], now: .now, dur: Double(ms) / 1000))
    }

    // MARK: - Views

    private static var screenName: String?
    private static var shownView: String?
    private static var viewStart = Date.now
    private static var firstView = true

    /// The screen shown, by its kind only ("Subreddit", "Post", "Explore"), never what's on it.
    static func screen(_ name: String?) {
        screenName = name
        switchView()
    }

    private static func switchView() {
        guard sessionMark != nil, screenName != shownView else { return }
        endView()
        shownView = screenName
        viewStart = .now
    }

    // One view event when a screen is left: counts the visit and its time on screen.
    private static func endView() {
        guard let name = shownView else { return }
        shownView = nil
        guard on else { return }
        var seg: JsonObject = ["name": .string(name), "segment": "iOS", "visit": 1]
        if firstView { seg["start"] = 1 }
        firstView = false
        events.append(Countly.event("[CLY]_view", segmentation: seg, now: .now, dur: Date.now.timeIntervalSince(viewStart)))
    }

    // MARK: - Posts opened

    // Posts opened since the app last went to the background: sent as one
    // event per visit instead of one per post, to keep the event count low.
    private static var postsOpened = 0

    static func postOpened() { postsOpened += 1 }

    /// The app went to the background: sends this visit's posts-opened count.
    static func flushPostsOpened() {
        let n = postsOpened
        postsOpened = 0
        if n > 0 { track("posts_opened", ["count": .string(bucket(n, 1, 5, 20))]) }
    }

    /// [n] as a coarse range, e.g. bucket(3, 1, 5, 20) = "2-5"; [edges] ascending.
    nonisolated static func bucket(_ n: Int, _ edges: Int...) -> String {
        var low = 0
        for e in edges {
            if n <= e { return low + 1 >= e ? "\(e)" : "\(low + 1)-\(e)" }
            low = e
        }
        return "\(low + 1)+"
    }
}

// MARK: - Crash capture

/// What an uncaught-exception report needs, set at launch: the handler can't capture anything.
private struct CrashContext {
    let path: String
    let appVersion: String
    let appBuild: String
    let osVersion: String
    let device: String
}

nonisolated(unsafe) private var crashContext: CrashContext?

private func writeExceptionReport(_ exception: NSException) {
    guard let ctx = crashContext else { return }
    let name = Countly.scrub("\(exception.name.rawValue): \(exception.reason ?? "")")
    let report: [String: Any] = [
        "_os": "iOS",
        "_os_version": ctx.osVersion,
        "_device": ctx.device,
        "_app_version": ctx.appVersion,
        "_app_build": ctx.appBuild,
        "_name": String(name.prefix(300)),
        "_error": String(Countly.scrub(name + "\n" + exception.callStackSymbols.joined(separator: "\n")).prefix(12_000)),
        "_nonfatal": false,
        "_custom": ["source": "exception"],
    ]
    if let data = try? JSONSerialization.data(withJSONObject: report) {
        try? data.write(to: URL(fileURLWithPath: ctx.path), options: .atomic)
    }
}

/// MetricKit's crash diagnostics (delivered on a later launch) as Countly crash reports.
private final class CrashSubscriber: NSObject, MXMetricManagerSubscriber {
    func didReceive(_ payloads: [MXDiagnosticPayload]) {
        var crashes: [(String, String, Date)] = []
        for payload in payloads {
            for c in payload.crashDiagnostics ?? [] {
                let signal = c.signal.map { "signal \($0)" } ?? ""
                let type = c.exceptionType.map { "exception type \($0)" } ?? ""
                let name = [c.terminationReason ?? "", type, signal].filter { !$0.isEmpty }.joined(separator: ", ")
                let stack = String(decoding: c.callStackTree.jsonRepresentation(), as: UTF8.self)
                crashes.append((Countly.scrub(name.isEmpty ? "Crash" : name), stack, payload.timeStampEnd))
            }
        }
        guard !crashes.isEmpty else { return }
        Task { @MainActor in
            for (name, stack, at) in crashes { Analytics.metricKitCrash(name, stack, at: at) }
        }
    }
}

// MARK: - Countly's write API

/// Countly's write API (our own server, countly.ibarak.org), built by hand — no
/// Countly SDK, which tracker scanners flag. Plain and testable; `Analytics` does
/// the timing and sending. Each request is a flat object of Countly's /i
/// parameters (nested ones as JSON strings, as the SDKs send them), queued and
/// sent in batches to /i/bulk.
enum Countly {
    static let server = "https://countly.ibarak.org"
    static let appKey = "94c4d8e5d52ca17bd39538db857056e8061ed55a"

    /// Countly finds a city from the sender's IP unless told otherwise: every request
    /// carries this address instead, which matches no location, so the only place data
    /// is the phone's own region (`base`'s country_code).
    static let noIp = "0.0.0.0"

    /// The fields every request carries. [countryCode]: the phone's region, e.g. "IL" (none: omitted).
    static func base(deviceId: String, countryCode: String?, sdk: String, appVersion: String, now: Date, timeZone: TimeZone = .current) -> [(String, String)] {
        var cal = Calendar(identifier: .gregorian)
        cal.timeZone = timeZone
        var out: [(String, String)] = [
            ("app_key", appKey),
            ("device_id", deviceId),
            ("timestamp", String(Int64(now.timeIntervalSince1970 * 1000))),
            ("hour", String(cal.component(.hour, from: now))),
            ("dow", String(cal.component(.weekday, from: now) - 1)), // Sunday = 0
            ("tz", String(timeZone.secondsFromGMT(for: now) / 60)),
            ("sdk_name", sdk),
            ("sdk_version", appVersion),
            ("ip_address", noIp),
        ]
        if let cc = countryCode?.uppercased(), cc.count == 2, cc.allSatisfy({ $0.isASCII && $0.isLetter }) {
            out.append(("country_code", cc))
        }
        return out
    }

    /// A session starts: with the device [metrics] (Countly only reads them here).
    static func beginSession(_ base: [(String, String)], metrics: [String: String]) -> JsonObject {
        var m = JsonObject()
        for (k, v) in metrics.sorted(by: { $0.key < $1.key }) { m[k] = .string(v) }
        return request(base + [("begin_session", "1"), ("metrics", JsonElement.object(m).encoded())])
    }

    /// [seconds] more of the running session.
    static func sessionDuration(_ base: [(String, String)], seconds: Int) -> JsonObject {
        request(base + [("session_duration", String(seconds))])
    }

    /// The session ends, with its last [seconds].
    static func endSession(_ base: [(String, String)], seconds: Int) -> JsonObject {
        request(base + [("end_session", "1"), ("session_duration", String(seconds))])
    }

    static func events(_ base: [(String, String)], _ events: [JsonElement]) -> JsonObject {
        request(base + [("events", JsonElement.array(events).encoded())])
    }

    static func crash(_ base: [(String, String)], _ crash: JsonObject) -> JsonObject {
        request(base + [("crash", JsonElement.object(crash).encoded())])
    }

    /// Sets custom user properties of this install (Countly's Users view counts installs by them).
    static func userDetails(_ base: [(String, String)], custom: [String: String]) -> JsonObject {
        var c = JsonObject()
        for (k, v) in custom { c[k] = .string(v) }
        return request(base + [("user_details", JsonElement.object(["custom": .object(c)]).encoded())])
    }

    /// One event; [dur] in seconds.
    static func event(_ key: String, segmentation: JsonObject = [:], now: Date, dur: Double? = nil, count: Int = 1, timeZone: TimeZone = .current) -> JsonElement {
        var cal = Calendar(identifier: .gregorian)
        cal.timeZone = timeZone
        var e = JsonObject()
        e["key"] = .string(key)
        e["count"] = .int(count)
        if let dur { e["dur"] = .double(dur) }
        e["timestamp"] = .int(Int(now.timeIntervalSince1970 * 1000))
        e["hour"] = .int(cal.component(.hour, from: now))
        e["dow"] = .int(cal.component(.weekday, from: now) - 1)
        var seg = JsonObject()
        for k in segmentation.keys where segmentation[k] != .null { seg[k] = segmentation[k] }
        if !seg.isEmpty { e["segmentation"] = .object(seg) }
        return .object(e)
    }

    static func request(_ params: [(String, String)]) -> JsonObject {
        var o = JsonObject()
        for (k, v) in params { o[k] = .string(v) }
        return o
    }

    /// The form body of one /i/bulk call.
    static func bulkBody(_ requests: [JsonObject]) -> String {
        "app_key=" + enc(appKey) + "&requests=" + enc(JsonElement.array(requests.map(JsonElement.object)).encoded())
    }

    private static func enc(_ s: String) -> String {
        var allowed = CharacterSet.alphanumerics
        allowed.insert(charactersIn: "-._~")
        return s.addingPercentEncoding(withAllowedCharacters: allowed) ?? s
    }

    // MARK: Privacy

    // The segment after one of these names someone or something: kept as a placeholder.
    private static let named = ["r": "{sub}", "u": "{user}", "user": "{user}", "m": "{multi}",
                                "comments": "{id}", "by_id": "{ids}", "duplicates": "{id}"]

    /// A Reddit API path as a template, with no names, ids or query in it:
    /// "/r/pics/comments/abc12/title" → "/r/{sub}/comments/{id}/{slug}".
    static func endpointTemplate(_ path: String) -> String {
        let segs = path.split(separator: "?").first.map { $0.split(separator: "/").map(String.init) } ?? []
        var out: [String] = []
        for (i, s) in segs.enumerated() where out.count < 6 {
            let prev = out.last
            if prev == "{id}", i >= 2, segs[i - 2] == "comments" {
                out.append("{slug}")
            } else if let prev, let placeholder = named[prev] {
                out.append(placeholder)
            } else if i + 1 < segs.count, segs[i + 1].hasPrefix("post_requirements") {
                // /api/v1/<community>/post_requirements: the name comes before, not after.
                out.append("{sub}")
            } else if looksLikeId(s) {
                out.append("{id}")
            } else if s.count > 40 {
                out.append("{x}")
            } else {
                out.append(s.lowercased())
            }
        }
        return "/" + out.joined(separator: "/")
    }

    // Reddit ids (t3_abc12, abc12) and other hashes: letters with digits.
    private static func looksLikeId(_ s: String) -> Bool {
        if s.range(of: "^t[0-9]_[a-z0-9]+$", options: .regularExpression) != nil { return true }
        return s.count >= 5 && s.contains(where: \.isNumber)
            && s.allSatisfy { $0.isLetter || $0.isNumber || $0 == "_" || $0 == "-" || $0 == "," }
    }

    /// What kind of host a media file came from, never the address itself.
    static func mediaHostKind(_ host: String?) -> String {
        guard var h = host?.lowercased() else { return "unknown" }
        if h.hasPrefix("www.") { h.removeFirst(4) }
        switch true {
        case h == "i.redd.it": return "reddit_image"
        case h == "preview.redd.it" || h == "external-preview.redd.it": return "reddit_preview"
        case h == "v.redd.it": return "reddit_video"
        case h.hasSuffix("redditmedia.com") || h.hasSuffix("redditstatic.com"): return "reddit_static"
        case h.hasSuffix("imgur.com"): return "imgur"
        case h.hasSuffix("redgifs.com"): return "redgifs"
        case h.hasSuffix("giphy.com"): return "giphy"
        case h.hasSuffix("youtube.com") || h == "youtu.be" || h.hasSuffix("ytimg.com"): return "youtube"
        default: return "other"
        }
    }

    /// The host of an AI service's address (api.groq.com), the only part of it reported.
    static func providerHost(_ baseUrl: String) -> String {
        let rest = baseUrl.range(of: "://").map { String(baseUrl[$0.upperBound...]) } ?? baseUrl
        let host = rest.split(separator: "/").first.map(String.init) ?? ""
        let bare = host.split(separator: ":").first.map(String.init) ?? ""
        return bare.isEmpty ? "unknown" : bare.lowercased()
    }

    /// Text from an error for a crash report, without what could name the user or
    /// what they read: links, r/ and u/ names, and Reddit ids are masked.
    static func scrub(_ text: String) -> String {
        text.replacingOccurrences(of: "https?://\\S+", with: "<url>", options: .regularExpression)
            .replacingOccurrences(of: "(?<![A-Za-z0-9])(/?[ru])/[A-Za-z0-9_-]+", with: "$1/<name>", options: .regularExpression)
            .replacingOccurrences(of: "\\bt[0-9]_[a-z0-9]+\\b", with: "<id>", options: .regularExpression)
    }

    /// [ms] as a coarse range for a segmentation, e.g. "1-2s".
    static func durationBucket(_ ms: Int) -> String {
        switch ms {
        case ..<500: "<0.5s"
        case ..<1_000: "0.5-1s"
        case ..<2_000: "1-2s"
        case ..<4_000: "2-4s"
        case ..<8_000: "4-8s"
        default: "8s+"
        }
    }

    /// The phone model's identifier ("iPhone18,1"); the simulator's own name for itself there.
    static func deviceModel() -> String {
        var info = utsname()
        uname(&info)
        return withUnsafeBytes(of: &info.machine) { raw in
            String(decoding: raw.prefix(while: { $0 != 0 }), as: UTF8.self)
        }
    }

    /// When this app process started (for load times).
    static func processStart() -> Date? {
        var info = kinfo_proc()
        var size = MemoryLayout<kinfo_proc>.stride
        var mib: [Int32] = [CTL_KERN, KERN_PROC, KERN_PROC_PID, getpid()]
        guard sysctl(&mib, 4, &info, &size, nil, 0) == 0 else { return nil }
        let t = info.kp_proc.p_un.__p_starttime
        return Date(timeIntervalSince1970: Double(t.tv_sec) + Double(t.tv_usec) / 1_000_000)
    }
}

/// At most [perKey] reports of each kind and [total] in all, per session, so a
/// broken screen retrying in a loop can't flood the server.
final class CountlyThrottle: @unchecked Sendable {
    private let perKey: Int
    private let total: Int
    private var counts: [String: Int] = [:]
    private var sum = 0
    private let lock = NSLock()

    init(perKey: Int, total: Int) {
        self.perKey = perKey
        self.total = total
    }

    func allow(_ key: String) -> Bool {
        lock.withLock {
            guard sum < total, (counts[key] ?? 0) < perKey else { return false }
            counts[key, default: 0] += 1
            sum += 1
            return true
        }
    }

    func reset() {
        lock.withLock {
            counts.removeAll()
            sum = 0
        }
    }
}

/// Requests waiting to be sent, one JSON object per line in [file]; at most [cap]
/// (the oldest go first), so a long time offline can't fill the disk.
final class CountlyQueue: @unchecked Sendable {
    private let file: URL
    private let cap: Int
    private let lock = NSLock()

    init(file: URL, cap: Int) {
        self.file = file
        self.cap = cap
    }

    func add(_ request: JsonObject) {
        lock.withLock { write(Array((read() + [JsonElement.object(request).encoded()]).suffix(cap))) }
    }

    func peek(_ n: Int) -> [JsonObject] {
        lock.withLock {
            read().prefix(n).compactMap { line in
                if case .object(let o)? = try? AppJson.parse(Data(line.utf8)) { return o }
                return nil
            }
        }
    }

    /// Removes the first [n], once they were sent.
    func drop(_ n: Int) {
        lock.withLock { write(Array(read().dropFirst(n))) }
    }

    func clear() {
        lock.withLock { _ = try? FileManager.default.removeItem(at: file) }
    }

    var count: Int { lock.withLock { read().count } }

    private func read() -> [String] {
        guard let text = try? String(contentsOf: file, encoding: .utf8) else { return [] }
        return text.split(separator: "\n").map(String.init).filter { !$0.trimmingCharacters(in: .whitespaces).isEmpty }
    }

    private func write(_ lines: [String]) {
        if lines.isEmpty {
            try? FileManager.default.removeItem(at: file)
        } else {
            try? Data((lines.joined(separator: "\n") + "\n").utf8).write(to: file, options: .atomic)
        }
    }
}
