import CryptoKit
import Foundation

/// Translations already made, so reopening a thread shows them at once and DeepL, Azure
/// or the AI key aren't asked (and paid) again. Keyed by the service that made it, the
/// target language and the source text (hashed). A small in-memory LRU over a disk LRU
/// of one file per text, capped at `maxBytes` (the least recently used go first).
/// Settings › Translation › Clear translation cache empties it. Same as Android's.
final class TranslationCache: @unchecked Sendable {
    static let shared = TranslationCache(directory: URL.cachesDirectory.appending(path: "translations"))

    private let directory: URL
    private let maxBytes: Int64
    private let memoryEntries: Int
    private let lock = NSLock()
    private var memory: [String: String] = [:]
    private var order: [String] = [] // least recently used first
    private var diskBytes: Int64 = -1 // read from disk on first use

    init(directory: URL, maxBytes: Int64 = 10 << 20, memoryEntries: Int = 500) {
        self.directory = directory
        self.maxBytes = maxBytes
        self.memoryEntries = memoryEntries
    }

    static func key(_ service: String, _ to: String, _ text: String) -> String {
        SHA256.hash(data: Data("\(service)\u{0}\(to)\u{0}\(text)".utf8)).map { String(format: "%02x", $0) }.joined()
    }

    func get(_ service: String, _ to: String, _ text: String) -> String? {
        let k = Self.key(service, to, text)
        return lock.withLock {
            if let hit = memory[k] {
                remember(k, hit)
                return hit
            }
            let file = directory.appending(path: k)
            guard let data = try? Data(contentsOf: file) else { return nil }
            let value = String(decoding: data, as: UTF8.self)
            // The modification date is the last use: what the size cap evicts by.
            try? FileManager.default.setAttributes([.modificationDate: Date()], ofItemAtPath: file.path)
            remember(k, value)
            return value
        }
    }

    func put(_ service: String, _ to: String, _ text: String, _ translation: String) {
        let k = Self.key(service, to, text)
        lock.withLock {
            remember(k, translation)
            try? FileManager.default.createDirectory(at: directory, withIntermediateDirectories: true)
            let file = directory.appending(path: k)
            let current = unlockedBytes() // counted before this write, so it isn't counted twice
            let before = Int64((try? file.resourceValues(forKeys: [.fileSizeKey]))?.fileSize ?? 0)
            let data = Data(translation.utf8)
            guard (try? data.write(to: file)) != nil else { return }
            diskBytes = current - before + Int64(data.count)
            if diskBytes > maxBytes { trim() }
        }
    }

    /// The disk cache's size in bytes.
    func bytes() -> Int64 { lock.withLock { unlockedBytes() } }

    func clear() {
        lock.withLock {
            memory = [:]
            order = []
            try? FileManager.default.removeItem(at: directory)
            diskBytes = 0
        }
    }

    // MARK: - Under the lock

    private func remember(_ k: String, _ value: String) {
        memory[k] = value
        order.removeAll { $0 == k }
        order.append(k)
        if order.count > memoryEntries { memory[order.removeFirst()] = nil }
    }

    private func unlockedBytes() -> Int64 {
        if diskBytes < 0 { diskBytes = files().reduce(0) { $0 + $1.size } }
        return diskBytes
    }

    private func files() -> [(url: URL, size: Int64, used: Date)] {
        let keys: [URLResourceKey] = [.fileSizeKey, .contentModificationDateKey]
        let urls = (try? FileManager.default.contentsOfDirectory(at: directory, includingPropertiesForKeys: keys)) ?? []
        return urls.compactMap { url in
            guard let v = try? url.resourceValues(forKeys: Set(keys)) else { return nil }
            return (url, Int64(v.fileSize ?? 0), v.contentModificationDate ?? .distantPast)
        }
    }

    // Down to 80% of the cap, least recently used first, so it isn't redone on every put.
    private func trim() {
        var total = files().reduce(0) { $0 + $1.size }
        for f in files().sorted(by: { $0.used < $1.used }) where total > maxBytes * 8 / 10 {
            try? FileManager.default.removeItem(at: f.url)
            total -= f.size
            let k = f.url.lastPathComponent
            memory[k] = nil
            order.removeAll { $0 == k }
        }
        diskBytes = total
    }
}
