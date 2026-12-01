import PhotosUI
import SwiftUI

/// New post: text / link / images (one, or a gallery) / video, flair, tags, the
/// community's posting rules checked while you write, a preview, and a draft per
/// community that keeps everything (picked files too).
struct SubmitScreen: View {
    @Environment(AppNavigator.self) private var nav

    @State private var draft: PostDraft
    /// Where the draft is kept now (nil: nothing kept yet).
    @State private var storedKey: String?
    /// The community the flairs, rules and draft key belong to (the field once it's left).
    @State private var committed = ""
    @State private var selection: TextSelection?
    // Photos and videos for the text post's body, uploaded as soon as they're picked.
    @State private var inlineItem: PhotosPickerItem?
    /// The inline photo picker, opened from the bar above the keyboard.
    @State private var showInlinePicker = false
    @State private var inlineTask: Task<Void, Never>?
    // Images and the video: copied into the app when picked, read when posting.
    @State private var imagePicks: [PhotosPickerItem] = []
    @State private var videoPick: PhotosPickerItem?
    @State private var adding = false
    @State private var busy = false
    @State private var error: String?
    /// Where the alert's error is, for its "fix" button and the field's red line.
    @State private var errorField: PostProblem.Field?
    @State private var flairs: [Flair] = []
    @State private var flair: Flair?
    @State private var flairsLoading = false
    @State private var rules: PostRules?
    @State private var communityMissing = false
    @State private var showPreview = false
    @FocusState private var subredditFocused: Bool

    init(subreddit: String?) {
        let given = subreddit?.trimmed.removePrefix("r/").nilIfEmpty
        // Each community has its own draft: opening New post from r/B never brings
        // r/A's half-written post along.
        var key = given.map(PostDraftKey.of) ?? PostDraftKey.none
        var loaded = PostDraft.decode(app.drafts.get(key))
        if loaded == nil, let given, let old = PostDraft.decode(app.drafts.get(PostDraftKey.none)),
           old.subreddit.trimmed.removePrefix("r/").caseInsensitiveCompare(given) == .orderedSame {
            // A draft from before there was one per community.
            loaded = old
            key = PostDraftKey.none
        }
        var d = loaded ?? PostDraft()
        if let given { d.subreddit = given }
        _draft = State(initialValue: d)
        _storedKey = State(initialValue: loaded == nil ? nil : key)
    }

    private var name: String { draft.subreddit.trimmed.removePrefix("r/") }

    private var problems: [PostProblem] {
        rules?.problems(kind: draft.kind, title: draft.title, body: draft.body, url: draft.url, hasFlair: flair != nil, images: draft.images.count) ?? []
    }

    private func problem(_ field: PostProblem.Field) -> String? {
        if errorField == field, let error { return error }
        return problems.first { $0.field == field }?.message
    }

    private var working: Bool { adding || inlineTask != nil }

