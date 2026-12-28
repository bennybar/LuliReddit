import SwiftUI
import WebKit

/// The `Cookie` header for reddit.com from the jar, once it holds a session:
/// the cookies a request to www.reddit.com would send (not chat.reddit.com's),
/// or nil while `reddit_session` is missing or empty.
func webSessionHeader(_ cookies: [HTTPCookie]) -> String? {
    let host = URL(string: RedditConstants.webApiBase)!.host!
    let sent = cookies.filter { c in
        let domain = c.domain.lowercased()
        let applies = domain.hasPrefix(".") ? host == domain.dropFirst() || host.hasSuffix(domain) : host == domain
        return applies && (c.path == "/" || c.path.isEmpty)
    }
    guard sent.contains(where: { $0.name == "reddit_session" && !$0.value.isEmpty }) else { return nil }
    return sent.map { "\($0.name)=\($0.value)" }.joined(separator: "; ")
}

/// A WebView that signs the user into reddit.com, captures the resulting
/// session cookies and logs in with them. This is the no-API-key "website
/// session" login — see docs/hydra-fallback.md. The user's password is only
/// ever entered into Reddit's own page inside the WebView.
///
/// With [clearFirst] (used by "add account") existing cookies are wiped first,
/// so you can sign into a *different* account — otherwise the session check
/// finds the *current* account's reddit_session straight away and adds that
/// account again.
struct WebLoginScreen: View {
    let clearFirst: Bool

    @Environment(AppNavigator.self) private var nav
    @State private var ready: Bool
    @State private var done = false
    @State private var signingIn = false
    // Bumped when the page's renderer dies: a new WebView reloads the sign-in page.
    @State private var page = 0
    // The sign-in form stays covered, whatever Ilay does about it.
    @State private var stuck = false

    init(clearFirst: Bool = false) {
        self.clearFirst = clearFirst
        _ready = State(initialValue: false)
    }

    var body: some View {
        ZStack {
            if ready {
                LoginWebView(clearCache: clearFirst, onPageFinished: { Task { await check() } }, onCrash: { page += 1 }, onStuck: { stuck = $0 })
                    .id(page)
                    .ignoresSafeArea(edges: .bottom)
            }
            if !ready || signingIn { Loading() }
            if stuck {
                Text("Is the page blank? Tap its empty area a few times, and the sign-in form shows up.")
                    .padding(16)
                    .background(.regularMaterial, in: .rect(cornerRadius: 16))
                    .padding(16)
                    .frame(maxHeight: .infinity, alignment: .bottom)
            }
        }
        .navigationTitle("Sign in to Reddit")
        .navigationBarTitleDisplayMode(.inline)
        .navigationBarBackButtonHidden()
        .toolbar {
            ToolbarItem(placement: .topBarLeading) {
                Button("Close", systemImage: "xmark") { nav.pop() }
            }
        }
        .task {
            let cookies = WKWebsiteDataStore.default().httpCookieStore
            if clearFirst {
                for cookie in await cookies.allCookies() {
                    await cookies.deleteCookie(cookie)
                }
            }
            if let consent = RedditConstants.webCookieConsent { await cookies.setCookie(consent) }
            ready = true
            // The session cookie can appear without a page load finishing (XHR login).
            // (Not "while !done": a failed sign-in starts over on this screen.)
            while !Task.isCancelled {
                await check()
                try? await Task.sleep(for: .milliseconds(700))
            }
        }
    }

    private func check() async {
        if done { return }
        guard let header = webSessionHeader(await WKWebsiteDataStore.default().httpCookieStore.allCookies()) else { return }
        if done { return }
        done = true
        signingIn = true
        // Its own task: leaving this screen mustn't abandon a login under way.
        Task {
            do {
                try await app.session.loginWithWebSession(cookie: header)
                // Signed out before: the root moves to Home by itself. Adding an
                // account: just close this screen.
                if clearFirst { nav.pop() }
            } catch {
                let message = error.localizedDescription
                nav.showSnackbar(clearFirst ? "Could not add account: \(message)" : message)
                // Only when Reddit answered that these cookies aren't signed in: a timeout
                // after signing in mustn't throw a good session away.
                if clearFirst || (error as? AuthException)?.message.hasPrefix("Reddit login didn't complete") != true {
                    nav.pop()
                    return
                }
                // The jar's session is what failed (signed out elsewhere, say), and the
                // sign-in page would find it again at once: a clean page to sign in on.
                await clearWebSessionCookies()
                if let consent = RedditConstants.webCookieConsent { await WKWebsiteDataStore.default().httpCookieStore.setCookie(consent) }
                signingIn = false
                done = false
                page += 1
            }
        }
    }
}

