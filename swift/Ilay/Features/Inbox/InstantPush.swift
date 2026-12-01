import CryptoKit
import Foundation
import Observation
import UIKit

/// Instant inbox notifications through the owner's own Cloudflare Worker
/// (`push-worker/worker.js`): it checks Reddit every minute and sends an Apple push
/// for each new reply, mention or message, worded and routed like Ilay's own
/// notifications. iOS's background checks come hours apart at times; this doesn't.
///
/// Connecting sends the Worker this phone's push token and the Reddit sign-in it
/// checks with. While the Worker reports in, the background check stops notifying
/// (no doubles); when it goes quiet, the background check notifies again.
@MainActor @Observable
final class InstantPush {
    static let shared = InstantPush()

    struct Config: Codable, Equatable {
        var url: String
        var key: String
    }

    private(set) var config: Config?
    private(set) var lastError: String?
    var connected: Bool { config != nil }

    @ObservationIgnored private var tokenWaiters: [CheckedContinuation<String?, Never>] = []
    @ObservationIgnored private var deviceToken: String?
    @ObservationIgnored private var loaded = false
    private static let sentKey = "instantPushSent"

    /// App start: re-registers when the push token or the sign-in changed since.
    func start() {
        Task {
            await load()
            guard config != nil else { return }
            UIApplication.shared.registerForRemoteNotifications()
        }
    }

    private func load() async {
        if loaded { return }
        loaded = true
        if let raw = await app.secureStore.instantPush(), let data = raw.data(using: .utf8) {
            config = try? JSONDecoder().decode(Config.self, from: data)
        }
    }

    /// From `luli://instant-push?url=…&key=…` or Settings.
    func connect(url: String, key: String) async -> Bool {
        await load()
        let config = Config(url: url.trimmingCharacters(in: CharacterSet(charactersIn: "/ ")), key: key.trimmed)
        guard URL(string: config.url)?.scheme == "https", !config.key.isEmpty else {
            lastError = "That isn't a Worker address"
            return false
        }
        guard await app.inbox.requestPermission() else {
            lastError = "Ilay isn't allowed to show notifications"
            return false
        }
        guard let token = await pushToken() else {
            lastError = "iPhone didn't give Ilay a push address"
            return false
        }
        guard await register(config, token: token) else { return false }
        if let data = try? JSONEncoder().encode(config) { await app.secureStore.saveInstantPush(String(decoding: data, as: UTF8.self)) }
        self.config = config
        lastError = nil
        return true
    }

    func disconnect() async {
        await load()
        if let config { _ = try? await request(config, "POST", "/unregister", body: nil) }
        await app.secureStore.saveInstantPush(nil)
        app.prefs.remove(Self.sentKey)
        config = nil
    }

    /// Whether the Worker ran lately (it notes that every few minutes): the background
    /// check leaves notifying to it then.
    func healthy() async -> Bool {
        await load()
        guard let config, let (data, _) = try? await request(config, "GET", "/status", body: nil),
              let json = parseJsonOrNull(String(decoding: data, as: UTF8.self)) else { return false }
        let lastOk = json["lastOk"].double() ?? 0
        return json["registered"].isTrue() && Date().timeIntervalSince1970 * 1000 - lastOk < 12 * 60_000
    }

    // MARK: Push token

    func didRegister(_ token: Data) {
        let hex = token.map { String(format: "%02x", $0) }.joined()
        deviceToken = hex
        tokenWaiters.forEach { $0.resume(returning: hex) }
        tokenWaiters = []
        Task { await reregisterIfChanged(hex) }
    }

    func didFail() {
        tokenWaiters.forEach { $0.resume(returning: nil) }
        tokenWaiters = []
    }

    private func pushToken() async -> String? {
        if let deviceToken { return deviceToken }
        return await withCheckedContinuation { cont in
            tokenWaiters.append(cont)
            UIApplication.shared.registerForRemoteNotifications()
        }
    }

    private func reregisterIfChanged(_ token: String) async {
        await load()
        guard let config else { return }
        let stamp = Self.stamp(token, await Self.signIn()?.id ?? "")
        if app.prefs.getString(Self.sentKey) == stamp { return }
        _ = await register(config, token: token)
    }

    // MARK: Worker

    private func register(_ config: Config, token: String) async -> Bool {
        let store = app.secureStore
        guard let signIn = await Self.signIn() else {
            lastError = "Sign in to Reddit first"
            return false
        }
        var body = signIn.fields
        body["deviceToken"] = token
        do {
            let (_, status) = try await request(config, "POST", "/register", body: try JSONEncoder().encode(body))
            guard status == 200 else {
                lastError = status == 401 ? "The Worker didn't accept the key" : "The Worker answered \(status)"
                return false
            }
            app.prefs.setString(Self.sentKey, Self.stamp(token, signIn.id))
            return true
        } catch {
            lastError = "Couldn't reach the Worker"
            return false
        }
    }

    /// What the Worker checks Reddit with, as the app does: the website session's
    /// cookies (without its token_v2, renewed daily; Reddit sends a request without
    /// one a new one), or the API sign-in. `id` changes only with the sign-in.
    private static func signIn() async -> (fields: [String: String], id: String)? {
        let store = app.secureStore
        switch await store.authMode() {
        case "web":
            guard let cookie = await store.webCookie()?.nilIfEmpty else { return nil }
            let lasting = withCookie(cookie, "token_v2", nil)
            return (["cookie": lasting, "userAgent": RedditConstants.webUserAgent], cookieValue(lasting, "reddit_session") ?? lasting)
        case "oauth":
            guard let refresh = await store.refreshToken(), let clientId = await store.clientId() else { return nil }
            let user = await store.username()?.nilIfEmpty ?? "anonymous"
            return (["refreshToken": refresh, "clientId": clientId,
                     "userAgent": "web:com.bennybar.luli_for_reddit.push:1 (by /u/\(user))"], refresh)
        default:
            return nil
        }
    }

    /// What was last sent, without keeping the sign-in itself in prefs.
    private static func stamp(_ token: String, _ refresh: String) -> String {
        SHA256.hash(data: Data("\(token)|\(refresh)".utf8)).map { String(format: "%02x", $0) }.joined()
    }

    private func request(_ config: Config, _ method: String, _ path: String, body: Data?) async throws -> (Data, Int) {
        guard let url = URL(string: config.url + path) else { throw URLError(.badURL) }
        var req = URLRequest(url: url, timeoutInterval: 20)
        req.httpMethod = method
        req.setValue("Bearer \(config.key)", forHTTPHeaderField: "Authorization")
        if let body {
            req.httpBody = body
            req.setValue("application/json", forHTTPHeaderField: "Content-Type")
        }
        let (data, response) = try await URLSession.shared.data(for: req)
        return (data, (response as? HTTPURLResponse)?.statusCode ?? 0)
    }
}
