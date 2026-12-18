import SwiftUI

/// The first-run flow: the user signs in through the website. Reddit stopped issuing
/// API keys and is ending them (from January 12, 2027), so new sign-ins don't take a
/// Client ID any more; accounts already signed in with one keep working until then.
/// Browsing without an account (an app-only token from a saved Client ID) isn't offered
/// any more: from January 12, 2027 Reddit refuses those. Sessions already browsing
/// without one keep it until then. The root navigates on its own once a session exists.
struct LoginScreen: View {
    @Environment(AppNavigator.self) private var nav

    var body: some View {
        Form {
            Section {
                VStack(alignment: .leading, spacing: 12) {
                    AppIconPreview(icon: AppIcon.parse(app.settings.value.appIcon), size: 72)
                    Text("Ilay for Reddit").font(.largeTitle.bold())
                    Text("Sign in with your Reddit account.")
                        .foregroundStyle(.secondary)
                }
                .listRowBackground(Color.clear)
                .listRowInsets(EdgeInsets())
            }
            Section {
                VStack(alignment: .leading, spacing: 8) {
                    Text("Sign in on reddit.com").font(.headline)
                    Text("Reddit's own sign-in page opens inside Ilay. No API key needed, and your password goes only to Reddit.")
                        .font(.subheadline)
                    Text("This uses the website rather than Reddit's official API. It can stop working if Reddit changes its site, and Reddit could treat it as against its usage policy.")
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                }
                .padding(.vertical, 4)
            }
            Section {
                VStack(spacing: 12) {
                    // Website-session login (no API key): a Reddit login page inside Ilay,
                    // which stores the session itself. Its caveat is shown above.
                    WideButton(title: "Sign in with Reddit", systemImage: "person.crop.circle") {
                        nav.push(.webLogin())
                    }
                }
                .bareRow()
            }
        }
        .toolbar(.hidden, for: .navigationBar)
    }
}

private struct WideButton: View {
    let title: String
    let systemImage: String
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(spacing: 8) {
                Image(systemName: systemImage)
                Text(title).fontWeight(.semibold)
            }
            .frame(maxWidth: .infinity)
        }
        .controlSize(.large)
        .buttonStyle(.glassProminent)
    }
}

private extension View {
    /// A form row that's only its buttons.
    func bareRow() -> some View {
        listRowBackground(Color.clear).listRowInsets(EdgeInsets())
    }
}