    var body: some View {
        Form {
            community
            Section {
                ConnectedChoice(options: kinds.map { (key: $0, label: $0.label) }, selected: draft.kind, onSelect: { draft.kind = $0 }, icon: { $0.icon })
                    .listRowBackground(Color.clear)
                    .listRowInsets(EdgeInsets())
            } footer: {
                if let p = problem(.kind) { ProblemText(p) }
            }
            content
            bodySection
            Section {
                if rules?.ocEnabled == true { Toggle("OC (original content)", isOn: $draft.oc) }
                Toggle("NSFW", isOn: $draft.nsfw)
                Toggle("Spoiler", isOn: $draft.spoiler)
                Toggle("Send me reply notifications", isOn: $draft.sendReplies)
            }
        }
        // An alert, not a row at the end of the form: that one was often under the keyboard.
        .alert(error ?? "", isPresented: Binding(get: { error != nil && !busy }, set: { if !$0 { error = nil } })) {
            if errorField == .flair, !flairs.isEmpty { Button("Pick a flair") { pickFlair() } }
            if errorField == .community { Button("Choose a community") { chooseCommunity() } }
            Button("OK", role: .cancel) {}
        }
        .sheet(isPresented: $showPreview) { PostPreview(draft: draft, flair: flair) }
        // Dragging the form down closes the keyboard (it covered the buttons under the text).
        .scrollDismissesKeyboard(.interactively)
        .navigationTitle("New post")
        .navigationSubtitle(storedKey != nil && draft.hasContent && !busy ? "Draft saved" : "")
        .navigationBarTitleDisplayMode(.inline)
        // Leaving while a file is still being added or uploaded: asked first.
        .navigationBarBackButtonHidden(working)
        .toolbar(.hidden, for: .tabBar)
        .toolbar {
            if working {
                ToolbarItem(placement: .topBarLeading) {
                    Button("Back", systemImage: "chevron.backward", action: leave)
                }
            }
            ToolbarItem(placement: .primaryAction) {
                Button("Preview", systemImage: "eye") { showPreview = true }
                    .disabled(busy)
            }
            ToolbarItem(placement: .confirmationAction) {
                Button(action: submit) {
                    if busy { ProgressView() } else { Text("Post") }
                }
                .buttonStyle(.glassProminent)
                .disabled(busy || working)
            }
        }
        .onChange(of: draft) { old, new in
            if errorField != nil, old.title != new.title || old.body != new.body || old.url != new.url || old.kind != new.kind {
                errorField = nil
            }
            saveDraft()
        }
        .onChange(of: flair) { saveDraft() }
        .onChange(of: subredditFocused) { if !subredditFocused { commitCommunity() } }
        .onChange(of: imagePicks) { _, items in if !items.isEmpty { addImages(items) } }
        .onChange(of: videoPick) { _, item in if let item { addVideo(item) } }
        .onChange(of: inlineItem) { _, item in if let item { addInline(item) } }
        .photosPicker(isPresented: $showInlinePicker, selection: $inlineItem, matching: .any(of: [.images, .videos]))
        .task { commitCommunity() }
    }

    // MARK: - Sections

    private var community: some View {
        Section {
            HStack(spacing: 2) {
                Text("r/").foregroundStyle(.secondary)
                TextField("Community", text: $draft.subreddit)
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled()
                    .submitLabel(.next)
                    .focused($subredditFocused)
                    .onSubmit(commitCommunity)
                Button("Choose a community", systemImage: "magnifyingglass", action: chooseCommunity)
                    .labelStyle(.iconOnly)
                    .buttonStyle(.borderless)
            }
            TextField("Title", text: $draft.title, axis: .vertical)
                .lineLimit(1...4)
            if lengthCounter(draft.title, limit: TextLimit.title) != nil {
                LengthCounter(text: draft.title, limit: TextLimit.title)
            }
            if let p = problem(.title) { ProblemText(p) }
            flairRow
            if let guidelines = rules?.guidelines {
                DisclosureGroup("Posting rules") {
                    RedditMarkdown(text: guidelines, fontSize: 14)
                        .padding(.vertical, 4)
                }
            }
        } footer: {
            if communityMissing {
                ProblemText("There's no community r/\(name).")
            } else if let p = problem(.community) {
                ProblemText(p)
            }
        }
    }

    @ViewBuilder private var flairRow: some View {
        let required = rules?.flairRequired == true
        if !flairs.isEmpty || required {
            // One row that opens a searchable picker (#87): a menu of every flair was too crowded in big subs.
            Button {
                if flairs.isEmpty { loadFlairs(name) } else { pickFlair() }
            } label: {
                VStack(alignment: .leading, spacing: 4) {
                    HStack {
                        Text("Flair").foregroundStyle(.primary)
                        if required {
                            Text("Required").font(.caption.bold()).foregroundStyle(flair == nil ? Color.red : Color.secondary)
                        }
                        Spacer()
                        if let flair {
                            FlairTemplateLabel(flair: flair)
                        } else if flairsLoading {
                            ProgressView()
                        } else if flairs.isEmpty {
                            Text("Couldn't load · Retry").foregroundStyle(.tint)
                        } else {
                            Text("None (\(flairs.count))").foregroundStyle(.secondary)
                        }
                        Image(systemName: "chevron.right").font(.footnote.weight(.semibold)).foregroundStyle(.tertiary)
                    }
                    if errorField == .flair, let error { ProblemText(error) }
                }
                .contentShape(.rect)
            }
            .buttonStyle(.plain)
        }
    }

