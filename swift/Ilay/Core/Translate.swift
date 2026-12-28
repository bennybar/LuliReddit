import Foundation
import NaturalLanguage
import SwiftUI
import Translation

/// Translation into the phone's language and Settings → Second language.
/// On the phone first, through Apple's Translation framework: free, private and
/// offline once a language is downloaded, which iOS asks for the first time.
/// Languages it can't do (Hebrew) go to Settings → Translation service: the
/// OpenAI key summaries use, Azure Translator or DeepL (#184).
enum Translate {
    /// A language code as everywhere else (Java still says "iw" for Hebrew, "in" for Indonesian).
    static func norm(_ code: String) -> String {
        switch code {
        case "iw": return "he"
        case "in": return "id"
        case "ji": return "yi"
        default: return code
        }
    }

    /// The phone's language: the first thing posts are translated into.
    /// From the preferred list: Locale.current follows the app's own localizations.
    static var primary: String {
        let first = Locale.preferredLanguages.first ?? "en"
        return norm(Locale(identifier: first).language.languageCode?.identifier ?? "en")
    }

    /// [code]'s name in the phone's language ("German", "Portuguese (Brazil)"), or the code when unknown.
    static func languageName(_ code: String) -> String {
        displayName(code, in: Locale(identifier: Locale.preferredLanguages.first ?? "en"))
    }

    /// [code]'s English name, what the AI is told to translate into.
    static func englishName(_ code: String) -> String { displayName(code, in: Locale(identifier: "en")) }

    private static func displayName(_ code: String, in locale: Locale) -> String {
        // A typed code with a script or region (pt-BR, zh-Hant) keeps it in the name.
        let name = code.contains("-") ? locale.localizedString(forIdentifier: code) : locale.localizedString(forLanguageCode: code)
        guard let name, !name.isBlank, name.lowercased() != code.lowercased() else { return code }
        return name
    }

    /// A language code typed in Settings › Second language ("pt-BR", "yue", "zh_hant"), in
    /// its usual form ("pt-BR", "yue", "zh-Hant"): a 2–3 letter language, then an optional
    /// 4-letter script and 2-letter or 3-digit region. Nil when it isn't one.
    static func normalizeLanguageCode(_ input: String) -> String? {
        let parts = input.trimmed.replacingOccurrences(of: "_", with: "-").components(separatedBy: "-")
        func letters(_ p: String) -> Bool { p.unicodeScalars.allSatisfy { ("a"..."z").contains($0) || ("A"..."Z").contains($0) } }
        guard parts.count <= 3, let first = parts.first, (2...3).contains(first.count), letters(first) else { return nil }
        var script: String?
        var region: String?
        for p in parts.dropFirst() {
            if p.count == 4, letters(p), script == nil, region == nil {
                script = p.prefix(1).uppercased() + p.dropFirst().lowercased()
            } else if region == nil, (p.count == 2 && letters(p)) || (p.count == 3 && p.allSatisfy(\.isASCII) && p.allSatisfy(\.isNumber)) {
                region = p.uppercased()
            } else {
                return nil
            }
        }
        return ([norm(first.lowercased())] + [script, region].compactMap { $0 }).joined(separator: "-")
    }

    /// Whether [code] (Settings › Second language) is [language] itself: a regional
    /// variant (en-GB, pt-BR) is, a script (zh-Hant) isn't. Detection gives bare
    /// languages, so "en-GB" counts as English (r/IlayFR: it was offered for English text).
    static func sameLanguage(_ code: String, _ language: String) -> Bool {
        if code == language { return true }
        let parts = code.components(separatedBy: "-")
        return parts[0] == language && (parts.count < 2 || parts[1].count != 4)
    }

    /// Whether the phone itself can translate into [to] (else the translation service does).
    static func phoneCanTranslateInto(_ to: String) async -> Bool {
        let target = Locale.Language(identifier: to)
        return await LanguageAvailability().supportedLanguages.contains { $0.minimalIdentifier == target.minimalIdentifier }
    }

    /// Whether a translation service is set up for what the phone can't translate.
    @MainActor static func serviceReady() async -> Bool { await fallbackReady() }

