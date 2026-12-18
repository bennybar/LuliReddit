import SwiftUI

/// Reddit is ending API keys (from January 12, 2027; fully in March 2027): a card at the top
/// of Posts for an account signed in with its own API key, with a one-tap switch to the
/// website sign-in. "Not now" hides it for a few days; it comes back until the account
/// has switched. The same username signing in on the website replaces its API-key login
/// (SessionManager.loginWithWebSession), and everything kept per account stays: it's
/// keyed by the username, not by how it signed in.
///
/// Browsing without an account runs on the saved Client ID too, so it gets its own card
/// (its own Not now) asking to sign in, and once Reddit refuses the Client ID,
/// `SignInToKeepUsing` in place of the tabs. Signing in from there is a first sign-in:
/// the data kept while signed out moves to the account (userScopedKey), as on any.
@MainActor @Observable
final class ApiKeyNotice {
    static let shared = ApiKeyNotice()
    private static let hiddenUntilKey = "apiKeyNoticeHiddenUntil"
    private static let signedOutHiddenUntilKey = "signedOutNoticeHiddenUntil"
    private static let snoozeMs = 3 * 24 * 60 * 60_000

    private(set) var hiddenUntil: Int
    private(set) var signedOutHiddenUntil: Int
    /// Reddit refused the saved Client ID while browsing without an account (AuthRepository.onAccessEnded).
    var accessEnded = false
    /// The current account's auth mode, read from the keychain by [refresh].
    private(set) var authMode = ""

    private init() {
        hiddenUntil = app.prefs.getInt(Self.hiddenUntilKey) ?? 0
        signedOutHiddenUntil = app.prefs.getInt(Self.signedOutHiddenUntilKey) ?? 0
    }

    /// Signed in with an API key ('oauth', not the website or browsing without an account), and not snoozed.
    nonisolated static func shows(authMode: String, username: String?, hiddenUntilMs: Int, nowMs: Int) -> Bool {
        authMode == "oauth" && !(username ?? "").isEmpty && nowMs >= hiddenUntilMs
    }

    /// Browsing without an account (its app-only token uses the saved Client ID), not snoozed.
    nonisolated static func showsSignedOut(anonymous: Bool, hiddenUntilMs: Int, nowMs: Int) -> Bool {
        anonymous && nowMs >= hiddenUntilMs
    }

    /// Either card.
    var shown: Bool {
        Self.showsSignedOut(anonymous: signedOut, hiddenUntilMs: signedOutHiddenUntil, nowMs: nowMillis())
            || Self.shows(authMode: authMode, username: app.session.username, hiddenUntilMs: hiddenUntil, nowMs: nowMillis())
    }

    /// Browsing without an account: the card asks to sign in.
    var signedOut: Bool { app.session.session?.anonymous == true }

    /// Re-reads the auth mode (on an account change, or a switch to the website sign-in).
    func refresh() async { authMode = await app.secureStore.authMode() }

    func snooze() {
        if signedOut {
            signedOutHiddenUntil = nowMillis() + Self.snoozeMs
            app.prefs.setInt(Self.signedOutHiddenUntilKey, signedOutHiddenUntil)
        } else {
            hiddenUntil = nowMillis() + Self.snoozeMs
            app.prefs.setInt(Self.hiddenUntilKey, hiddenUntil)
        }
    }

    /// The website sign-in, with fresh cookies (as Add account): the same username replaces
    /// its API-key login, another one is added as a new account.
    static func switchToWebsite() { app.navigator.push(.webLogin(clearFirst: true)) }
}

/// The card: what's happening, Not now or Switch to website sign-in (Sign in, browsing without an account).
struct ApiKeyNoticeCard: View {
    var body: some View {
        let signedOut = ApiKeyNotice.shared.signedOut
        VStack(alignment: .leading, spacing: 6) {
            Label("Reddit is ending API keys", systemImage: "key.slash").font(.headline)
            Text(signedOut
                ? "Reddit is ending sign-in-free access through API keys from January 12, 2027. Sign in with your Reddit account (website sign-in) to keep using Ilay."
                : "From January 12, 2027 Reddit starts turning off sign-ins with your own API key, and in March 2027 they stop for good. Switch to the website sign-in to keep using Ilay: your settings, history and drafts stay.")
                .font(.subheadline)
                .foregroundStyle(.secondary)
            HStack {
                Spacer()
                Button("Not now") { ApiKeyNotice.shared.snooze() }
                Button(signedOut ? "Sign in" : "Switch to website sign-in") { ApiKeyNotice.switchToWebsite() }
                    .buttonStyle(.glassProminent)
            }
            .padding(.top, 4)
        }
        .padding(16)
        .background(Color.orange.opacity(0.14), in: .rect(cornerRadius: 22))
        .padding(.horizontal, 12)
        .padding(.top, 8)
    }
}

/// In place of the tabs once Reddit refuses the saved Client ID while browsing without an
/// account: feeds could only fail, so say why and offer the website sign-in.
struct SignInToKeepUsing: View {
    var body: some View {
        ContentUnavailableView {
            Label("Sign in to keep using Ilay", systemImage: "key.slash")
        } description: {
            Text("Reddit has ended sign-in-free access through API keys, so Ilay can't load Reddit without an account any more. Sign in with your Reddit account (website sign-in): your settings and history stay.")
        } actions: {
            Button("Sign in with Reddit", systemImage: "person.crop.circle") { ApiKeyNotice.switchToWebsite() }
                .buttonStyle(.glassProminent)
                .controlSize(.large)
        }
        .toolbar(.hidden, for: .navigationBar)
    }
}
