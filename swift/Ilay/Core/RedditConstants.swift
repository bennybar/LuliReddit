import Foundation

/// Central place for Reddit OAuth + API constants.
///
/// The client id, redirect uri and (optional) Giphy key are NOT compiled in:
/// they are entered by the user on the login screen and stored securely at
/// runtime (see SecureStore).
///
/// Every "luli" identifier here is deliberate and must not be renamed — the
/// app's display name changed to Ilay, but users registered `luli://oauth`.
enum RedditConstants {
    static let appVersion = Bundle.main.object(forInfoDictionaryKey: "CFBundleShortVersionString") as? String ?? "0"
    static let appBuild = Bundle.main.object(forInfoDictionaryKey: "CFBundleVersion") as? String ?? "0"
    static let githubRepo = "bennybar/LuliReddit"

    static let accessTokenUrl = "https://www.reddit.com/api/v1/access_token"
    static let oauthApiBase = "https://oauth.reddit.com"

    // "Website session" fallback (no API key): talk to the normal site the
    // way a logged-in browser does. See docs/hydra-fallback.md.
    static let webApiBase = "https://www.reddit.com"
    static let webLoginUrl = "https://www.reddit.com/login"
    // Reddit's cookie-banner answer "only essential cookies" (what DuckDuckGo's and
    // Firefox's banner rules set): in regions that get the banner, its grey layer
    // otherwise covers the sign-in page (#497).
    static let webCookieConsent = HTTPCookie(properties: [
        .domain: ".reddit.com", .path: "/", .name: "eu_cookie",
        .value: "{%22opted%22:true%2C%22nonessential%22:false}", .secure: "TRUE",
        .expires: Date(timeIntervalSinceNow: 365 * 24 * 3600),
    ])
    // The same UA as the Flutter build on iOS: Reddit's edge knows this one.
    static let webUserAgent = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) "
        + "Chrome/124.0.0.0 Mobile Safari/537.36"

    static let installedClientGrant = "https://oauth.reddit.com/grants/installed_client"
    static let validationDeviceId = "DO_NOT_TRACK_THIS_DEVICE"
    static let grantRefreshToken = "refresh_token"

    /// Reddit requires a unique, descriptive UA per its API rules.
    static func userAgent(_ username: String?) -> String {
        let who = username?.nilIfEmpty ?? "anonymous"
        return "android:com.bennybar.luli_for_reddit:\(appVersion) (by /u/\(who))"
    }
}