    /// The types the community takes, and the one in use even if it doesn't (with a note).
    private var kinds: [PostKind] {
        guard let rules else { return PostKind.allCases }
        return PostKind.allCases.filter { $0 == draft.kind || ($0 == .images ? rules.allowsImages || rules.allowsGalleries : rules.allows($0)) }
    }

    @ViewBuilder private var content: some View {
        switch draft.kind {
        case .text:
            EmptyView()
        case .link:
            Section {
                TextField("URL", text: $draft.url)
                    .keyboardType(.URL)
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled()
            } footer: {
                if let p = problem(.url) { ProblemText(p) }
            }
        case .images:
            Section {
                ComposeImagesEditor(files: $draft.images, picks: $imagePicks, adding: adding, maxCount: rules?.galleryMax ?? 20)
            } footer: {
                if let p = problem(.media) { ProblemText(p) }
            }
            .listRowInsets(EdgeInsets())
        case .video:
            Section {
                PhotosPicker(selection: $videoPick, matching: .videos) {
                    if let video = draft.video {
                        ComposeThumbnail(file: video)
                            .frame(height: 180)
                            .overlay(alignment: .bottom) {
                                Text("Tap to choose another video")
                                    .font(.caption.bold())
                                    .foregroundStyle(.white)
                                    .padding(.horizontal, 8)
                                    .padding(.vertical, 3)
                                    .background(.black.opacity(0.55), in: .capsule)
                                    .padding(8)
                            }
                    } else {
                        ComposePickerBox(label: adding ? "Adding…" : "Tap to choose a video", icon: "video.badge.plus")
                    }
                }
                .buttonStyle(.plain)
                .disabled(adding)
            } footer: {
                if let p = problem(.media) { ProblemText(p) }
            }
            .listRowInsets(EdgeInsets())
        }
    }

    /// The post's text: every type can have some, as in Reddit's app.
    @ViewBuilder private var bodySection: some View {
        if draft.kind == .text, rules?.bodyPolicy == .notAllowed, draft.body.isBlank {
            Section {
                Text("This community takes titles only.").foregroundStyle(.secondary)
            }
        } else {
            Section {
                MediaTextEditor(
                    text: $draft.body, selection: $selection,
                    placeholder: draft.kind != .text ? "Text (Markdown, optional)"
                        : rules?.bodyPolicy == .required ? "Body (Markdown, required here)" : "Body (Markdown, optional)",
                    // The form scrolls: the field grows with the text instead of scrolling inside it.
                    minLines: draft.kind == .text ? 6 : 3, maxLines: 10_000,
                    // Above the keyboard, which otherwise covers the buttons below the field.
                    keyboardActions: bodyKeyboardActions
                )
                if lengthCounter(draft.body, limit: TextLimit.postBody) != nil {
                    LengthCounter(text: draft.body, limit: TextLimit.postBody)
                }
                if let p = problem(.body) { ProblemText(p) }
                MarkdownToolbar(text: $draft.body, selection: $selection)
                if draft.kind == .text {
                    // Photos and videos in the text, as the official app has them: uploaded
                    // when picked, and in the body as ![img](id) where the cursor was.
                    PhotosPicker(selection: $inlineItem, matching: .any(of: [.images, .videos])) {
                        if inlineTask != nil {
                            HStack(spacing: 8) {
                                ProgressView()
                                Text("Uploading…")
                            }
                        } else {
                            Label("Photo or video", systemImage: "photo.badge.plus")
                        }
                    }
                    .disabled(inlineTask != nil || busy)
                }
                Button("GIF", systemImage: "photo.stack") {
                    Task {
                        guard let gif = await showGiphyPicker() else { return }
                        insertAtCursor(gif)
                    }
                }
            } footer: {
                if InlineMedia.contains(draft.body) {
                    Text("Each ![img](…), ![gif](…) or ![video](…) line is a file you added: it shows in the post where it is. Delete the line to remove it.")
                }
            }
        }
    }

