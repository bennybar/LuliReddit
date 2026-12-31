package com.bennybar.luli_for_reddit.core

import kotlinx.coroutines.withContext
import android.content.Context
import android.net.ConnectivityManager
import android.os.Build
import android.os.Process
import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ProcessLifecycleOwner
import com.bennybar.luli_for_reddit.BuildConfig
import com.bennybar.luli_for_reddit.app
import com.bennybar.luli_for_reddit.auth.SessionState
import com.bennybar.luli_for_reddit.core.net.Http
import com.bennybar.luli_for_reddit.core.net.await
import com.bennybar.luli_for_reddit.feature.media.openPlayers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger

/**
 * Anonymous usage stats and crash reports, sent to our own Countly server
 * (countly.ibarak.org) with plain HTTP — no SDK, no ad ids, no account.
 * Off with Settings → About → Send anonymous usage stats: then nothing is
 * sent and anything waiting is dropped.
 *
 * What's sent: sessions; the screen names used (never which post, community
 * or person); a few events (counts in coarse buckets); errors as kinds and
 * address templates ("/r/{sub}/hot"); load times; crashes with their stack
 * traces, links and names masked. The country is the phone's region only:
 * the server isn't given the IP to place it. One user property: login_method
 * (website, api or logged_out), never the username or any account id.
 */
object Analytics {
    private const val FLUSH_EVERY_MS = 60_000L
    private const val BATCH = 50

    // One thread for all state below; sending suspends, it doesn't block it.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))
    private lateinit var context: Context
    private lateinit var queue: RequestQueue
    private lateinit var crashFile: File
    private lateinit var deviceId: String
    private lateinit var metrics: Map<String, String>
    private var country: String? = null

    private val events = ArrayList<JsonObject>()
    private var sessionMark = 0L // elapsedRealtime of the last session report; 0: no session
    private var ticker: Job? = null
    private var flushing = false
    private val errors = Throttle(perKey = 3, total = 30)
    private val nonFatals = Throttle(perKey = 1, total = 5)

    // (Off until the app is set up, e.g. in unit tests.)
    private val on: Boolean get() = runCatching { app.settings.value.analytics && ::queue.isInitialized }.getOrDefault(false)

