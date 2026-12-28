package com.bennybar.luli_for_reddit.core

import android.content.Context
import android.content.Intent
import android.icu.util.ULocale
import android.view.textclassifier.TextClassificationManager
import android.view.textclassifier.TextLanguage
import android.view.translation.TranslationCapability
import android.view.translation.TranslationContext
import android.view.translation.TranslationManager
import android.view.translation.TranslationRequest
import android.view.translation.TranslationRequestValue
import android.view.translation.TranslationResponse
import android.view.translation.TranslationSpec
import android.view.translation.Translator
import com.bennybar.luli_for_reddit.app
import com.bennybar.luli_for_reddit.core.net.Http
import com.bennybar.luli_for_reddit.core.net.await
import com.bennybar.luli_for_reddit.feature.post.AiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.Locale
import kotlin.coroutines.resume

/**
 * Translation into the phone's language and Settings → Second language.
 * On the phone first, through Android's system translation service
 * (Android 12+; on Pixels it's Android System Intelligence): free, private
 * and offline once a language is downloaded. Languages it can't do (Hebrew,
 * or a phone without the service) go to Settings → Translation service:
 * the OpenAI key summaries use, Azure Translator or DeepL (#184).
 */
object Translate {
    /** A language code as everywhere else (Java still says "iw" for Hebrew, "in" for Indonesian). */
    fun norm(code: String): String = when (code) {
        "iw" -> "he"
        "in" -> "id"
        "ji" -> "yi"
        else -> code
    }

    /** The phone's language: the first thing posts are translated into. */
    val primary: String get() = norm(Locale.getDefault().language)

    /** [code]'s name in the phone's language ("German", "Portuguese (Brazil)"), or the code when unknown. */
    fun languageName(code: String): String = displayName(code, Locale.getDefault())

    /** [code]'s English name, what the AI is told to translate into. */
    fun englishName(code: String): String = displayName(code, Locale.ENGLISH)

    private fun displayName(code: String, inLocale: Locale): String {
        val locale = Locale.forLanguageTag(code)
        // A typed code with a script or region (pt-BR, zh-Hant) keeps it in the name.
        val name = if ('-' in code) locale.getDisplayName(inLocale) else locale.getDisplayLanguage(inLocale)
        return name.takeIf { it.isNotBlank() && !it.equals(code, ignoreCase = true) } ?: code
    }

    /**
     * A language code typed in Settings › Second language ("pt-BR", "yue", "zh_hant"),
     * in its usual form ("pt-BR", "yue", "zh-Hant"): a 2–3 letter language, then an
     * optional 4-letter script and 2-letter or 3-digit region. Null when it isn't one.
     */
    fun normalizeLanguageCode(input: String): String? {
        val parts = input.trim().replace('_', '-').split('-')
        if (parts.isEmpty() || parts.size > 3) return null
        val language = parts[0].takeIf { it.length in 2..3 && it.all { c -> c in 'a'..'z' || c in 'A'..'Z' } }?.lowercase() ?: return null
        var script: String? = null
        var region: String? = null
        for (p in parts.drop(1)) when {
            p.length == 4 && p.all { c -> c in 'a'..'z' || c in 'A'..'Z' } && script == null && region == null ->
                script = p.lowercase().replaceFirstChar { it.uppercase() }
            ((p.length == 2 && p.all { c -> c in 'a'..'z' || c in 'A'..'Z' }) || (p.length == 3 && p.all(Char::isDigit))) && region == null ->
                region = p.uppercase()
            else -> return null
        }
        return listOfNotNull(norm(language), script, region).joinToString("-")
    }

    /**
     * Whether [code] (Settings › Second language) is [language] itself: a regional
     * variant (en-GB, pt-BR) is, a script (zh-Hant) isn't. Detection gives bare
     * languages, and the phone's translator lists them too, so "en-GB" has to count
     * as English for both (r/IlayFR: a second language of en-GB was "one your phone
     * can't translate", and offered for English text).
     */
    fun sameLanguage(code: String, language: String): Boolean =
        code == language || (code.substringBefore('-') == language && code.split('-').getOrNull(1)?.length != 4)

    /** Whether the phone itself can translate into [to] from any language (else the translation service does). */
    suspend fun phoneCanTranslateInto(context: Context, to: String): Boolean = withContext(Dispatchers.IO) {
        val caps = runCatching {
            manager(context)?.getOnDeviceTranslationCapabilities(TranslationSpec.DATA_FORMAT_TEXT, TranslationSpec.DATA_FORMAT_TEXT)
        }.getOrNull() ?: return@withContext false
        caps.any { sameLanguage(to, norm(it.targetSpec.locale.language)) && it.state != TranslationCapability.STATE_NOT_AVAILABLE }
    }