    /// The body's bar above the keyboard: Photo or video (text posts), GIF, then Done.
    private var bodyKeyboardActions: [KeyboardAction] {
        var actions: [KeyboardAction] = []
        if draft.kind == .text {
            actions.append(KeyboardAction(title: "Photo or video", systemImage: "photo.badge.plus", enabled: inlineTask == nil && !busy) {
                showInlinePicker = true
            })
        }
        actions.append(KeyboardAction(title: "GIF", systemImage: "photo.stack") {
            Task {
                guard let gif = await showGiphyPicker() else { return }
                insertAtCursor(gif)
            }
        })
        return actions
    }

    // MARK: - Community, flairs, rules

    private func chooseCommunity() {
        Task {
            let picked: String? = await Overlays.show(detents: [.medium, .large]) { done in CommunityPicker(done: done) }
            if let picked {
                draft.subreddit = picked
                commitCommunity()
            }
        }
    }

    /// The community field was left or picked: its flairs, its rules, and its draft.
    private func commitCommunity() {
        let n = name
        if n.caseInsensitiveCompare(committed) == .orderedSame {
            // The same one: only a failed flair load is tried again.
            if !n.isEmpty, flairs.isEmpty, !flairsLoading { loadFlairs(n) }
            return
        }
        committed = n
        // The old community's flair never goes to the new one, even while its list loads.
        let keepFlair = draft.flairId
        flair = nil
        flairs = []
        rules = nil
        communityMissing = false
        guard !n.isEmpty else { return }
        switchDraft(to: n)
        loadFlairs(n, restoring: keepFlair)
        Task {
            let (r, missing) = await app.repository.getPostRules(n)
            guard committed.caseInsensitiveCompare(n) == .orderedSame else { return } // another one since
            rules = r
            communityMissing = missing
            // A type the community doesn't take, with nothing in it yet: its first one that it does.
            if let r, !r.allows(draft.kind, images: max(draft.images.count, 1)), draft.images.isEmpty, draft.video == nil, draft.url.isBlank,
               let first = PostKind.allCases.first(where: { $0 == .images ? r.allowsImages || r.allowsGalleries : r.allows($0) }) {
                draft.kind = first
            }
        }
    }

    private func loadFlairs(_ n: String, restoring id: String? = nil) {
        flairsLoading = true
        Task {
            let list = await app.repository.getLinkFlairs(n)
            // Typing A then B quickly: A's slower answer doesn't replace B's.
            guard committed.caseInsensitiveCompare(n) == .orderedSame else { return }
            flairsLoading = false
            flairs = list
            if let id = id ?? draft.flairId, flair == nil, var match = list.first(where: { $0.id == id }) {
                if match.editable, let text = draft.flairText?.nilIfEmpty { match.text = text }
                flair = match
            }
        }
    }

    private func pickFlair() {
        Task {
            if let pick = await pickLinkFlair(name, flairs: flairs, current: flair) { flair = pick.flair }
        }
    }

    /// Another community's draft: this one moves there, or that one opens instead.
    private func switchDraft(to n: String) {
        let key = PostDraftKey.of(n)
        guard key != storedKey, let other = PostDraft.decode(app.drafts.get(key)), other.hasContent else { return }
        if !draft.hasContent {
            if let storedKey { app.drafts.clear(storedKey) }
            draft = other
            draft.subreddit = n
            storedKey = key
            return
        }
        Task {
            let open = await Overlays.alert(
                "You have a draft for r/\(n)",
                message: "Open that draft, or replace it with this post?",
                buttons: [(title: "Open that draft", role: nil, value: true), (title: "Replace it", role: .destructive, value: false)]
            )
            if open == true {
                draft = other
                draft.subreddit = n
                storedKey = key
                let flairId = other.flairId
                flair = nil
                loadFlairs(n, restoring: flairId)
            } else {
                other.images.forEach { $0.delete() }
                other.video?.delete()
                other.deleteInlineCopies()
                saveDraft()
            }
        }
    }

    // MARK: - Draft

    private func saveDraft() {
        var d = draft
        d.flairId = flair?.id
        d.flairText = flair?.text
        // Kept under the community it was last placed in (typing a name doesn't move it each letter).
        let key = PostDraftKey.of(committed)
        if let storedKey, storedKey != key { app.drafts.clear(storedKey) }
        if d.hasContent {
            var info = JsonObject()
            info["kind"] = .string("post")
            app.drafts.save(key, d.encoded, info: info)
            storedKey = key
        } else {
            app.drafts.clear(key)
            storedKey = nil
        }
    }

