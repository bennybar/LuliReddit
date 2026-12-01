import SwiftUI

/// New post's preview: the post as its page will show it, with the Markdown, the
/// photos in the text (from where they were uploaded) and the picked media.
struct PostPreview: View {
    let draft: PostDraft
    let flair: Flair?
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 12) {
                    let name = draft.subreddit.trimmed.removePrefix("r/")
                    if !name.isEmpty {
                        HStack(spacing: 8) {
                            LetterAvatar(name: name, size: 24, imageUrl: nil)
                            Text(subredditName("r/\(name)")).font(.subheadline.weight(.semibold))
                        }
                    }
                    Text(draft.title.isBlank ? "Title" : draft.title.trimmed)
                        .font(.title3.weight(.semibold))
                        .foregroundStyle(draft.title.isBlank ? .secondary : .primary)
                    tags
                    media
                    let body = draft.body.trimmed
                    if !body.isEmpty {
                        VStack(alignment: .leading, spacing: 8) {
                            let media = draft.previewMedia
                            ForEach(Array(bodySegments(body, media, CommentBody.maxPostMedia).enumerated()), id: \.offset) { _, segment in
                                switch segment {
                                case .text(let markdown): RedditMarkdown(text: markdown, media: media)
                                case .media(let uri): CommentMediaView(uri: uri)
                                }
                            }
                        }
                        .textSize(app: app.settings.value.textScale, kind: app.settings.value.postTextScale)
                    }
                }
                .padding(16)
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            .navigationTitle("Preview")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) { Button("Done") { dismiss() } }
            }
        }
    }

    @ViewBuilder private var tags: some View {
        let labels = [draft.oc ? "OC" : nil, draft.spoiler ? "Spoiler" : nil, draft.nsfw ? "NSFW" : nil].compactMap { $0 }
        if flair != nil || !labels.isEmpty {
            HStack(spacing: 6) {
                if let flair { FlairTemplateLabel(flair: flair) }
                ForEach(labels, id: \.self) { label in
                    Text(label)
                        .font(.caption.bold())
                        .foregroundStyle(label == "NSFW" ? Color.red : label == "Spoiler" ? Color.primary : Color.accentColor)
                        .padding(.horizontal, 6)
                        .padding(.vertical, 2)
                        .overlay(Capsule().stroke(Color.secondary.opacity(0.4)))
                }
            }
        }
    }

    @ViewBuilder private var media: some View {
        switch draft.kind {
        case .link:
            if !draft.url.isBlank {
                Label(URL(string: draft.url.trimmed)?.host ?? draft.url.trimmed, systemImage: "link")
                    .font(.subheadline)
                    .lineLimit(1)
                    .padding(12)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background(Color(.secondarySystemFill), in: .rect(cornerRadius: 16))
            }
        case .images:
            if draft.images.count == 1, let file = draft.images.first {
                ComposeThumbnail(file: file).frame(height: 240).clipShape(.rect(cornerRadius: 16))
            } else if !draft.images.isEmpty {
                TabView {
                    ForEach(Array(draft.images.enumerated()), id: \.element.id) { i, file in
                        VStack(alignment: .leading, spacing: 4) {
                            ComposeThumbnail(file: file).frame(height: 240).clipShape(.rect(cornerRadius: 16))
                            if !file.caption.isBlank {
                                Text(file.caption).font(.caption).foregroundStyle(.secondary)
                            }
                        }
                        .tag(i)
                    }
                }
                .tabViewStyle(.page)
                .frame(height: 290)
            }
        case .video:
            if let video = draft.video {
                ComposeThumbnail(file: video).frame(height: 220).clipShape(.rect(cornerRadius: 16))
            }
        case .text:
            EmptyView()
        }
    }
}
