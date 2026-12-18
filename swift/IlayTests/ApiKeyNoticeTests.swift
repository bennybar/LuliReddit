import XCTest
import os
@testable import Ilay

/// Reddit ending API keys: who sees the notice, and an API-key account moving to the website sign-in.
final class ApiKeyNoticeTests: XCTestCase {
    func testShownOnlyForApiKeyAccountsOutsideTheSnooze() {
        XCTAssertTrue(ApiKeyNotice.shows(authMode: "oauth", username: "alice", hiddenUntilMs: 0, nowMs: 1_000))
        XCTAssertFalse(ApiKeyNotice.shows(authMode: "web", username: "alice", hiddenUntilMs: 0, nowMs: 1_000))
        XCTAssertFalse(ApiKeyNotice.shows(authMode: "anon", username: "", hiddenUntilMs: 0, nowMs: 1_000), "browsing without an account")
        XCTAssertFalse(ApiKeyNotice.shows(authMode: "oauth", username: nil, hiddenUntilMs: 0, nowMs: 1_000), "signed out")
        XCTAssertFalse(ApiKeyNotice.shows(authMode: "oauth", username: "alice", hiddenUntilMs: 2_000, nowMs: 1_000), "snoozed")
        XCTAssertTrue(ApiKeyNotice.shows(authMode: "oauth", username: "alice", hiddenUntilMs: 2_000, nowMs: 2_000), "back once the snooze ends")
    }

    /// Browsing without an account has its own card, with its own Not now.
    func testSignedOutCardShowsWhileBrowsingWithoutAnAccountOutsideItsSnooze() {
        XCTAssertTrue(ApiKeyNotice.showsSignedOut(anonymous: true, hiddenUntilMs: 0, nowMs: 1_000))
        XCTAssertFalse(ApiKeyNotice.showsSignedOut(anonymous: false, hiddenUntilMs: 0, nowMs: 1_000))
        XCTAssertFalse(ApiKeyNotice.showsSignedOut(anonymous: true, hiddenUntilMs: 2_000, nowMs: 1_000), "snoozed")
        XCTAssertTrue(ApiKeyNotice.showsSignedOut(anonymous: true, hiddenUntilMs: 2_000, nowMs: 2_000), "back once the snooze ends")
    }

    /// Which token answers mean Reddit ended sign-in-free access for the saved Client ID.
    func testARefusedClientIdCountsAsAccessEndedButTransientErrorsDont() {
        XCTAssertTrue(AuthRepository.clientIdRejected(status: 401, error: nil))
        XCTAssertTrue(AuthRepository.clientIdRejected(status: 403, error: nil))
        XCTAssertTrue(AuthRepository.clientIdRejected(status: 400, error: "invalid_client"))
        XCTAssertTrue(AuthRepository.clientIdRejected(status: 200, error: "unauthorized_client"))
        for status in [200, 429, 500, 502, 503] {
            XCTAssertFalse(AuthRepository.clientIdRejected(status: status, error: nil), "\(status)")
        }
        XCTAssertFalse(AuthRepository.clientIdRejected(status: 400, error: "invalid_grant"))
    }

    /// Browsing without an account renews its app-only token on every expiry: a refused
    /// Client ID ends access, a server error or being offline doesn't.
    func testRenewingTheAppOnlyTokenReportsOnlyARefusedClientId() async {
        for (reply, ended) in [(StubProtocol.Reply(status: 401, body: #"{"message":"Unauthorized","error":401}"#), true),
                               (StubProtocol.Reply(status: 503), false),
                               (StubProtocol.Reply(status: 429), false)] {
            let calls = OSAllocatedUnfairLock(initialState: 0)
            let store = SecureStore(backend: InMemorySecureBackend(["auth_mode": "anon", "client_id": "cid"]))
            StubProtocol.start { _ in reply }
            let repo = AuthRepository(store: store, session: StubProtocol.session(), onAccessEnded: { calls.withLock { $0 += 1 } })
            let token = await repo.refresh()
            XCTAssertNil(token)
            XCTAssertEqual(calls.withLock { $0 } > 0, ended, "\(reply.status)")
        }
        let calls = OSAllocatedUnfairLock(initialState: 0)
        let store = SecureStore(backend: InMemorySecureBackend(["auth_mode": "anon", "client_id": "cid"]))
        StubProtocol.start { _ in throw URLError(.notConnectedToInternet) }
        let repo = AuthRepository(store: store, session: StubProtocol.session(), onAccessEnded: { calls.withLock { $0 += 1 } })
        _ = await repo.refresh()
        XCTAssertEqual(calls.withLock { $0 }, 0, "offline")
    }

    /// The same username on the website replaces its API-key login in place, keeps the
    /// Client ID (other API-key accounts refresh with it) and re-runs the session wiring
    /// (the state itself is unchanged, so nothing else would re-read the auth config).
    @MainActor func testSameUsernameOnTheWebsiteReplacesItsApiKeyLogin() async throws {
        let (_, store, backend, _) = stubClient(oauthItems(user: "alice"))
        await store.upsertAccount("bob", refreshToken: "rt-bob")
        await store.upsertAccount("alice", refreshToken: "rt")
        StubProtocol.start { _ in .init(body: #"{"data":{"name":"alice","modhash":"mh"}}"#) }
        let session = SessionManager(store: store, repo: AuthRepository(store: store, session: StubProtocol.session()), prefs: testPrefs())
        session.reload()
        while session.state == .loading { try await Task.sleep(for: .milliseconds(10)) }
        XCTAssertEqual(session.state, .loggedIn(AuthSession(username: "alice")))
        var changes = 0
        session.onStateChanged = { _ in changes += 1 }
        let version = session.accountsVersion

        try await session.loginWithWebSession(cookie: "reddit_session=x")

        let accounts = await store.accounts()
        let mode = await store.accountMode("alice")
        let bobMode = await store.accountMode("bob")
        let authMode = await store.authMode()
        XCTAssertEqual(accounts, ["bob", "alice"], "the same entry, in its place")
        XCTAssertEqual(mode, "web")
        XCTAssertEqual(bobMode, "oauth")
        XCTAssertEqual(authMode, "web")
        XCTAssertNil(backend["refresh_token"])
        XCTAssertEqual(backend["client_id"], "cid")
        XCTAssertEqual(session.state, .loggedIn(AuthSession(username: "alice")))
        XCTAssertEqual(changes, 1)
        XCTAssertEqual(session.accountsVersion, version + 1)
    }

    @MainActor func testAnotherUsernameOnTheWebsiteIsAddedAsANewAccount() async throws {
        let (_, store, _, _) = stubClient(oauthItems(user: "alice"))
        await store.upsertAccount("alice", refreshToken: "rt")
        StubProtocol.start { _ in .init(body: #"{"data":{"name":"carol","modhash":"mh"}}"#) }
        let session = SessionManager(store: store, repo: AuthRepository(store: store, session: StubProtocol.session()), prefs: testPrefs())

        try await session.loginWithWebSession(cookie: "reddit_session=y")

        let accounts = await store.accounts()
        let aliceMode = await store.accountMode("alice")
        let carolMode = await store.accountMode("carol")
        XCTAssertEqual(accounts, ["alice", "carol"])
        XCTAssertEqual(aliceMode, "oauth", "still signs in with its API key")
        XCTAssertEqual(carolMode, "web")
        XCTAssertEqual(session.state, .loggedIn(AuthSession(username: "carol")))
    }
}
