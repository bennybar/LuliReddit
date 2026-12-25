import SwiftUI

/// In-app content & conduct policy (EULA). Required for app-store distribution
/// of an app that surfaces user-generated content.
struct PolicyScreen: View {
    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 8) {
                p("Ilay is an independent, third-party client for Reddit. It is not made by, endorsed by, or affiliated with Reddit, Inc. All content is hosted by Reddit and provided through your own Reddit account.")
                h("No tolerance for objectionable content")
                p("By using Ilay you agree not to use it to post, share, or promote content that is illegal, abusive, harassing, hateful, sexually exploitative, or otherwise objectionable. There is zero tolerance for objectionable content or abusive users.")
                h("Reporting and moderation")
                p("You can report any post or comment from its menu, block users so you no longer see their content or messages, and hide posts. Reports are sent to Reddit and the relevant subreddit moderators, who review and act on them. Where you moderate, you can remove content directly.")
                h("Reddit rules apply")
                p("All activity is also governed by Reddit's Content Policy and User Agreement. Violations may be actioned by Reddit independently of this app.")
                Link("Reddit Content Policy", destination: URL(string: "https://www.redditinc.com/policies/content-policy")!)
                Link("Reddit User Agreement", destination: URL(string: "https://www.redditinc.com/policies/user-agreement")!)
                h("Adult content")
                p("Mature (NSFW) content is off by default and blurred until revealed. By enabling it you confirm you are of legal age to view such content in your jurisdiction.")
                h("Your data")
                p("Ilay stores your API credentials, tokens, history, and settings only on this device, and talks directly to Reddit. Apart from the optional features below, the only other data it sends is anonymous usage stats and crash reports, to Ilay's own server (Countly): sessions, which screens are used, load times, errors and crashes, app version, OS and the phone's region — no account info, no ad identifiers, nothing that identifies you or what you read. You can turn it off in Settings › About. \"Sign out and delete keys\" in Settings › Account signs you out and deletes your saved keys (AI, Giphy, Azure, DeepL, a Reddit client ID) and the instant notifications connection; it leaves your history and settings. Those go when you uninstall Ilay, or one by one: Clear history on the History page, Clear cache and Clear translation cache in Settings. To delete your Reddit account, visit Reddit's settings.")
                h("Features that send content to other services (optional)")
                p("A few features send content to a service other than Reddit. Each is off until you set it up or use it:\n\n• AI summaries, Digest's \"Use AI\" and translation with your AI service send the posts and comments involved to the AI endpoint you configure (OpenAI by default, or your own URL), with your own key. What an AI writes may be inaccurate.\n• Translation with Azure Translator or DeepL sends the text to Microsoft or DeepL, with your own key. Translation by your phone stays on it.\n• Videos you attach to a comment, and anything you attach to a private message, are uploaded to catbox.moe, where anyone with the link can see them; so is a comment's image where the community doesn't allow images.\n• The GIF picker sends your search to Giphy, with your own key.\n\nYour keys are stored securely and never included in backups.")
                h("No warranty")
                p("Ilay is provided \"as is\", without warranty of any kind. You use it at your own risk.")
            }
            .padding(16)
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .navigationTitle("Content & conduct policy")
        .navigationBarTitleDisplayMode(.inline)
    }

    private func h(_ text: String) -> some View {
        Text(text).font(.headline).padding(.top, 12)
    }

    private func p(_ text: String) -> some View {
        Text(text).lineSpacing(3)
    }
}
