import LocalAuthentication
import SwiftUI

/// Settings › App lock: Ilay asks for Face ID, Touch ID or the passcode when it starts and when
/// it comes back after a minute away (a link opened in Safari and back doesn't ask). Its screen
/// is a window above everything: sheets, media viewers and toasts too. The app switcher's
/// picture shows it as well.
@MainActor @Observable final class AppLock {
    static let shared = AppLock()
    nonisolated static let away: Duration = .seconds(60)

    private(set) var locked = false
    @ObservationIgnored private var leftAt: ContinuousClock.Instant?
    @ObservationIgnored private var window: UIWindow?
    @ObservationIgnored private weak var scene: UIWindowScene?
    // Asked once each time the app comes up locked; after Cancel, by the button.
    @ObservationIgnored private var asked = false

    /// Whether being away since `leftAt` is long enough to lock again.
    nonisolated static func expired(_ leftAt: ContinuousClock.Instant?, now: ContinuousClock.Instant) -> Bool {
        leftAt.map { now - $0 >= away } ?? false
    }

    /// A phone without a passcode has nothing to ask for: Ilay stays open.
    var available: Bool { LAContext().canEvaluatePolicy(.deviceOwnerAuthentication, error: nil) }

    private var on: Bool { app.settings.value.appLock && available }

    /// The app's window scene is there, before its first frame.
    func attach(_ scene: UIWindowScene) {
        let first = self.scene == nil
        self.scene = scene
        guard first else { return }
        if on {
            locked = true
            cover()
        }
        let center = NotificationCenter.default
        func observe(_ name: Notification.Name, _ run: @escaping @MainActor () -> Void) {
            center.addObserver(forName: name, object: nil, queue: .main) { _ in MainActor.assumeIsolated { run() } }
        }
        observe(UIApplication.didEnterBackgroundNotification) { [self] in
            guard on else { return }
            if !locked { leftAt = .now }
            asked = false
            cover()
        }
        observe(UIApplication.willEnterForegroundNotification) { [self] in
            if on, AppLock.expired(leftAt, now: .now) { locked = true }
            leftAt = nil
            if !locked { uncover() }
        }
        observe(UIApplication.didBecomeActiveNotification) { [self] in
            if locked, !asked { ask() }
        }
    }

    func ask() {
        asked = true
        Task {
            // The passcode was removed meanwhile: nothing to ask for.
            if available, await !authenticate("Unlock Ilay") { return }
            locked = false
            uncover()
        }
    }

    func authenticate(_ reason: String) async -> Bool {
        (try? await LAContext().evaluatePolicy(.deviceOwnerAuthentication, localizedReason: reason)) ?? false
    }

    private func cover() {
        guard window == nil, let scene else { return }
        scene.windows.forEach { $0.endEditing(true) }
        let new = UIWindow(windowScene: scene)
        new.windowLevel = .alert + 2 // over the toasts' window
        new.rootViewController = UIHostingController(rootView: LockScreen().ilayTheme())
        new.isHidden = false
        window = new
    }

    private func uncover() {
        window?.isHidden = true
        window = nil
    }
}

private struct LockScreen: View {
    var body: some View {
        VStack(spacing: 16) {
            Image(systemName: "lock.fill").font(.system(size: 44)).foregroundStyle(.tint)
            Text("Ilay is locked").font(.title2.weight(.semibold))
            Button("Unlock") { AppLock.shared.ask() }.buttonStyle(.borderedProminent).controlSize(.large)
        }
        // Back within the minute: only a cover for the app switcher, nothing to unlock.
        .opacity(AppLock.shared.locked ? 1 : 0)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(Color(.systemBackground).ignoresSafeArea())
    }
}
