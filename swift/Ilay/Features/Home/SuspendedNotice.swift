import SwiftUI

/// A suspended account (#500) gets a card at the top of Posts saying how long is
/// left, like reddit.com's banner. Voting, posting and commenting stay as they are:
/// Reddit refuses them, and the error then says why (AppNavigator.showActionError).
@MainActor @Observable
final class SuspendedNotice {
    static let shared = SuspendedNotice()

    /// The signed-in account's suspension, checked once per account per launch.
    private(set) var current: Suspension?
    @ObservationIgnored private var checkedFor: String?

    func check() async {
        let session = app.session.session
        guard let session, !session.anonymous else { current = nil; checkedFor = nil; return }
        guard checkedFor != session.username else { return }
        current = nil
        // A failed check isn't marked done: the next time Posts asks, it tries again.
        do {
            current = try await app.repository.getSuspension()
            checkedFor = session.username
        } catch {}
    }

    nonisolated static func text(endsAtSeconds: Double?, nowMs: Int) -> String {
        guard let endsAtSeconds else { return "This account is permanently suspended. Check your inbox for Reddit's message." }
        let days = max(1, Int(((endsAtSeconds * 1000 - Double(nowMs)) / 86_400_000).rounded(.up)))
        return "This account has \(days) \(days == 1 ? "day" : "days") left on its ban. Until then Reddit won't let you vote, post or comment. Check your inbox for Reddit's message."
    }
}

struct SuspendedNoticeCard: View {
    let suspension: Suspension

    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            Label("Your account is suspended", systemImage: "nosign").font(.headline)
            Text(SuspendedNotice.text(endsAtSeconds: suspension.endsAtSeconds, nowMs: nowMillis()))
                .font(.subheadline)
                .foregroundStyle(.secondary)
            HStack {
                Spacer()
                Button("Open inbox") { app.navigator.push(.inbox) }
            }
            .padding(.top, 4)
        }
        .padding(16)
        .background(Color.red.opacity(0.14), in: .rect(cornerRadius: 22))
        .padding(.horizontal, 12)
        .padding(.top, 8)
    }
}