    /** Whether a translation service is set up for what the phone can't translate. */
    suspend fun serviceReady(): Boolean = fallbackReady()

    /**
     * The languages text in [from] can be translated into here: the phone's
     * and the second language, minus [from], each when the phone or the
     * translation service can do it.
     */
    suspend fun targets(context: Context, from: String): List<String> {
        val fallback = fallbackReady()
        return offered(primary, app.settings.value.translateSecondLanguage).filter { !sameLanguage(it, from) }
            .filter { fallback || deviceState(context, from, it) != null }
    }

    /**
     * The phone's language and the [second] one ("" = none), or only the second when it's the
     * phone's own with a region: "Türkçe" and "Türkçe (Türkiye)" were offered as two (r/IlayFR).
     */
    internal fun offered(phone: String, second: String): List<String> = when {
        second.isEmpty() -> listOf(phone)
        sameLanguage(second, phone) -> listOf(second)
        else -> listOf(phone, second)
    }

    /**
     * What Settings › Auto-translate turns text in [from] into: the language chosen there, when
     * it's among [targets]. Null for text you read as it is, in the phone's or the second language.
     */
    fun autoTarget(from: String, targets: List<String>): String? {
        val s = app.settings.value
        return autoTarget(from, targets, primary, s.translateSecondLanguage, s.autoTranslateSecond)
    }

    internal fun autoTarget(from: String, targets: List<String>, phone: String, second: String, toSecond: Boolean): String? {
        if (sameLanguage(phone, from) || (second.isNotEmpty() && sameLanguage(second, from))) return null
        val wanted = if (toSecond && second.isNotEmpty()) second else phone
        return targets.firstOrNull { it == wanted || sameLanguage(it, wanted) }
    }

    private suspend fun fallbackReady(): Boolean = when (app.settings.value.translateService) {
        "azure" -> !app.secureStore.azureTranslatorKey().isNullOrEmpty()
        "deepl" -> !app.secureStore.deeplKey().isNullOrEmpty()
        else -> !app.secureStore.openaiKey().isNullOrEmpty()
    }

    private fun manager(context: Context) = context.getSystemService(TranslationManager::class.java)

    /** The phone's own translator's state for [from] → [to], or null when it can't. */
    private suspend fun deviceState(context: Context, from: String, to: String): Int? = withContext(Dispatchers.IO) {
        val caps = runCatching {
            manager(context)?.getOnDeviceTranslationCapabilities(TranslationSpec.DATA_FORMAT_TEXT, TranslationSpec.DATA_FORMAT_TEXT)
        }.getOrNull() ?: return@withContext null
        caps.firstOrNull {
            norm(it.sourceSpec.locale.language) == from && sameLanguage(to, norm(it.targetSpec.locale.language)) &&
                it.state != TranslationCapability.STATE_NOT_AVAILABLE
        }?.state
    }

    /** Whether the phone could translate [from] → [to] once the language is downloaded (its Live Translate settings). */
    suspend fun needsDownload(context: Context, from: String, to: String): Boolean =
        deviceState(context, from, to).let { it != null && it != TranslationCapability.STATE_ON_DEVICE }

    /**
     * Where the phone downloads translation languages: Pixels' Live Translate
     * settings (Android has no API for an app to download one). Null elsewhere.
     */
    fun downloadSettings(context: Context): Intent? =
        Intent("com.android.settings.action.live_translate").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .takeIf { it.resolveActivity(context.packageManager) != null }

    /**
     * Why there's nothing to translate [from] into: it's already in the phone's (and the
     * second) language, or the phone can't translate it and no service is set up.
     */
    fun noTargets(from: String): String {
        val second = app.settings.value.translateSecondLanguage
        return if (sameLanguage(primary, from) && (second.isEmpty() || sameLanguage(second, from))) {
            "Nothing to translate it into: it's in your phone's language. Add a second language in Settings → Translation."
        } else {
            "Your phone can't translate ${languageName(from)}. Set up a translation service in Settings → Translation."
        }
    }

    /** A post neither the phone nor a service translated: a language to download, or it just failed. */
    suspend fun explainFailure(context: Context, from: String, to: String) {
        if (!needsDownload(context, from, to)) {
            app.navigatorOrNull?.showSnackbar("Couldn't translate this post")
            return
        }
        val settings = downloadSettings(context)
        app.navigatorOrNull?.showSnackbar(
            "Download ${languageName(from)} in your phone's Live Translate settings to translate it",
            actionLabel = if (settings != null) "Open" else null,
            onAction = { settings?.let(context::startActivity) },
        )
    }