    /// The languages text in [from] can be translated into here: the phone's
    /// and the second language, minus [from], each when the phone or the
    /// translation service can do it.
    @MainActor
    static func targets(from: String) async -> [String] {
        let fallback = await fallbackReady()
        var out: [String] = []
        for to in offered(primary, app.settings.value.translateSecondLanguage) where !sameLanguage(to, from) {
            if fallback { out.append(to) } else if await canTranslateOnPhone(from: from, to: to) { out.append(to) }
        }
        return out
    }

    /// The phone's language and the `second` one ("" = none), or only the second when it's the
    /// phone's own with a region: "Türkçe" and "Türkçe (Türkiye)" were offered as two (r/IlayFR).
    static func offered(_ phone: String, _ second: String) -> [String] {
        if second.isEmpty { return [phone] }
        return sameLanguage(second, phone) ? [second] : [phone, second]
    }

    /// What Settings › Auto-translate turns text in `from` into: the language chosen there, when
    /// it's among `targets`. Nil for text you read as it is, in the phone's or the second language.
    @MainActor static func autoTarget(from: String, targets: [String]) -> String? {
        let s = app.settings.value
        return autoTarget(from: from, targets: targets, phone: primary, second: s.translateSecondLanguage, toSecond: s.autoTranslateSecond)
    }

    static func autoTarget(from: String, targets: [String], phone: String, second: String, toSecond: Bool) -> String? {
        if sameLanguage(phone, from) || (!second.isEmpty && sameLanguage(second, from)) { return nil }
        let wanted = toSecond && !second.isEmpty ? second : phone
        return targets.first { $0 == wanted || sameLanguage($0, wanted) }
    }

    /// Why there's nothing to translate `from` into: it's already in the phone's (and the
    /// second) language, or the phone can't translate it and no service is set up.
    @MainActor static func noTargets(from: String) -> String {
        let second = app.settings.value.translateSecondLanguage
        return sameLanguage(primary, from) && (second.isEmpty || sameLanguage(second, from))
            ? "Nothing to translate it into: it's in your phone's language. Add a second language in Settings → Translation."
            : "Your phone can't translate \(languageName(from)). Set up a translation service in Settings → Translation."
    }

    /// Which of two languages to translate into; nil when cancelled.
    @MainActor static func pick(_ targets: [String]) async -> String? {
        await Overlays.alert("Translate", buttons: targets.map { (title: "Translate to \(languageName($0))", role: ButtonRole?.none, value: $0) }
            + [(title: "Cancel", role: ButtonRole?.some(.cancel), value: "")]).flatMap(\.nilIfEmpty)
    }

    @MainActor
    private static func fallbackReady() async -> Bool {
        switch app.settings.value.translateService {
        case "azure": return await app.secureStore.azureTranslatorKey()?.isEmpty == false
        case "deepl": return await app.secureStore.deeplKey()?.isEmpty == false
        default: return await app.secureStore.openaiKey()?.isEmpty == false
        }
    }

    /// Whether the phone can translate [from] into [to] (now, or after a download).
    private static func canTranslateOnPhone(from: String, to: String) async -> Bool {
        let status = await LanguageAvailability().status(from: Locale.Language(identifier: from), to: Locale.Language(identifier: to))
        return status != .unsupported
    }

    /// The language [text] is in (a code like "de"), when the phone is fairly sure.
    static func detect(_ text: String) -> String? {
        if text.isBlank { return nil }
        let recognizer = NLLanguageRecognizer()
        recognizer.processString(String(text.prefix(2000)))
        // Scores run low on short text ("de" 0.33 vs "en" 0.24 on a title):
        // take the best guess when it clearly leads.
        let guesses = recognizer.languageHypotheses(withMaximum: 2).sorted { $0.value > $1.value }
        guard let best = guesses.first, best.value >= 0.25,
              best.value > (guesses.dropFirst().first?.value ?? 0) + 0.05 else { return nil }
        return norm(best.key.rawValue)
    }

    /// [texts] from [from] into [to], in order: on the phone when it can, else
    /// (or when that fails, or the download was declined) through the
    /// translation service. Nil when neither could; the service's error is thrown.
    @MainActor
    static func translate(_ texts: [String], from: String, to: String) async throws -> [String]? {
        if texts.isEmpty { return [] }
        // Already translated (Settings › Translation › translation cache): shown at once, and
        // the service isn't asked (or paid) again. Kept per service: each translates its own way.
        let cache = TranslationCache.shared
        let phone = await canTranslateOnPhone(from: from, to: to)
        let configured = app.settings.value.translateService
        // What the phone failed at went to the service, and is kept under its name.
        let cached = texts.map { phone ? cache.get(device, to, $0) ?? cache.get(configured, to, $0) : cache.get(configured, to, $0) }
        let missing = texts.indices.filter { cached[$0] == nil }
        if missing.isEmpty { return cached.map { $0! } }
        guard let fresh = try await translateNow(missing.map { texts[$0] }, from: from, to: to, phone: phone) else { return nil }
        var out = cached
        for (j, i) in missing.enumerated() { out[i] = fresh[j] }
        return out.map { $0! }
    }

