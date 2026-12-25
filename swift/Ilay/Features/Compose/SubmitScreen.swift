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
    /// The key whose kept draft is another New post screen's (it was being sent as this one
    /// opened, or moved there): this post is never saved over it.
    @State private var heldKey: String?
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
    /// What a long send is doing ("Uploading 2 of 5…"), under the title.
    @State private var busyLabel: String?
    /// "You have a draft for r/x" is up: nothing is saved until it's answered.
    @State private var askingDraft = false
    @State private var error: String?
    /// Where the alert's error is, for its "fix" button and the field's red line.
    @State private var errorField: PostProblem.Field?
    @State private var flairs: [Flair] = []
    @State private var flair: Flair?
    @State private var flairsLoading = false
    /// The flairs couldn't be loaded (not: the community has none).
    @State private var flairsFailed = false
    @State private var rules: PostRules?
    @State private var communityMissing = false
    @State private var showPreview = false
    @FocusState private var subredditFocused: Bool
    /// This screen, for a send that outlives it: two New post screens are equal routes,
    /// so the stack's top can't tell which one a finished post belongs to.
    @State private var presence = Presence()

    private final class Presence {
        var gone = false
    }

    init(subreddit: String?) {
        let given = subreddit?.trimmed.removePrefix("r/").nilIfEmpty
        // Each community has its own draft: opening New post from r/B never brings
        // r/A's half-written post along.
        var key = given.map(PostDraftKey.of) ?? PostDraftKey.none
        // Not one that's being sent right now (New post opened again meanwhile): Post would send it twice.
        var loaded = app.drafts.isSending(key) ? nil : PostDraft.decode(app.drafts.get(key))
        if loaded == nil, let given, !app.drafts.isSending(PostDraftKey.none), let old = PostDraft.decode(app.drafts.get(PostDraftKey.none)),
           old.subreddit.trimmed.removePrefix("r/").caseInsensitiveCompare(given) == .orderedSame {
            // A draft from before there was one per community.
            loaded = old
            key = PostDraftKey.none
        }
        var d = loaded ?? PostDraft()
        if let given { d.subreddit = given }
        _draft = State(initialValue: d)
        _storedKey = State(initialValue: loaded == nil ? nil : key)
        _heldKey = State(initialValue: loaded == nil && app.drafts.isSending(key) ? key : nil)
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
        .navigationSubtitle(busyLabel ?? (storedKey != nil && draft.hasContent && !busy ? "Draft saved" : ""))
        .navigationBarTitleDisplayMode(.inline)
        // Leaving while a file is still being added or uploaded, or the post is being sent: asked first.
        .navigationBarBackButtonHidden(working || busy)
        .toolbar(.hidden, for: .tabBar)
        .toolbar {
            if working || busy {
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
        .onAppear { presence.gone = false }
        .onDisappear { presence.gone = true }
        .task {
            commitCommunity()
            // Kept copies no post draft names any more (posted, deleted, a draft given up).
            ComposeFile.purge(keeping: app.prefs.keys().filter { $0.hasPrefix("draft_\(PostDraftKey.none)") }.compactMap { app.prefs.getString($0) })
        }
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
        if !flairs.isEmpty || flairsFailed || required {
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
                        } else if flairsFailed {
                            Text("Couldn't load the flairs · Tap to try again").foregroundStyle(.tint)
                        } else if flairs.isEmpty {
                            // Required, and the community has none to pick (Reddit has the last word).
                            Text("None here").foregroundStyle(.secondary)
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
            if !n.isEmpty, flairsFailed, !flairsLoading { loadFlairs(n) }
            return
        }
        let from = committed
        let oldFlair = flair
        committed = n
        // The old community's flair never goes to the new one, even while its list loads.
        let keepFlair = draft.flairId
        flair = nil
        flairs = []
        flairsFailed = false
        rules = nil
        communityMissing = false
        switchDraft(to: n, from: from, flair: oldFlair)
        // The draft moves with it now, not at its next change (nothing while it's asked which to keep).
        if let storedKey, storedKey != PostDraftKey.of(n) { saveDraft() }
        guard !n.isEmpty else { return }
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
        flairsFailed = false
        Task {
            // nil: the request failed, which shows and can be tried again (no flairs is an empty list).
            let loaded = try? await app.repository.loadLinkFlairs(n)
            // Typing A then B quickly: A's slower answer doesn't replace B's.
            guard committed.caseInsensitiveCompare(n) == .orderedSame else { return }
            flairsLoading = false
            flairsFailed = loaded == nil
            let list = loaded ?? []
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

    /// Another community's draft: it opens when nothing is written yet; else it's asked which
    /// of the two to keep, and Cancel puts the post back in the community it was in (`from`,
    /// with its `flair`).
    private func switchDraft(to n: String, from: String, flair oldFlair: Flair?) {
        let key = PostDraftKey.of(n)
        guard key != storedKey, !app.drafts.isSending(key), let other = PostDraft.decode(app.drafts.get(key)), other.hasContent else { return }
        if !draft.hasContent {
            if let storedKey { app.drafts.clear(storedKey) }
            draft = other
            draft.subreddit = n
            storedKey = key
            heldKey = nil
            return
        }
        askingDraft = true
        Task {
            let choice = await Overlays.alert(
                n.isEmpty ? "You have a draft with no community" : "You have a draft for r/\(n)",
                message: "Open that draft and drop this post, or replace it with this post?",
                buttons: [
                    (title: "Open that draft", role: nil, value: "open"),
                    (title: "Replace it", role: .destructive, value: "replace"),
                    (title: "Cancel", role: .cancel, value: "cancel"),
                ]
            )
            askingDraft = false
            switch choice {
            case "open":
                // This post is given up: its draft goes, and its files with it.
                if let storedKey { app.drafts.clear(storedKey) }
                draft.deleteFiles()
                draft = other
                draft.subreddit = n
                storedKey = key
                heldKey = nil
                let flairId = other.flairId
                flair = nil
                if !n.isEmpty { loadFlairs(n, restoring: flairId) }
            case "replace":
                other.deleteFiles()
                heldKey = nil
                saveDraft()
            default:
                // Both drafts stay: the post goes back to the community it was in.
                draft.subreddit = from
                commitCommunity()
                flair = oldFlair
            }
        }
    }

    // MARK: - Draft

    private func saveDraft() {
        // Not while it's asked which draft to keep, nor once it's sending or sent (the
        // screen going away mustn't keep the post again).
        if askingDraft || busy { return }
        var d = draft
        d.flairId = flair?.id
        d.flairText = flair?.text
        // Kept under the community it was last placed in (typing a name doesn't move it each
        // letter), and as that community's: the name being typed isn't one yet.
        d.subreddit = committed
        let key = PostDraftKey.of(committed)
        // Another screen's post is going out under this key: this one stays in memory, and
        // is kept once that draft is gone (sent; one that failed stays, as it's the one kept).
        if app.drafts.isSending(key) { heldKey = key }
        if heldKey == key {
            if app.drafts.isSending(key) || app.drafts.get(key) != nil { return }
            heldKey = nil
        }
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
        // Everything in the way at once, as Android lists it, not one a try.
        var all: [PostProblem] = []
        if name.isEmpty {
            all.append(PostProblem(field: .community, message: "Choose a community to post in."))
        } else if communityMissing {
            all.append(PostProblem(field: .community, message: "There's no community r/\(name)."))
        }
        if t.isEmpty {
            all.append(PostProblem(field: .title, message: "Add a title."))
        } else if redditLength(t) > TextLimit.title {
            all.append(PostProblem(field: .title, message: "The title is too long: the most Reddit takes is \(TextLimit.title) characters."))
        }
        if redditLength(body) > TextLimit.postBody {
            all.append(PostProblem(field: .body, message: "The text is too long: the most Reddit takes is \(TextLimit.postBody) characters."))
        }
        if draft.kind == .link, draft.url.isBlank {
            all.append(PostProblem(field: .url, message: "Enter a URL for a link post."))
        } else if draft.kind == .images, draft.images.isEmpty {
            all.append(PostProblem(field: .media, message: "Pick an image, or several for a gallery."))
        } else if draft.kind == .video, draft.video == nil {
            all.append(PostProblem(field: .media, message: "Pick a video to upload."))
        }
        // The community's own rules: one a field, so a too-long title isn't said twice.
        for p in problems where !all.contains(where: { $0.field == p.field }) { all.append(p) }
        if let first = all.first {
            errorField = first.field
            error = all.count == 1 ? first.message : "Fix these first:\n" + all.map { "• \($0.message)" }.joined(separator: "\n")
            if all.count == 1, first.field == .flair, !flairs.isEmpty { error = nil; pickFlair() }
            return
        }
        error = nil
        errorField = nil
        busy = true
        let repo = app.repository
        let d = draft
        let flair = flair
        let n = name
        // Read now: the screen may be gone when the send ends (Back, asked first), and its
        // state and environment with it.
        let key = storedKey
        let ocAllowed = rules?.ocEnabled == true
        let nav = app.navigator
        // This screen: popped at the end only if it's still there.
        let screen = presence
        let user = app.session.username
        if let key { app.drafts.setSending(key, user: user, true) }
        // Before every request: `repo` follows the session, so after an account switch the
        // rest of the post would go out as the other account.
        func sameAccount() throws {
            if app.session.username != user { throw AppException("You switched accounts, so this wasn't sent") }
        }
        Task {
            defer { if let key { app.drafts.setSending(key, user: user, false) } }
            do {
                var id: String?
                var ocSent = false
                switch d.kind {
                case .text:
                    // Photos or videos in it: Reddit takes the body as richtext only.
                    try sameAccount()
                    let richtext = InlineMedia.contains(body) ? try await repo.richtextJson(body) : nil
                    try sameAccount()
                    id = try await repo.submitPost(n, title: t, kind: "self", text: body, nsfw: d.nsfw, spoiler: d.spoiler, sendReplies: d.sendReplies, flair: flair, richtextJson: richtext)
                case .link:
                    try sameAccount()
                    id = try await repo.submitPost(n, title: t, kind: "link", text: body, url: d.url.trimmed, nsfw: d.nsfw, spoiler: d.spoiler, sendReplies: d.sendReplies, flair: flair)
                case .images where d.images.count == 1:
                    let img = try d.images[0].read()
                    busyLabel = "Uploading…"
                    try sameAccount()
                    let uploaded = try await repo.uploadImage(img.bytes, filename: img.filename, mimeType: img.mimeType)
                    try sameAccount()
                    id = try await repo.submitPost(n, title: t, kind: "image", text: body, url: uploaded, nsfw: d.nsfw, spoiler: d.spoiler, sendReplies: d.sendReplies, flair: flair)
                case .images:
                    var items: [RedditRepository.GalleryItem] = []
                    for (i, file) in d.images.enumerated() {
                        let img = try file.read()
                        busyLabel = "Uploading \(i + 1) of \(d.images.count)…"
                        try sameAccount()
                        let asset = try await repo.uploadMediaAsset(img.bytes, filename: "image\(i).\(img.filename.substringAfter(".", missing: "jpg"))", mimeType: img.mimeType)
                        items.append(.init(mediaId: asset.assetId, caption: String(file.caption.trimmed.prefix(180)), link: file.link.trimmed))
                    }
                    busyLabel = nil
                    try sameAccount()
                    id = try await repo.submitGalleryPost(n, title: t, items: items, text: body, nsfw: d.nsfw, spoiler: d.spoiler, oc: d.oc && ocAllowed, sendReplies: d.sendReplies, flair: flair)
                    ocSent = true
                case .video:
                    let v = try d.video!.read()
                    busyLabel = "Uploading video…"
                    let posterBytes = await posterFrame(v.bytes)
                    try sameAccount()
                    let uploaded = try await repo.uploadMediaAsset(v.bytes, filename: v.filename, mimeType: "video/mp4")
                    try sameAccount()
                    let poster = try await repo.uploadMediaAsset(posterBytes, filename: "poster.jpg", mimeType: "image/jpeg")
                    try sameAccount()
                    id = try await repo.submitVideoPost(n, title: t, videoUrl: uploaded.url, posterUrl: poster.url, text: body, nsfw: d.nsfw, spoiler: d.spoiler, sendReplies: d.sendReplies, flair: flair)
                }
                busyLabel = nil
                UINotificationFeedbackGenerator().notificationOccurred(.success)
                // Posted: nothing left to keep (the poster's draft, whoever is signed in by now).
                if let key { app.drafts.clear(key, user: user) }
                storedKey = nil
                d.images.forEach { $0.delete() }
                d.video?.delete()
                d.deleteInlineCopies()
                // Image posts (and at times galleries and videos) come back without their id:
                // the post is found among yours, so it still opens.
                var postId = id?.nilIfEmpty
                if postId == nil {
                    busyLabel = "Opening your post…"
                    postId = await repo.findMyNewPost(subreddit: n, title: t)
                }
                // The OC tag only where the community has it, as Kotlin; refused, it says so.
                var ocRefused = false
                if d.oc, ocAllowed, !ocSent, let postId {
                    do { try await repo.setOriginalContent(postId, subreddit: n) } catch { ocRefused = true }
                }
                // The screen is still there: on to the post. Left meanwhile: only the word that it went up.
                if nav.showingHome, !screen.gone {
                    nav.pop()
                    if let postId { nav.push(.post(subreddit: n, postId: postId)) }
                    if ocRefused {
                        nav.showSnackbar("Posted, but Reddit didn't take the OC tag")
                    } else if postId == nil {
                        nav.showSnackbar("Posted to r/\(n)")
                    }
                } else {
                    nav.showSnackbar(ocRefused ? "Posted, but Reddit didn't take the OC tag" : "Posted to r/\(n)")
                }
            } catch {
                UINotificationFeedbackGenerator().notificationOccurred(.error)
                busy = false
                busyLabel = nil
                let reddit = error as? SubmitError
                errorField = reddit?.target
                self.error = reddit?.errorDescription ?? errorText(error)
                // Left meanwhile: the alert has no screen to show on.
                if !nav.showingHome || screen.gone {
                    nav.showSnackbar("Your post wasn't sent, and is kept as a draft: \(reddit?.errorDescription ?? errorText(error))")
                } else if app.session.username == user {
                    // What was changed while it was sending (nothing is saved meanwhile).
                    // Its send has ended by now: the draft is this screen's own again.
                    if let key { app.drafts.setSending(key, user: user, false) }
                    saveDraft()
                }
            }
        }
    }

    private func leave() {
        // Read now: the post may finish while the question is up, and the screen go with it.
        let sending = busy
        let nav = app.navigator
        let screen = presence
        Task {
            let ok = await Overlays.alert(
                sending ? "Leave while it's posting?" : inlineTask != nil ? "Stop the upload?" : "Leave while adding?",
                message: sending ? "Your post is still being sent, and will go up if Reddit takes it." : "Your post is kept as a draft; the file being added isn't.",
                buttons: [(title: "Stay", role: .cancel, value: false), (title: "Leave", role: .destructive, value: true)]
            )
            // Posted meanwhile: the screen has gone by itself.
            if ok == true, !screen.gone {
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
