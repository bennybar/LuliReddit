package com.bennybar.luli_for_reddit.feature.feed

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bennybar.luli_for_reddit.app
import com.bennybar.luli_for_reddit.feature.post.copyToClipboard

/**
 * Settings › Feed › Feed activity (#470): the frontpage's loads, newest first, to copy into
 * a "the feed didn't refresh" report.
 */
@Composable
fun FeedActivityScreen() {
    val cs = MaterialTheme.colorScheme
    val lines by FeedLog.lines.collectAsStateWithLifecycle()
    val s by app.settings.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { FeedLog.open() }
    val settingsLine = "Keep feed for ${s.feedKeepMinutes} min · Refresh feed on open ${if (s.refreshFeedOnOpen) "on" else "off"}"

    Scaffold(
        topBar = {
            BloomTopBar("Feed activity", actions = {
                if (lines.isNotEmpty()) {
                    TextButton(onClick = {
                        copyToClipboard("Ilay ${com.bennybar.luli_for_reddit.BuildConfig.VERSION_NAME} · $settingsLine\n" + lines.joinToString("\n"))
                    }) { Text("Copy") }
                    TextButton(onClick = { FeedLog.clear() }) { Text("Clear") }
                }
            })
        },
        containerColor = cs.surface,
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(top = padding.calculateTopPadding()),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 130.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            item(key = "about") {
                Text(
                    "When your feeds loaded (Home, For You, communities), what started it and what came back. If a feed shows " +
                        "old posts when you open Ilay, tap Copy and paste it into your report.\n\n$settingsLine",
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .background(cs.surfaceContainerLow, RoundedCornerShape(28.dp))
                        .padding(16.dp),
                    fontSize = 14.sp,
                    color = cs.onSurfaceVariant,
                )
            }
            if (lines.isEmpty()) {
                item(key = "empty") {
                    Text("Nothing yet: loads will be listed here.", Modifier.padding(vertical = 16.dp), color = cs.onSurfaceVariant)
                }
            }
            itemsIndexed(lines, key = { i, _ -> i }) { _, line ->
                Text(line, fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 16.sp, color = cs.onSurface)
            }
        }
    }
}
