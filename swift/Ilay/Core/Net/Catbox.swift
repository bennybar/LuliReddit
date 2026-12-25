import Foundation

/// Uploads bytes to catbox.moe — a free, anonymous file host (no account / API
/// key) that accepts images and video. Returns the public direct URL.
///
/// Used for media Reddit can't host natively: videos in comment replies and
/// any attachment in a private message. Anyone with the (unguessable) URL can
/// reach the file — surface that before uploading.
func uploadToCatbox(_ bytes: Data, filename: String) async throws -> String {
    var form = MultipartForm()
    form.add(name: "reqtype", value: "fileupload")
    form.add(name: "fileToUpload", filename: filename, data: bytes)
    var req = URLRequest(url: URL(string: "https://catbox.moe/user/api.php")!)
    req.httpMethod = "POST"
    req.setValue(form.contentType, forHTTPHeaderField: "Content-Type")
    req.httpBody = form.finished()
    // An upload that never finishes (a network that blocks or crawls to Catbox) ends with an
    // error instead of spinning on (#488): a minute and a half, plus a second per 50 KB.
    let limit = 90 + bytes.count / 50_000
    let slow = AppException("Catbox didn't finish the upload in time. Try again, or a smaller file.")
    let text: String
    do {
        text = try await withThrowingTaskGroup(of: String.self) { group in
            defer { group.cancelAll() }
            group.addTask { [req] in String(decoding: try await Http.session.send(req).body, as: UTF8.self).trimmed }
            group.addTask {
                try await Task.sleep(for: .seconds(limit))
                throw slow
            }
            // Whichever ends first: the answer, the upload's own error, or the time running out.
            return try await group.next() ?? ""
        }
    } catch let e as URLError where e.code == .timedOut {
        throw slow
    }
    // A web page instead of a link: something on the way (a network block page) answered.
    if text.hasPrefix("<") { throw AppException("Upload failed: Catbox couldn't be reached from this network") }
    if !text.hasPrefix("http") { throw AppException("Upload failed: \(text.nilIfEmpty ?? "empty response")") }
    return text
}