    /** The language [text] is in (a code like "de"), when the phone is fairly sure. */
    suspend fun detect(context: Context, text: String): String? = withContext(Dispatchers.Default) {
        if (text.isBlank()) return@withContext null
        val classifier = context.getSystemService(TextClassificationManager::class.java)?.textClassifier ?: return@withContext null
        val result = runCatching { classifier.detectLanguage(TextLanguage.Request.Builder(text.take(2000)).build()) }.getOrNull()
        if (result == null || result.localeHypothesisCount == 0) return@withContext null
        // Scores run low on short text ("de" 0.33 vs "en" 0.24 on a title):
        // take the best guess when it clearly leads.
        val best = result.getLocale(0)
        val next = if (result.localeHypothesisCount > 1) result.getConfidenceScore(result.getLocale(1)) else 0f
        norm(best.language).takeIf { result.getConfidenceScore(best) >= 0.25f && result.getConfidenceScore(best) > next + 0.05f }
    }

    /**
     * [texts] from [from] into [to], in order: on the phone when it can, else
     * (or when that fails) through the translation service. Null when
     * neither could; the service's error is thrown.
     */
    suspend fun translate(context: Context, texts: List<String>, from: String, to: String): List<String>? {
        if (texts.isEmpty()) return emptyList()
        // Already translated (Settings › Translation › translation cache): shown at once, and
        // the service isn't asked (or paid) again. Kept per service: each translates its own way.
        val onDevice = deviceState(context, from, to) != null
        val configured = app.settings.value.translateService
        val cached = withContext(Dispatchers.IO) {
            texts.map {
                // What the phone failed at went to the service, and is kept under its name.
                if (onDevice) cache.get(DEVICE, to, it) ?: cache.get(configured, to, it) else cache.get(configured, to, it)
            }
        }
        val missing = texts.indices.filter { cached[it] == null }
        if (missing.isEmpty()) return cached.map { it!! }
        val fresh = translateNow(context, missing.map { texts[it] }, from, to, onDevice) ?: return null
        val out = cached.toMutableList()
        missing.forEachIndexed { j, i -> out[i] = fresh[j] }
        return out.map { it!! }
    }

    /** [texts] translated by the phone, else the translation service; kept in the cache under who did it. */
    private suspend fun translateNow(context: Context, texts: List<String>, from: String, to: String, onDevice: Boolean): List<String>? {
        if (onDevice) {
            // Gives up after a minute: a service that can't run its model (the emulator's) never answers.
            withTimeoutOrNull(60_000) { onPhone(context, texts, from, to) }?.let {
                keep(DEVICE, to, texts, it)
                return it
            }
        }
        if (!fallbackReady()) return null
        val s = app.settings.value
        return when (s.translateService) {
            "azure" -> azure(texts, from, to, app.secureStore.azureTranslatorKey()!!, s.azureRegion)
            "deepl" -> deepl(texts, to, app.secureStore.deeplKey()!!)
            else -> {
                val base = if (s.aiUseCustomUrl) s.aiBaseUrl else "https://api.openai.com"
                AiService.translate(base, app.secureStore.openaiKey()!!, s.aiModel, texts, englishName(to)) { batch, done ->
                    keep(s.translateService, to, batch, done)
                }
            }
        }
    }

    /**
     * Keeps [translated] (of [texts], made by [service]) in the cache. Each batch as it
     * comes, so a later one failing loses nothing: trying again sends only what's missing.
     */
    private suspend fun keep(service: String, to: String, texts: List<String>, translated: List<String>) = withContext(Dispatchers.IO) {
        texts.forEachIndexed { i, text ->
            // Text left as it was may be a failure (the phone keeps what it couldn't do): not kept.
            if (translated[i] != text) cache.put(service, to, text, translated[i])
        }
    }

    private const val DEVICE = "device"

    /** Translations already made (see [translate]). */
    val cache by lazy { TranslationCache(java.io.File(app.context.cacheDir, "translations")) }

    private suspend fun onPhone(context: Context, texts: List<String>, from: String, to: String): List<String>? {
        val tm = manager(context) ?: return null
        val spec = TranslationContext.Builder(
            TranslationSpec(ULocale.forLanguageTag(from), TranslationSpec.DATA_FORMAT_TEXT),
            TranslationSpec(ULocale.forLanguageTag(to), TranslationSpec.DATA_FORMAT_TEXT),
        ).build()
        val translator = suspendCancellableCoroutine<Translator?> { cont ->
            runCatching { tm.createOnDeviceTranslator(spec, Runnable::run) { cont.resume(it) } }
                .onFailure { cont.resume(null) }
        } ?: return null
        try {
            // One request for a whole thread's comments.
            val request = TranslationRequest.Builder()
                .setTranslationRequestValues(texts.map { TranslationRequestValue.forText(it) })
                .build()
            val response = suspendCancellableCoroutine<TranslationResponse?> { cont ->
                runCatching { translator.translate(request, null, Runnable::run) { cont.resume(it) } }
                    .onFailure { cont.resume(null) }
            } ?: return null
            if (response.translationStatus != TranslationResponse.TRANSLATION_STATUS_SUCCESS) return null
            val values = response.translationResponseValues
            return texts.indices.map { i -> values.get(i)?.text?.toString() ?: texts[i] }
        } finally {
            translator.destroy()
        }
    }