    fun init(context: Context) {
        this.context = context.applicationContext
        queue = RequestQueue(File(context.filesDir, "countly_queue.jsonl"), cap = 300)
        crashFile = File(context.filesDir, "countly_crash.json")
        // A random id for this install, not tied to the Reddit account (and not in backups).
        val prefs = context.getSharedPreferences("ilay_analytics", Context.MODE_PRIVATE)
        deviceId = prefs.getString("device_id", null) ?: ((if (BuildConfig.DEBUG) "test-" else "") + UUID.randomUUID()).also {
            prefs.edit().putString("device_id", it).apply()
        }
        val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
        country = locale.country.ifEmpty { null }
        val dm = context.resources.displayMetrics
        metrics = mapOf(
            "_os" to "Android",
            "_os_version" to Build.VERSION.RELEASE,
            "_device" to Build.MODEL,
            "_resolution" to "${dm.widthPixels}x${dm.heightPixels}",
            "_locale" to locale.toString(),
            "_app_version" to BuildConfig.VERSION_NAME,
        )

        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, e ->
            // Written now, sent on the next launch: the process is about to end.
            runCatching { if (on) crashFile.writeText(crashReport(e, nonFatal = false).toString()) }
            previous?.uncaughtException(thread, e)
        }
        // A session is while any screen of Ilay is shown (not the background inbox check).
        ProcessLifecycleOwner.get().lifecycle.addObserver(
            LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START -> scope.launch { onForeground() }
                    Lifecycle.Event.ON_STOP -> {
                        app.history.flush() // read marks waiting to be saved (#516)
                        scope.launch { onBackground() }
                    }
                    else -> {}
                }
            },
        )
        // Turned off: drop everything waiting, crash reports included.
        app.scope.launch {
            app.settings.state.map { it.analytics }.distinctUntilChanged().collect { enabled ->
                if (!enabled) scope.launch {
                    events.clear()
                    queue.clear()
                    crashFile.delete()
                }
            }
        }
        // The login_method user property again when the account changes (sign in,
        // sign out, switch); the first state is skipped: app_started sends that one.
        app.scope.launch {
            app.session.state.filter { it !is SessionState.Loading }
                .map { (it as? SessionState.LoggedIn)?.session?.identity }
                .distinctUntilChanged().drop(1)
                .collect { setLoginMethod(loginMethod()) }
        }
    }

    private fun base(nowMs: Long = System.currentTimeMillis()) =
        Countly.base(deviceId, country, "ilay-android", BuildConfig.VERSION_NAME, nowMs)

    private fun onForeground() {
        if (!on) return
        // Last run's crash first, so it's in this session's batch.
        if (crashFile.exists()) {
            runCatching { AppJson.parseToJsonElement(crashFile.readText()) as JsonObject }.getOrNull()?.let {
                queue.add(Countly.request(Countly.crash(base(crashFile.lastModified()), it)))
            }
            crashFile.delete()
        }
        queue.add(Countly.request(Countly.beginSession(base(), metrics)))
        sessionMark = SystemClock.elapsedRealtime()
        errors.reset()
        nonFatals.reset()
        firstView = true
        switchView()
        ticker?.cancel()
        ticker = scope.launch {
            while (isActive) {
                flush()
                delay(FLUSH_EVERY_MS)
                if (sessionMark != 0L && on) {
                    val now = SystemClock.elapsedRealtime()
                    queue.add(Countly.request(Countly.sessionDuration(base(), ((now - sessionMark) / 1000).toInt())))
                    sessionMark = now
                }
            }
        }
    }

    private fun onBackground() {
        ticker?.cancel()
        ticker = null
        if (!on || sessionMark == 0L) return
        endView()
        queueEvents()
        queue.add(Countly.request(Countly.endSession(base(), ((SystemClock.elapsedRealtime() - sessionMark) / 1000).toInt())))
        sessionMark = 0L
        scope.launch { flush() }
    }

    // The events so far become one request in the queue (on disk).
    private fun queueEvents() {
        if (events.isEmpty()) return
        queue.add(Countly.request(Countly.events(base(), events.toList())))
        events.clear()
    }

    /** Sends what's queued, in batches; whatever fails waits for the next try. */
    private suspend fun flush() {
        if (!on || flushing) return
        queueEvents()
        val online = context.getSystemService(ConnectivityManager::class.java)?.activeNetwork != null
        if (!online) return
        flushing = true
        try {
            while (true) {
                val batch = queue.peek(BATCH)
                if (batch.isEmpty()) break
                val code = runCatching {
                    withContext(Dispatchers.IO) { Http.client.await(
                        Request.Builder().url("${Countly.SERVER}/i/bulk")
                            .post(Countly.bulkBody(batch).toRequestBody("application/x-www-form-urlencoded".toMediaType()))
                            .build(),
                    ).use { it.code } }
                }.getOrDefault(-1)
                if (BuildConfig.DEBUG) Log.d("Countly", "bulk of ${batch.size}: HTTP $code")
                if (code != 200) break
                queue.drop(batch.size)
            }
        } finally {
            flushing = false
        }
    }

    // ------------------------------------------------------------------ events

    /** Records an anonymous event. */
    fun track(event: String, props: Map<String, Any?> = emptyMap()) {
        val now = System.currentTimeMillis()
        scope.launch {
            if (!on) return@launch
            events += Countly.event(event, props, now)
            if (events.size >= 20) queueEvents()
        }
    }

    /** How this install is signed in: website, api, or logged_out (browsing without an account too). */
    suspend fun loginMethod(): String {
        val username = app.secureStore.username()
        return when {
            username.isNullOrEmpty() -> "logged_out"
            app.secureStore.authMode() == "web" -> "website"
            else -> "api"
        }
    }

    /**
     * [method] as the install's login_method user property: Countly's Users
     * view then counts installs per sign-in method, where app_started counts starts.
     */
    fun setLoginMethod(method: String) {
        val now = System.currentTimeMillis()
        scope.launch {
            if (!on) return@launch
            queue.add(Countly.request(Countly.userDetails(base(now), mapOf("login_method" to method))))
        }
    }

    // ------------------------------------------------------------------ errors

    /** A Reddit request failed: its address as a template, the HTTP status (0: no connection). */
    fun apiError(url: String, status: Int) {
        val endpoint = Countly.endpointTemplate(url)
        val kind = when (status) {
            0 -> "network"
            429 -> "rate_limit"
            else -> "http"
        }
        if (errors.allow("api|$endpoint|$status")) track("api_error", mapOf("endpoint" to endpoint, "status" to status, "kind" to kind))
    }

    /** An image or video didn't load: only which kind of host it was on. */
    fun mediaError(host: String?, type: String) {
        val kind = Countly.mediaHostKind(host)
        if (errors.allow("media|$kind|$type")) track("media_error", mapOf("host" to kind, "type" to type))
    }

    /** An AI or translation service answered with an error ([status] 0: no answer). */
    fun aiError(baseUrl: String, status: Int, feature: String) {
        val provider = Countly.providerHost(baseUrl)
        if (errors.allow("ai|$provider|$status|$feature")) track("ai_error", mapOf("provider" to provider, "status" to status, "feature" to feature))
    }

    /** Something went wrong that shouldn't: sent as a non-fatal crash, once per kind a session. */
    fun nonFatal(e: Throwable) {
        val signature = e.javaClass.name + "@" + e.stackTrace.firstOrNull()
        val now = System.currentTimeMillis()
        scope.launch {
            if (!on || !nonFatals.allow(signature)) return@launch
            queue.add(Countly.request(Countly.crash(base(now), crashReport(e, nonFatal = true))))
        }
    }

    private fun crashReport(e: Throwable, nonFatal: Boolean): JsonObject = buildJsonObject {
        put("_os", "Android")
        put("_os_version", Build.VERSION.RELEASE)
        put("_device", Build.MODEL)
        put("_app_version", BuildConfig.VERSION_NAME)
        put("_app_build", BuildConfig.VERSION_CODE.toString())
        put("_name", Countly.scrub(e.toString()).take(300))
        put("_error", Countly.scrub(e.stackTraceToString()).take(12_000))
        put("_nonfatal", nonFatal)
        put("_run", ((SystemClock.uptimeMillis() - Process.getStartUptimeMillis()) / 1000).toInt())
        put("_background", sessionMark == 0L)
        shownView?.let { put("_view", it) }
        putJsonObject("_custom") {
            put("build", if (BuildConfig.DEBUG) "debug" else "release")
            // What was open when memory ran out: counts and sizes only.
            if (e is OutOfMemoryError) runCatching {
                put("heap_mb", ((Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) shr 20).toString())
                put("players", openPlayers.get().toString())
                val open = Http.open.toMap()
                put("requests", open.keys.groupingBy { Countly.mediaHostKind(it.request().url.host) }.eachCount().entries.joinToString(" ") { "${it.key}:${it.value}" })
                put("oldest_request_s", (open.values.minOrNull()?.let { (System.currentTimeMillis() - it) / 1000 } ?: 0).toString())
            }
        }
    }

    // ------------------------------------------------------------- performance

    private var coldStartDone = false
    private var feedReadyDone = false

    private fun sinceProcessStart() = SystemClock.uptimeMillis() - Process.getStartUptimeMillis()

    /** The first frame of the first screen after the app process started. */
    fun firstFrameDrawn() {
        if (coldStartDone) return
        coldStartDone = true
        // Only a launch: the process may have started earlier for the background inbox check.
        val ms = sinceProcessStart()
        if (ms in 0..30_000) timed("cold_start", ms)
    }

    /** A feed's first posts are on screen, the first time since the app started. */
    fun feedShown() {
        if (feedReadyDone) return
        feedReadyDone = true
        val ms = sinceProcessStart()
        if (ms in 0..60_000) timed("feed_ready", ms)
    }

    /** A thread finished loading in [ms]. */
    fun threadLoaded(ms: Long) = timed("thread_load", ms)

    private fun timed(key: String, ms: Long) {
        val now = System.currentTimeMillis()
        scope.launch {
            if (!on) return@launch
            events += Countly.event(key, mapOf("bucket" to Countly.durationBucket(ms)), now, dur = ms / 1000.0)
        }
    }

    // ------------------------------------------------------------------- views

    private var routeScreen: String? = null
    private var tabScreen: String? = null
    private var viewerScreen: String? = null
    private var shownView: String? = null
    private var viewStart = 0L
    private var firstView = true

    /** The screen on top of the navigation stack, by its kind only ("Subreddit", "Post"). */
    fun route(name: String?) = scope.launch { routeScreen = name; switchView() }

    /** Home's selected tab ("Posts", "Explore"…). */
    fun homeTab(name: String) = scope.launch { tabScreen = name; switchView() }

    /** A media viewer over the screen ("ImageViewer"…), or null when none is open. */
    fun viewer(name: String?) = scope.launch { viewerScreen = name; switchView() }

    private fun currentScreen(): String? = viewerScreen ?: if (routeScreen == "Home") tabScreen ?: "Posts" else routeScreen

    private fun switchView() {
        if (sessionMark == 0L) return // the app isn't on screen
        val name = currentScreen()
        if (name == shownView) return
        endView()
        shownView = name
        viewStart = SystemClock.elapsedRealtime()
    }

    // One view event when a screen is left: counts the visit and its time on screen.
    private fun endView() {
        val name = shownView ?: return
        shownView = null
        if (!on) return
        val seconds = (SystemClock.elapsedRealtime() - viewStart) / 1000.0
        val seg = buildMap<String, Any?> {
            put("name", name)
            put("segment", "Android")
            put("visit", 1)
            if (firstView) put("start", 1)
        }
        firstView = false
        events += Countly.event("[CLY]_view", seg, System.currentTimeMillis(), dur = seconds)
    }

    // ------------------------------------------------------------- posts opened

    // Posts opened since the app last went to the background: sent as one
    // event per visit instead of one per post, to keep the event count low.
    private val postsOpened = AtomicInteger()

    fun postOpened() {
        postsOpened.incrementAndGet()
    }

    /** The app went to the background: sends this visit's posts-opened count. */
    fun flushPostsOpened() {
        val n = postsOpened.getAndSet(0)
        if (n > 0) track("posts_opened", mapOf("count" to bucket(n, 1, 5, 20)))
    }

    /** [n] as a coarse range, e.g. bucket(3, 1, 5, 20) = "2-5"; [edges] ascending. */
    fun bucket(n: Int, vararg edges: Int): String {
        var low = 0
        for (e in edges) {
            if (n <= e) return if (low + 1 >= e) "$e" else "${low + 1}-$e"
            low = e
        }
        return "${low + 1}+"
    }
}
