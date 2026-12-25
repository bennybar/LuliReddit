package com.bennybar.luli_for_reddit.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bennybar.luli_for_reddit.app
import com.bennybar.luli_for_reddit.auth.SessionState
import com.bennybar.luli_for_reddit.data.Suspension
import com.bennybar.luli_for_reddit.nav.LocalNavigator
import com.bennybar.luli_for_reddit.nav.Route
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.math.ceil

/**
 * A suspended account (#500) gets a card at the top of Posts saying how long is
 * left, like reddit.com's banner. Voting, posting and commenting stay as they are:
 * Reddit refuses them, and the error then says why (AppNavigator.showActionError).
 */
object SuspendedNotice {
    /** The signed-in account's suspension, checked once per account per launch. */
    val current = MutableStateFlow<Suspension?>(null)
    private var checkedFor: String? = null

    suspend fun check(username: String) {
        if (checkedFor == username) return
        current.value = null
        // A failed check isn't marked done: the next time Posts asks, it tries again.
        try {
            current.value = app.repository.getSuspension()
            checkedFor = username
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    fun text(endsAtSeconds: Double?, nowMs: Long): String {
        if (endsAtSeconds == null) return "This account is permanently suspended. Check your inbox for Reddit's message."
        val days = ceil((endsAtSeconds * 1000 - nowMs) / 86_400_000.0).toInt().coerceAtLeast(1)
        return "This account has $days ${if (days == 1) "day" else "days"} left on its ban. " +
            "Until then Reddit won't let you vote, post or comment. Check your inbox for Reddit's message."
    }
}

/** The account's suspension, when it has one (null otherwise). */
@Composable
fun rememberSuspension(): Suspension? {
    val session by app.session.state.collectAsStateWithLifecycle()
    val username = (session as? SessionState.LoggedIn)?.session?.takeIf { !it.anonymous }?.username
    LaunchedEffect(username) { if (username != null) SuspendedNotice.check(username) }
    val suspension by SuspendedNotice.current.collectAsStateWithLifecycle()
    return suspension.takeIf { username != null }
}

@Composable
fun SuspendedNoticeCard(suspension: Suspension) {
    val cs = MaterialTheme.colorScheme
    val nav = LocalNavigator.current
    Surface(
        Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        shape = RoundedCornerShape(28.dp),
        color = cs.errorContainer,
    ) {
        Column(Modifier.padding(start = 18.dp, top = 16.dp, end = 10.dp, bottom = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Block, null, Modifier.size(20.dp), tint = cs.onErrorContainer)
                Spacer(Modifier.width(8.dp))
                Text("Your account is suspended", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = cs.onErrorContainer)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                SuspendedNotice.text(suspension.endsAtSeconds, System.currentTimeMillis()),
                Modifier.padding(end = 8.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onErrorContainer,
            )
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { nav.push(Route.Inbox) }) { Text("Open inbox") }
            }
        }
    }
}