    // MARK: - Media

    private func addImages(_ items: [PhotosPickerItem]) {
        adding = true
        Task {
            defer {
                adding = false
                imagePicks = []
            }
            for item in items {
                do {
                    let picked = try await readPicked(item, isVideo: false)
                    draft.images.append(try ComposeFile.keep(picked))
                } catch {
                    self.error = errorText(error)
                }
            }
        }
    }

    private func addVideo(_ item: PhotosPickerItem) {
        adding = true
        Task {
            defer {
                adding = false
                videoPick = nil
            }
            do {
                let picked = try await readPicked(item, isVideo: true)
                let file = try ComposeFile.keep(picked)
                draft.video?.delete()
                draft.video = file
            } catch {
                self.error = errorText(error)
            }
        }
    }

    /// Uploads a picked photo or video and puts its line in the body at the cursor.
    private func addInline(_ item: PhotosPickerItem) {
        inlineTask = Task {
            defer {
                inlineTask = nil
                inlineItem = nil
            }
            do {
                let isVideo = item.supportedContentTypes.contains { $0.conforms(to: .movie) }
                let file = try await readPicked(item, isVideo: isVideo)
                let uploaded = try await app.repository.uploadInlineMedia(file.bytes, filename: file.filename, mimeType: file.mimeType)
                if Task.isCancelled { return }
                // The preview shows a local copy: the upload can't be read until the post exists.
                let local = try? ComposeFile.keep(file)
                draft.inlineUrls[uploaded.assetId] = local.map { PostDraft.localPrefix + $0.id } ?? uploaded.url
                insertAtCursor(uploaded.line)
            } catch {
                if Task.isCancelled || error is CancellationError { return }
                self.error = errorText(error)
            }
        }
    }

    /// `block` as a paragraph of its own where the cursor is (the end if there's none).
    private func insertAtCursor(_ block: String) {
        var (start, end) = (-1, -1)
        if case .selection(let range)? = selection?.indices, range.upperBound <= draft.body.endIndex {
            (start, end) = (range.lowerBound.utf16Offset(in: draft.body), range.upperBound.utf16Offset(in: draft.body))
        }
        let edit = mdInsertBlock(draft.body, start, end, block)
        draft.body = edit.text
        selection = TextSelection(insertionPoint: String.Index(utf16Offset: edit.selEnd, in: edit.text))
    }

    // MARK: - Posting