private struct LoginWebView: UIViewRepresentable {
    let clearCache: Bool
    let onPageFinished: () -> Void
    let onCrash: () -> Void
    let onStuck: (Bool) -> Void

    final class Coordinator: NSObject, WKNavigationDelegate, WKUIDelegate, UIGestureRecognizerDelegate {
        var parent: LoginWebView

        init(_ parent: LoginWebView) { self.parent = parent }

        /// The user has touched the page: from then on it's theirs, and Ilay taps nothing.
        private var touched = false

        func gestureRecognizer(_ gestureRecognizer: UIGestureRecognizer, shouldReceive touch: UITouch) -> Bool {
            touched = true
            parent.onStuck(false)
            return false
        }

        /// For some, an empty layer covers the sign-in form until it's tapped (#497, r/IlayFR):
        /// Ilay taps it for them, a few times, and else says to.
        func uncover(_ web: WKWebView) {
            Task { [weak self, weak web] in
                var covered = 0
                while true {
                    try? await Task.sleep(for: .milliseconds(700))
                    guard let self, let web, !self.touched else { return }
                    // Not while the page is still putting itself together.
                    let state = try? await web.evaluateJavaScript(loginCoverJs(tap: (2..<12).contains(covered))) as? String
                    covered = state == "covered" ? covered + 1 : 0
                    if covered == 13 { self.parent.onStuck(true) } else if covered == 0 { self.parent.onStuck(false) }
                }
            }
        }

        func webView(_ webView: WKWebView, didFinish navigation: WKNavigation!) { parent.onPageFinished() }

        // Unhandled, a dead web process leaves a blank page.
        func webViewWebContentProcessDidTerminate(_ webView: WKWebView) { parent.onCrash() }

        // "Continue with…" pages opening a new window: stay in this one, as Android's WebView does.
        func webView(_ webView: WKWebView, createWebViewWith configuration: WKWebViewConfiguration, for navigationAction: WKNavigationAction, windowFeatures: WKWindowFeatures) -> WKWebView? {
            if navigationAction.targetFrame == nil { webView.load(navigationAction.request) }
            return nil
        }
    }

    func makeCoordinator() -> Coordinator { Coordinator(self) }

    func makeUIView(context: Context) -> WKWebView {
        let config = WKWebViewConfiguration()
        config.websiteDataStore = .default()
        let web = WKWebView(frame: .zero, configuration: config)
        web.customUserAgent = RedditConstants.webUserAgent
        web.navigationDelegate = context.coordinator
        web.uiDelegate = context.coordinator
        var request = URLRequest(url: URL(string: RedditConstants.webLoginUrl)!)
        if clearCache { request.cachePolicy = .reloadIgnoringLocalCacheData }
        web.load(request)
        // Only watches for a touch.
        let watch = UITapGestureRecognizer()
        watch.delegate = context.coordinator
        web.addGestureRecognizer(watch)
        context.coordinator.uncover(web)
        return web
    }

    func updateUIView(_ web: WKWebView, context: Context) { context.coordinator.parent = self }
}

/// Whether Reddit's sign-in form can be reached: "open", or "covered", then with `tap` a tap on what
/// covers it, when that isn't a control or a frame. "" on any page without the form, so Reddit's own
/// checks are never touched.
private func loginCoverJs(tap: Bool) -> String {
    #"""
    (function(){
      const up = e => e.assignedSlot || e.parentNode || e.host;
      const within = (e, test) => { for (; e; e = up(e)) if (test(e)) return true; return false; };
      const hit = (x, y) => {
        let e = document.elementFromPoint(x, y);
        while (e && e.shadowRoot) { const i = e.shadowRoot.elementFromPoint(x, y); if (!i || i === e) break; e = i; }
        return e;
      };
      if (!document.querySelector('auth-flow-login')) return '';
      const w = innerWidth, h = innerHeight;
      for (let i = 1; i < 10; i++) if (within(hit(w / 2, h * i / 10), e => e.localName === 'auth-flow-login')) return 'open';
      for (const y of [0.5, 0.3, 0.7]) {
        const e = hit(w / 2, h * y);
        if (e && !within(e, n => /^(a|button|input|iframe|label)$/.test(n.localName || ''))) { if (\#(tap)) for (const t of ['pointerdown', 'mousedown', 'pointerup', 'mouseup', 'click']) e.dispatchEvent(new (t[0] === 'p' ? PointerEvent : MouseEvent)(t, { bubbles: true, cancelable: true, composed: true, clientX: w / 2, clientY: h * y })); return 'covered'; }
      }
      return 'covered';
    })()
    """#
}
