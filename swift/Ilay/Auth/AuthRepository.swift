import Foundation

/// Thrown during the interactive login with a human-readable, actionable message.
struct AuthException: LocalizedError {
    let message: String
    var errorDescription: String? { message }
}

actor AuthRepository {
    private let store: SecureStore
    private let session: URLSession
    /// Reddit refused the saved Client ID while browsing without an account: it ended
    /// sign-in-free access with API keys (from January 12, 2027). The root then shows
    /// "Sign in to keep using Ilay" instead of feeds that can only fail.
    let onAccessEnded: @Sendable () -> Void

    init(store: SecureStore, session: URLSession = Http.session, onAccessEnded: @escaping @Sendable () -> Void = {}) {
        self.store = store
        self.session = session
        self.onAccessEnded = onAccessEnded
    }

    /// Whether a token answer means Reddit refused the Client ID itself: 401/403, or
    /// its OAuth error for an unknown or unregistered client. Not being offline (no
    /// answer at all), a 5xx or a 429, which pass.
    static func clientIdRejected(status: Int, error: String?) -> Bool {
        status == 401 || status == 403 || error == "invalid_client" || error == "unauthorized_client"
    }

    private func basicAuth(_ clientId: String) -> String {
        "Basic " + Data("\(clientId):".utf8).base64EncodedString()
    }

    private func tokenRequest(_ clientId: String, _ form: Fields, username: String? = nil) async throws -> (status: Int, data: JsonElement?) {
        var req = URLRequest(url: URL(string: RedditConstants.accessTokenUrl)!)
        req.httpMethod = "POST"
        req.httpBody = formEncoded(form)
        req.setValue("application/x-www-form-urlencoded", forHTTPHeaderField: "Content-Type")
        req.setValue(basicAuth(clientId), forHTTPHeaderField: "Authorization")
        req.setValue(RedditConstants.userAgent(username), forHTTPHeaderField: "User-Agent")
        let res = try await session.send(req)
        return (res.status, try? AppJson.parse(res.body))
    }

    /// Website-session login (no API key). The UI captures reddit.com cookies
    /// in a WebView; verify them by fetching the logged-in user (which also
    /// yields the modhash for write actions) and persist the session.
    func completeWebLogin(cookie: String) async throws -> (username: String, modhash: String?) {
        var req = URLRequest(url: URL(string: "\(RedditConstants.webApiBase)/api/me.json")!)
        req.setValue(cookie, forHTTPHeaderField: "cookie")
        req.setValue(RedditConstants.webUserAgent, forHTTPHeaderField: "User-Agent")
        let body: Data
        do {
            let res = try await session.send(req)
            // Too many requests or a server error says nothing about the sign-in: the
            // sign-in screen keeps the session rather than starting over.
            if res.status == 429 || res.status >= 500 {
                throw AuthException(message: "HTTP \(res.status)")
            }
            body = res.body
        } catch {
            throw AuthException(message: "Could not reach Reddit: \((error as? AuthException)?.message ?? error.localizedDescription)")
        }
        let data = (try? AppJson.parse(body))["data"]
        guard let username = data["name"].str()?.nilIfEmpty else {
            throw AuthException(message: "Reddit login didn't complete. Please finish signing in and try again.")
        }
        let modhash = data["modhash"].str()
        // Unsaved, it would look signed in and be gone at the next launch.
        guard await store.saveWebSession(username: username, cookie: cookie, modhash: modhash) else {
            throw AuthException(message: "Couldn't save your sign-in on this device. Try again.")
        }
        return (username, modhash)
    }

    /// Fetches and stores an app-only access token for [clientId]; nil if refused/unreachable.
    private func appOnlyToken(_ clientId: String) async -> String? {
        guard let (code, data) = try? await tokenRequest(clientId, [
            ("grant_type", RedditConstants.installedClientGrant),
            ("device_id", RedditConstants.validationDeviceId),
        ]) else { return nil }
        if Self.clientIdRejected(status: code, error: data["error"].str()) { onAccessEnded() }
        guard code == 200, let token = data["access_token"].str() else { return nil }
        let expiresIn = data["expires_in"].int() ?? 3600
        await store.saveTokens(accessToken: token, refreshToken: nil, expiryMillis: nowMillis() + (expiresIn - 60) * 1000)
        return token
    }

    // Single-flight guard: concurrent 401s share one in-flight refresh so the
    // refresh token isn't spent multiple times in parallel.
    private var refreshing: Task<String?, Never>?

    /// Refreshes the access token. Returns it, or nil if refresh isn't possible (re-login).
    func refresh() async -> String? {
        if let refreshing { return await refreshing.value }
        // Its own task, so one caller being cancelled doesn't fail the rest.
        let job = Task.detached { await self.doRefresh() }
        refreshing = job
        let token = await job.value
        if refreshing == job { refreshing = nil }
        return token
    }

    /// Drops a refresh in flight (an account switch): its token belongs to the old account.
    func forgetRefresh() { refreshing = nil }

    private func doRefresh() async -> String? {
        let forUser = await store.username()
        let refreshToken = await store.refreshToken()
        let clientId = await store.clientId()
        // Browsing without an account: app-only tokens can't be refreshed,
        // so mint a new one the same way.
        if refreshToken == nil, let clientId, await store.authMode() == "anon" { return await appOnlyToken(clientId) }
        guard let refreshToken, let clientId else { return nil }
        guard let (code, data) = try? await tokenRequest(clientId, [
            ("grant_type", RedditConstants.grantRefreshToken),
            ("refresh_token", refreshToken),
        ], username: forUser), code == 200, let accessToken = data["access_token"].str() else { return nil }
        // The account was switched while this was in flight: the token is
        // the old account's — storing it would act as them under the new one.
        let nowUser = await store.username()
        let nowRefresh = await store.refreshToken()
        if nowUser != forUser || nowRefresh != refreshToken { return nil }
        let expiresIn = data["expires_in"].int() ?? 3600
        await store.saveTokens(accessToken: accessToken, refreshToken: nil, expiryMillis: nowMillis() + (expiresIn - 60) * 1000)
        return accessToken
    }
}