    private func submit() {
        let t = draft.title.trimmed
        let body = draft.body.trimmed
        var check: PostProblem?
        if name.isEmpty {
            check = PostProblem(field: .community, message: "Choose a community to post in.")
        } else if communityMissing {
            check = PostProblem(field: .community, message: "There's no community r/\(name).")
        } else if t.isEmpty {
            check = PostProblem(field: .title, message: "Add a title.")
        } else if redditLength(t) > TextLimit.title {
            check = PostProblem(field: .title, message: "The title is too long: the most Reddit takes is \(TextLimit.title) characters.")
        } else if redditLength(body) > TextLimit.postBody {
            check = PostProblem(field: .body, message: "The text is too long: the most Reddit takes is \(TextLimit.postBody) characters.")
        } else if draft.kind == .link, draft.url.isBlank {
            check = PostProblem(field: .url, message: "Enter a URL for a link post.")
        } else if draft.kind == .images, draft.images.isEmpty {
            check = PostProblem(field: .media, message: "Pick an image, or several for a gallery.")
        } else if draft.kind == .video, draft.video == nil {
            check = PostProblem(field: .media, message: "Pick a video to upload.")
        } else {
            check = problems.first
        }
        if let check {
            errorField = check.field
            error = check.message
            if check.field == .flair, !flairs.isEmpty { error = nil; pickFlair() }
            return
        }
        error = nil
        errorField = nil
        busy = true
        let repo = app.repository
        let d = draft
        let flair = flair
        let n = name
        Task {
            do {
                var id: String?
                var ocSent = false
                switch d.kind {
                case .text:
                    // Photos or videos in it: Reddit takes the body as richtext only.
                    let richtext = InlineMedia.contains(body) ? try await repo.richtextJson(body) : nil
                    id = try await repo.submitPost(n, title: t, kind: "self", text: body, nsfw: d.nsfw, spoiler: d.spoiler, sendReplies: d.sendReplies, flair: flair, richtextJson: richtext)
                case .link:
                    id = try await repo.submitPost(n, title: t, kind: "link", text: body, url: d.url.trimmed, nsfw: d.nsfw, spoiler: d.spoiler, sendReplies: d.sendReplies, flair: flair)
                case .images where d.images.count == 1:
                    let img = try d.images[0].read()
                    let uploaded = try await repo.uploadImage(img.bytes, filename: img.filename, mimeType: img.mimeType)
                    id = try await repo.submitPost(n, title: t, kind: "image", text: body, url: uploaded, nsfw: d.nsfw, spoiler: d.spoiler, sendReplies: d.sendReplies, flair: flair)
                case .images:
                    var items: [RedditRepository.GalleryItem] = []
                    for (i, file) in d.images.enumerated() {
                        let img = try file.read()
                        let asset = try await repo.uploadMediaAsset(img.bytes, filename: "image\(i).\(img.filename.substringAfter(".", missing: "jpg"))", mimeType: img.mimeType)
                        items.append(.init(mediaId: asset.assetId, caption: String(file.caption.trimmed.prefix(180)), link: file.link.trimmed))
                    }
                    id = try await repo.submitGalleryPost(n, title: t, items: items, text: body, nsfw: d.nsfw, spoiler: d.spoiler, oc: d.oc, sendReplies: d.sendReplies, flair: flair)
                    ocSent = true
                case .video:
                    let v = try d.video!.read()
                    let posterBytes = await posterFrame(v.bytes)
                    let uploaded = try await repo.uploadMediaAsset(v.bytes, filename: v.filename, mimeType: "video/mp4")
                    let poster = try await repo.uploadMediaAsset(posterBytes, filename: "poster.jpg", mimeType: "image/jpeg")
                    id = try await repo.submitVideoPost(n, title: t, videoUrl: uploaded.url, posterUrl: poster.url, text: body, nsfw: d.nsfw, spoiler: d.spoiler, sendReplies: d.sendReplies, flair: flair)
                }
                UINotificationFeedbackGenerator().notificationOccurred(.success)
                // Posted: nothing left to keep.
                if let storedKey { app.drafts.clear(storedKey) }
                storedKey = nil
                d.images.forEach { $0.delete() }
                d.video?.delete()
                d.deleteInlineCopies()
                // Image posts (and at times galleries and videos) come back without their id:
                // the post is found among yours, so it still opens.
                var postId = id?.nilIfEmpty
                if postId == nil { postId = await repo.findMyNewPost(subreddit: n, title: t) }
                if d.oc, !ocSent, let postId { try? await repo.setOriginalContent(postId, subreddit: n) }
                nav.pop()
                if let postId {
                    nav.push(.post(subreddit: n, postId: postId))
                } else {
                    nav.showSnackbar("Posted to r/\(n)")
                }
            } catch let e as SubmitError {
                UINotificationFeedbackGenerator().notificationOccurred(.error)
                busy = false
                errorField = e.target
                error = e.errorDescription
            } catch {
                UINotificationFeedbackGenerator().notificationOccurred(.error)
                busy = false
                errorField = nil
                self.error = errorText(error)
            }
        }
    }

    private func leave() {
        Task {
            let ok = await Overlays.alert(
                inlineTask != nil ? "Stop the upload?" : "Leave while adding?",
                message: "Your post is kept as a draft; the file being added isn't.",
                buttons: [(title: "Stay", role: .cancel, value: false), (title: "Leave", role: .destructive, value: true)]
            )
            if ok == true {
                inlineTask?.cancel()
                nav.pop()
            }
        }
    }
}

/// A red line under a field: what the community or Reddit won't take.
private struct ProblemText: View {
    let text: String
    init(_ text: String) { self.text = text }

    var body: some View {
        Text(text).font(.caption).foregroundStyle(.red)
    }
}