    private static let device = "device"

    /// [texts] translated by the phone, else the translation service; kept in the cache under who did it.
    @MainActor
    private static func translateNow(_ texts: [String], from: String, to: String, phone: Bool) async throws -> [String]? {
        if phone, let out = await onPhone(texts, from: from, to: to) {
            keep(device, to, texts, out)
            return out
        }
        if await !fallbackReady() { return nil }
        let s = app.settings.value
        if s.translateService == "azure" {
            return try await azure(texts, from: from, to: to, key: await app.secureStore.azureTranslatorKey()!, region: s.azureRegion)
        }
        if s.translateService == "deepl" {
            return try await deepl(texts, to: to, key: await app.secureStore.deeplKey()!)
        }
        let base = s.aiUseCustomUrl ? s.aiBaseUrl : "https://api.openai.com"
        let service = s.translateService
        return try await AiService.translate(baseUrl: base, apiKey: await app.secureStore.openaiKey()!, model: s.aiModel, texts: texts, language: englishName(to)) { batch, done in
            keep(service, to, batch, done)
        }
    }

    /// Keeps [translated] (of [texts], made by [service]) in the cache. Each batch as it
    /// comes, so a later one failing loses nothing: trying again sends only what's missing.
    private static func keep(_ service: String, _ to: String, _ texts: [String], _ translated: [String]) {
        for (text, done) in zip(texts, translated) where done != text {
            // Text left as it was may be a failure: not kept.
            TranslationCache.shared.put(service, to, text, done)
        }
    }

    /// [texts] translated in order, or nil. A language not downloaded yet goes
    /// through the system's download prompt, which needs a view: a clear one
    /// shown over Ilay while it works.
    @MainActor
    private static func onPhone(_ texts: [String], from: String, to: String) async -> [String]? {
        let source = Locale.Language(identifier: from)
        let target = Locale.Language(identifier: to)
        func run(_ session: TranslationSession) async -> [String]? {
            // One request for a whole thread's comments.
            let requests = texts.enumerated().map { TranslationSession.Request(sourceText: $1, clientIdentifier: "\($0)") }
            guard let responses = try? await session.translations(from: requests) else { return nil }
            var out = texts
            for r in responses {
                if let i = Int(r.clientIdentifier ?? "") { out[i] = r.targetText }
            }
            return out
        }
        if await LanguageAvailability().status(from: source, to: target) == .installed {
            return await run(TranslationSession(installedSource: source, target: target))
        }
        guard let top = UIApplication.shared.connectedScenes.compactMap({ ($0 as? UIWindowScene)?.keyWindow?.rootViewController }).first
        else { return nil }
        var presenter = top
        while let next = presenter.presentedViewController { presenter = next }
        return await withCheckedContinuation { cont in
            let host = UIHostingController(rootView: TranslateHost(
                config: .init(source: source, target: target),
                work: { session in
                    let out = await run(session)
                    presenter.dismiss(animated: false)
                    cont.resume(returning: out)
                }
            ))
            host.view.backgroundColor = .clear
            host.modalPresentationStyle = .overFullScreen
            presenter.present(host, animated: false)
        }
    }

