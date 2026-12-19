package com.bennybar.luli_for_reddit.core

import com.bennybar.luli_for_reddit.BuildConfig

/**
 * Central place for Reddit OAuth + API constants.
 *
 * The client id, redirect uri and (optional) Giphy key are NOT compiled in:
 * they are entered by the user on the login screen and stored securely at
 * runtime (see [com.bennybar.luli_for_reddit.core.storage.SecureStore]).
 *
 * Every "luli" identifier here is deliberate and must not be renamed — the
 * app's display name changed to Ilay, but users registered `luli://oauth`.
 */
object RedditConstants {
    val APP_VERSION: String = BuildConfig.VERSION_NAME
    const val GITHUB_REPO = "bennybar/LuliReddit"

    const val ACCESS_TOKEN_URL = "https://www.reddit.com/api/v1/access_token"
    const val OAUTH_API_BASE = "https://oauth.reddit.com"

    // "Website session" fallback (no API key): talk to the normal site the
    // way a logged-in browser does. See docs/hydra-fallback.md.
    const val WEB_API_BASE = "https://www.reddit.com"
    const val WEB_LOGIN_URL = "https://www.reddit.com/login"

    // Reddit's cookie-banner answer "only essential cookies" (what DuckDuckGo's and
    // Firefox's banner rules set): in regions that get the banner, its grey layer
    // otherwise covers the sign-in page (#497).
    const val WEB_COOKIE_CONSENT = "eu_cookie={%22opted%22:true%2C%22nonessential%22:false}; Domain=.reddit.com; Path=/; Max-Age=31536000; Secure"
    const val WEB_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) " +
            "Chrome/124.0.0.0 Mobile Safari/537.36"

    const val INSTALLED_CLIENT_GRANT = "https://oauth.reddit.com/grants/installed_client"
    const val VALIDATION_DEVICE_ID = "DO_NOT_TRACK_THIS_DEVICE"
    const val GRANT_REFRESH_TOKEN = "refresh_token"

    /** Reddit requires a unique, descriptive UA per its API rules. */
    fun userAgent(username: String?): String {
        val who = if (username.isNullOrEmpty()) "anonymous" else username
        return "android:com.bennybar.luli_for_reddit:${APP_VERSION} (by /u/$who)"
    }
}