    private const val AZURE_URL = "https://api.cognitive.microsofttranslator.com/translate"

    /**
     * Azure Translator (Settings → Translation service): [key] and the
     * resource's [region] (empty for a global resource). Up to 1000 texts
     * and 50k characters a request, so a big thread goes in batches.
     */
    private suspend fun azure(texts: List<String>, from: String, to: String, key: String, region: String): List<String> {
        val out = ArrayList<String>(texts.size)
        for (batch in batches(texts, 40_000, 900)) {
            val url = AZURE_URL.toHttpUrl().newBuilder()
                .addQueryParameter("api-version", "3.0")
                .addQueryParameter("from", from)
                .addQueryParameter("to", to)
                .build()
            val body = JsonArray(batch.map { buildJsonObject { put("Text", it) } }).toString()
            val req = Request.Builder().url(url)
                .header("Ocp-Apim-Subscription-Key", key)
                .apply { if (region.isNotEmpty()) header("Ocp-Apim-Subscription-Region", region) }
                .post(body.toRequestBody("application/json".toMediaType()))
                .build()
            val (code, text) = try {
                Http.client.await(req).use { r -> r.code to withContext(Dispatchers.IO) { r.body.string() } }
            } catch (e: IOException) {
                Analytics.aiError(AZURE_URL, 0, "translate")
                throw Exception("Couldn't reach Azure Translator: ${e.message}")
            }
            val json = runCatching { AppJson.parseToJsonElement(text) }.getOrNull()
            if (code != 200) {
                Analytics.aiError(AZURE_URL, code, "translate")
                throw Exception("Azure Translator refused it ($code): ${json["error"]["message"].str() ?: text}")
            }
            val done = batch.indices.map { i -> json[i]["translations"][0]["text"].str() ?: batch[i] }
            keep("azure", to, batch, done)
            out += done
        }
        return out
    }

    /**
     * DeepL (Settings → Translation service, #184): [key], a Free one (ending ":fx") on
     * DeepL's free host. Up to 50 texts a request. DeepL detects the source language
     * itself, so it never refuses text the phone mislabeled.
     */
    private suspend fun deepl(texts: List<String>, to: String, key: String): List<String> {
        val host = if (key.endsWith(":fx")) "https://api-free.deepl.com" else "https://api.deepl.com"
        // Its codes, with the variants it wants for English, Portuguese and Chinese.
        val target = when (to) {
            "en" -> "EN-US"
            "pt" -> "PT-BR"
            "zh" -> "ZH-HANS"
            else -> to.uppercase()
        }
        val out = ArrayList<String>(texts.size)
        for (batch in batches(texts, 100_000, 50)) {
            val body = buildJsonObject {
                put("text", JsonArray(batch.map { JsonPrimitive(it) }))
                put("target_lang", target)
            }.toString()
            val req = Request.Builder().url("$host/v2/translate")
                .header("Authorization", "DeepL-Auth-Key $key")
                .post(body.toRequestBody("application/json".toMediaType()))
                .build()
            val (code, text) = try {
                Http.client.await(req).use { r -> r.code to withContext(Dispatchers.IO) { r.body.string() } }
            } catch (e: IOException) {
                Analytics.aiError(host, 0, "translate")
                throw Exception("Couldn't reach DeepL: ${e.message}")
            }
            val json = runCatching { AppJson.parseToJsonElement(text) }.getOrNull()
            if (code != 200) {
                Analytics.aiError(host, code, "translate")
                throw Exception(
                    when (code) {
                        403 -> "DeepL refused the key: check it in Settings › Translation service"
                        456 -> "Your DeepL characters are used up"
                        else -> "DeepL refused it ($code): ${json["message"].str() ?: text}"
                    },
                )
            }
            val done = batch.indices.map { i -> json["translations"][i]["text"].str() ?: batch[i] }
            keep("deepl", to, batch, done)
            out += done
        }
        return out
    }

    /** [texts] in order, in groups of at most [maxChars] characters and [maxCount] texts. */
    fun batches(texts: List<String>, maxChars: Int, maxCount: Int): List<List<String>> {
        val out = mutableListOf<MutableList<String>>()
        var chars = 0
        for (t in texts) {
            val last = out.lastOrNull()
            if (last == null || last.size >= maxCount || chars + t.length > maxChars) {
                out += mutableListOf(t)
                chars = t.length
            } else {
                last += t
                chars += t.length
            }
        }
        return out
    }
}