    /// Azure Translator (Settings → Translation service): [key] and the
    /// resource's [region] (empty for a global resource). Up to 1000 texts
    /// and 50k characters a request, so a big thread goes in batches.
    private static func azure(_ texts: [String], from: String, to: String, key: String, region: String) async throws -> [String] {
        var out: [String] = []
        for batch in batches(texts, maxChars: 40_000, maxCount: 900) {
            var c = URLComponents(string: "https://api.cognitive.microsofttranslator.com/translate")!
            c.queryItems = [
                URLQueryItem(name: "api-version", value: "3.0"),
                URLQueryItem(name: "from", value: from),
                URLQueryItem(name: "to", value: to),
            ]
            var req = URLRequest(url: c.url!)
            req.httpMethod = "POST"
            req.setValue(key, forHTTPHeaderField: "Ocp-Apim-Subscription-Key")
            if !region.isEmpty { req.setValue(region, forHTTPHeaderField: "Ocp-Apim-Subscription-Region") }
            req.setValue("application/json", forHTTPHeaderField: "Content-Type")
            req.httpBody = Data(JsonElement.array(batch.map { ["Text": .string($0)] }).encoded().utf8)
            let res: (status: Int, body: Data, response: HTTPURLResponse)
            do {
                res = try await Http.session.send(req)
            } catch let e as URLError {
                Analytics.aiError(baseUrl: c.url!.absoluteString, status: 0, feature: "translate")
                throw AppException("Couldn't reach Azure Translator: \(e.localizedDescription)")
            }
            let json = try? AppJson.parse(res.body)
            if res.status != 200 {
                Analytics.aiError(baseUrl: c.url!.absoluteString, status: res.status, feature: "translate")
                let text = String(decoding: res.body, as: UTF8.self)
                throw AppException("Azure Translator refused it (\(res.status)): \(json["error"]["message"].str() ?? text)")
            }
            let done = batch.enumerated().map { i, t in json[i]["translations"][0]["text"].str() ?? t }
            keep("azure", to, batch, done)
            out += done
        }
        return out
    }

    /// DeepL (Settings → Translation service, #184): [key], a Free one (ending ":fx") on
    /// DeepL's free host. Up to 50 texts a request. DeepL detects the source language
    /// itself, so it never refuses text the phone mislabeled.
    private static func deepl(_ texts: [String], to: String, key: String) async throws -> [String] {
        let host = key.hasSuffix(":fx") ? "https://api-free.deepl.com" : "https://api.deepl.com"
        // Its codes, with the variants it wants for English, Portuguese and Chinese.
        let target = ["en": "EN-US", "pt": "PT-BR", "zh": "ZH-HANS"][to] ?? to.uppercased()
        var out: [String] = []
        for batch in batches(texts, maxChars: 100_000, maxCount: 50) {
            var req = URLRequest(url: URL(string: "\(host)/v2/translate")!)
            req.httpMethod = "POST"
            req.setValue("DeepL-Auth-Key \(key)", forHTTPHeaderField: "Authorization")
            req.setValue("application/json", forHTTPHeaderField: "Content-Type")
            var body = JsonObject()
            body["text"] = .array(batch.map { .string($0) })
            body["target_lang"] = .string(target)
            req.httpBody = Data(body.encoded().utf8)
            let res: (status: Int, body: Data, response: HTTPURLResponse)
            do {
                res = try await Http.session.send(req)
            } catch let e as URLError {
                Analytics.aiError(baseUrl: host, status: 0, feature: "translate")
                throw AppException("Couldn't reach DeepL: \(e.localizedDescription)")
            }
            let json = try? AppJson.parse(res.body)
            if res.status != 200 { Analytics.aiError(baseUrl: host, status: res.status, feature: "translate") }
            switch res.status {
            case 200: break
            case 403: throw AppException("DeepL refused the key: check it in Settings › Translation service")
            case 456: throw AppException("Your DeepL characters are used up")
            default: throw AppException("DeepL refused it (\(res.status)): \(json["message"].str() ?? String(decoding: res.body, as: UTF8.self))")
            }
            let done = batch.enumerated().map { i, t in json["translations"][i]["text"].str() ?? t }
            keep("deepl", to, batch, done)
            out += done
        }
        return out
    }

    /// [texts] in order, in groups of at most [maxChars] characters and [maxCount] texts.
    static func batches(_ texts: [String], maxChars: Int, maxCount: Int) -> [[String]] {
        var out: [[String]] = []
        var chars = 0
        for t in texts {
            if let last = out.last, last.count < maxCount, chars + t.length <= maxChars {
                out[out.count - 1].append(t)
                chars += t.length
            } else {
                out.append([t])
                chars = t.length
            }
        }
        return out
    }
}

/// Runs [work] with a translation session from SwiftUI's translationTask,
/// which asks to download the language first when it isn't on the phone.
private struct TranslateHost: View {
    let config: TranslationSession.Configuration
    let work: (TranslationSession) async -> Void

    var body: some View {
        Color.clear.translationTask(config) { session in await work(session) }
    }
}
