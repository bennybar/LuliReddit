import AVFoundation
import PhotosUI
import SwiftUI

/// The Images post's pictures: a strip of thumbnails to remove, drag (or ⋯ move) into
/// order and, for a gallery, give a caption and link each; and a tile to add more.
/// One picture posts as an image, more as a gallery.
struct ComposeImagesEditor: View {
    @Binding var files: [ComposeFile]
    @Binding var picks: [PhotosPickerItem]
    let adding: Bool
    var maxCount = 20
    @State private var editingId: String?

    private var gallery: Bool { files.count > 1 }

    var body: some View {
        if files.isEmpty {
            PhotosPicker(selection: $picks, maxSelectionCount: maxCount, matching: .images) {
                ComposePickerBox(label: adding ? "Adding…" : "Tap to choose images: one, or up to \(maxCount) for a gallery", icon: "photo.badge.plus")
            }
            .buttonStyle(.plain)
            .disabled(adding)
        } else {
            VStack(alignment: .leading, spacing: 8) {
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 10) {
                        ForEach(Array(files.enumerated()), id: \.element.id) { i, file in
                            thumb(file, index: i)
                        }
                        if files.count < maxCount {
                            PhotosPicker(selection: $picks, maxSelectionCount: maxCount - files.count, matching: .images) {
                                ZStack {
                                    RoundedRectangle(cornerRadius: 14).fill(Color(.secondarySystemFill))
                                    if adding { ProgressView() } else { Image(systemName: "plus").font(.title2).foregroundStyle(.secondary) }
                                }
                                .frame(width: 96, height: 96)
                            }
                            .buttonStyle(.plain)
                            .disabled(adding)
                            .accessibilityLabel("Add images")
                        }
                    }
                    .padding(.horizontal, 16)
                    .padding(.vertical, 4)
                }
                Text(gallery ? "Gallery of \(files.count) · drag to reorder, tap one for a caption" : "One image · add more for a gallery")
                    .font(.caption)
                    .foregroundStyle(.secondary)
                    .padding(.horizontal, 16)
            }
            .padding(.vertical, 10)
            .sheet(isPresented: Binding(get: { editingId != nil }, set: { if !$0 { editingId = nil } })) {
                if let i = files.firstIndex(where: { $0.id == editingId }) {
                    CaptionEditor(file: $files[i], number: i + 1, count: files.count)
                        .presentationDetents([.medium])
                }
            }
        }
    }

    private func thumb(_ file: ComposeFile, index i: Int) -> some View {
        ComposeThumbnail(file: file)
            .frame(width: 96, height: 96)
            .clipShape(.rect(cornerRadius: 14))
            .overlay(alignment: .topTrailing) {
                Button { remove(file) } label: {
                    Image(systemName: "xmark.circle.fill")
                        .font(.title3)
                        .symbolRenderingMode(.palette)
                        .foregroundStyle(.white, .black.opacity(0.6))
                }
                .buttonStyle(.plain)
                .padding(4)
                .accessibilityLabel("Remove image \(i + 1)")
            }
            .overlay(alignment: .bottomLeading) {
                if gallery {
                    HStack(spacing: 3) {
                        Text("\(i + 1)")
                        if !file.caption.isBlank || !file.link.isBlank { Image(systemName: "text.bubble") }
                    }
                    .font(.caption2.bold())
                    .foregroundStyle(.white)
                    .padding(.horizontal, 6)
                    .padding(.vertical, 2)
                    .background(.black.opacity(0.55), in: .capsule)
                    .padding(5)
                }
            }
            .contentShape(.rect)
            .onTapGesture { if gallery { editingId = file.id } }
            .contextMenu {
                if gallery { Button("Caption and link", systemImage: "text.bubble") { editingId = file.id } }
                if i > 0 { Button("Move left", systemImage: "arrow.left") { files = movedItem(files, from: i, to: i - 1) } }
                if i < files.count - 1 { Button("Move right", systemImage: "arrow.right") { files = movedItem(files, from: i, to: i + 1) } }
                Button("Remove", systemImage: "trash", role: .destructive) { remove(file) }
            }
            .draggable(file.id)
            .dropDestination(for: String.self) { ids, _ in
                guard let id = ids.first, let from = files.firstIndex(where: { $0.id == id }) else { return false }
                withAnimation { files = movedItem(files, from: from, to: i) }
                return true
            }
            .accessibilityElement(children: .combine)
            .accessibilityLabel("Image \(i + 1) of \(files.count)")
    }

    private func remove(_ file: ComposeFile) {
        files.removeAll { $0.id == file.id }
        file.delete()
    }
}

/// A gallery image's caption (Reddit takes up to 180 characters) and link.
private struct CaptionEditor: View {
    @Binding var file: ComposeFile
    let number: Int
    let count: Int
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            Form {
                Section {
                    ComposeThumbnail(file: file)
                        .frame(height: 120)
                        .frame(maxWidth: .infinity)
                        .clipShape(.rect(cornerRadius: 14))
                        .listRowBackground(Color.clear)
                        .listRowInsets(EdgeInsets())
                }
                Section {
                    TextField("Caption (optional)", text: $file.caption, axis: .vertical)
                        .lineLimit(1...3)
                    if file.caption.count > 150 { LengthCounter(text: file.caption, limit: 180) }
                    TextField("Link (optional)", text: $file.link)
                        .keyboardType(.URL)
                        .textInputAutocapitalization(.never)
                        .autocorrectionDisabled()
                }
            }
            .navigationTitle("Image \(number) of \(count)")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) { Button("Done") { dismiss() } }
            }
        }
    }
}

/// A picked file's picture: the image, or a video's first frame.
struct ComposeThumbnail: View {
    let file: ComposeFile
    @State private var image: UIImage?

    var body: some View {
        ZStack {
            Color(.secondarySystemFill)
            if let image {
                Image(uiImage: image).resizable().scaledToFill()
            }
            if file.isVideo {
                Image(systemName: "play.circle.fill").font(.largeTitle).foregroundStyle(.white.opacity(0.9))
            }
        }
        .task(id: file.id) { image = await Self.load(file) }
    }

    private static func load(_ file: ComposeFile) async -> UIImage? {
        if file.isVideo {
            let generator = AVAssetImageGenerator(asset: AVURLAsset(url: file.url))
            generator.appliesPreferredTrackTransform = true
            generator.maximumSize = CGSize(width: 600, height: 600)
            return (try? await generator.image(at: .zero).image).map(UIImage.init(cgImage:))
        }
        guard let data = try? Data(contentsOf: file.url), let image = UIImage(data: data) else { return nil }
        return await image.byPreparingThumbnail(ofSize: CGSize(width: 400, height: 400))
    }
}

/// The tap-to-pick box of an empty Images or Video post.
struct ComposePickerBox: View {
    let label: String
    let icon: String

    var body: some View {
        VStack(spacing: 8) {
            Image(systemName: icon).font(.largeTitle).foregroundStyle(.secondary)
            Text(label).multilineTextAlignment(.center).padding(.horizontal, 16)
        }
        .frame(height: 150)
        .frame(maxWidth: .infinity)
        .background(Color(.secondarySystemFill))
        .contentShape(.rect)
    }
}
