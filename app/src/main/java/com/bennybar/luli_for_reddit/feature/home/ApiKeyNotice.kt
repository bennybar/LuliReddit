package com.bennybar.luli_for_reddit.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bennybar.luli_for_reddit.app
import com.bennybar.luli_for_reddit.auth.SessionState
import com.bennybar.luli_for_reddit.nav.AppNavigator
import com.bennybar.luli_for_reddit.nav.LocalNavigator
import com.bennybar.luli_for_reddit.nav.Route
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Reddit is ending API keys: self-service keys ended on November 11, 2025, new requests
 * for API access stopped on October 31, 2026, and it starts cutting off unregistered apps
 * (which everyone's own key is) on January 12, 2027, and ends the rest of its public API in March 2027. An account signed in with a key
 * gets a card at the top of Posts until it moves to the website sign-in; Not now
 * hides it for a few days, and Settings → Account keeps a line about it.
 *
 * Browsing without an account runs on the saved Client ID too, so it gets its own
 * card (its own Not now) asking to sign in, and once Reddit refuses the Client ID,
 * [SignInToKeepUsing] in place of Home.
 */
object ApiKeyNotice {
    private const val HIDDEN_UNTIL_KEY = "apiKeyNoticeHiddenUntil"
    private const val SIGNED_OUT_HIDDEN_UNTIL_KEY = "signedOutNoticeHiddenUntil"
    private const val SNOOZE_MS = 3 * 24 * 60 * 60_000L

    const val TEXT = "From January 12, 2027 Reddit starts turning off sign-ins with your own API key, " +
        "and in March 2027 they stop for good. Switch to the website sign-in to keep using Ilay: " +
        "your settings, history and drafts stay."

    const val SIGNED_OUT_TEXT = "Reddit is ending sign-in-free access through API keys from January 12, 2027. " +
        "Sign in with your Reddit account (website sign-in) to keep using Ilay."

    val hiddenUntil by lazy { MutableStateFlow(app.prefs.getLong(HIDDEN_UNTIL_KEY) ?: 0L) }
    val signedOutHiddenUntil by lazy { MutableStateFlow(app.prefs.getLong(SIGNED_OUT_HIDDEN_UNTIL_KEY) ?: 0L) }

    fun snooze(signedOut: Boolean) {
        val until = System.currentTimeMillis() + SNOOZE_MS
        app.prefs.setLong(if (signedOut) SIGNED_OUT_HIDDEN_UNTIL_KEY else HIDDEN_UNTIL_KEY, until)
        (if (signedOut) signedOutHiddenUntil else hiddenUntil).value = until
    }

    /** An account signed in with an API key ("oauth": not the website, not browsing without one), not snoozed. */
    fun shows(authMode: String, username: String?, hiddenUntilMs: Long, nowMs: Long): Boolean =
        authMode == "oauth" && !username.isNullOrEmpty() && nowMs >= hiddenUntilMs

    /** Browsing without an account (its app-only token uses the saved Client ID), not snoozed. */
    fun showsSignedOut(anonymous: Boolean, hiddenUntilMs: Long, nowMs: Long): Boolean = anonymous && nowMs >= hiddenUntilMs

    /**
     * The website sign-in, with fresh cookies. The same account signing in there
     * replaces its API-key login (SessionManager.loginWithWebSession saves it under its
     * username), and everything kept per account is keyed by the username, so it all
     * stays. Another account is added as usual. From browsing without an account, it's
     * a first sign-in: the per-account data kept while signed out moves to the account
     * (userScopedKey), as on any first sign-in.
     */
    fun switchToWebsite(nav: AppNavigator) = nav.push(Route.WebLogin(clearFirst = true))
}

/** Whether Posts shows the card now (either one). */
@Composable
fun rememberApiKeyNotice(): Boolean {
    val hiddenUntil by ApiKeyNotice.hiddenUntil.collectAsStateWithLifecycle()
    val signedOutHiddenUntil by ApiKeyNotice.signedOutHiddenUntil.collectAsStateWithLifecycle()
    val session by app.session.state.collectAsStateWithLifecycle()
    // Bumped by a website sign-in too: the same account moving off its key keeps its session.
    val accounts by app.session.accountsVersion.collectAsStateWithLifecycle()
    val authMode by produceState<String?>(null, session, accounts) {
        value = runCatching { app.secureStore.authMode() }.getOrNull()
    }
    val s = (session as? SessionState.LoggedIn)?.session
    val now = System.currentTimeMillis()
    return ApiKeyNotice.showsSignedOut(s?.anonymous == true, signedOutHiddenUntil, now) ||
        authMode?.let { ApiKeyNotice.shows(it, s?.username, hiddenUntil, now) } == true
}

/** The card: what's changing, Not now or Switch to website sign-in (Sign in, browsing without an account). */
@Composable
fun ApiKeyNoticeCard() {
    val cs = MaterialTheme.colorScheme
    val nav = LocalNavigator.current
    val session by app.session.state.collectAsStateWithLifecycle()
    val signedOut = (session as? SessionState.LoggedIn)?.session?.anonymous == true
    Surface(
        Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        shape = RoundedCornerShape(28.dp),
        color = cs.tertiaryContainer,
    ) {
        Column(Modifier.padding(start = 18.dp, top = 16.dp, end = 10.dp, bottom = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Key, null, Modifier.size(20.dp), tint = cs.onTertiaryContainer)
                Spacer(Modifier.width(8.dp))
                Text("Reddit is ending API keys", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = cs.onTertiaryContainer)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                if (signedOut) ApiKeyNotice.SIGNED_OUT_TEXT else ApiKeyNotice.TEXT,
                Modifier.padding(end = 8.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onTertiaryContainer,
            )
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { ApiKeyNotice.snooze(signedOut) }) { Text("Not now") }
                Spacer(Modifier.width(4.dp))
                Button(onClick = { ApiKeyNotice.switchToWebsite(nav) }) { Text(if (signedOut) "Sign in" else "Switch to website sign-in") }
            }
        }
    }
}

/**
 * In place of Home once Reddit refuses the saved Client ID while browsing without an
 * account (AuthRepository.accessEnded): feeds could only fail, so say why and offer the
 * website sign-in.
 */
@Composable
fun SignInToKeepUsing() {
    val cs = MaterialTheme.colorScheme
    val nav = LocalNavigator.current
    Column(
        Modifier.fillMaxSize().background(cs.surface).statusBarsPadding().navigationBarsPadding().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Icons.Outlined.Key, null, Modifier.size(48.dp), tint = cs.primary)
        Spacer(Modifier.height(16.dp))
        Text("Sign in to keep using Ilay", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(
            "Reddit has ended sign-in-free access through API keys, so Ilay can't load Reddit without an account any more. " +
                "Sign in with your Reddit account (website sign-in): your settings and history stay.",
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = { ApiKeyNotice.switchToWebsite(nav) }, Modifier.defaultMinSize(minHeight = 52.dp)) {
            Icon(Icons.AutoMirrored.Rounded.Login, null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Sign in with Reddit", fontWeight = FontWeight.SemiBold)
        }
    }
}
