package com.bennybar.luli_for_reddit.feature.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.bennybar.luli_for_reddit.nav.LocalNavigator

/**
 * In-app content & conduct policy (EULA). Required for app-store distribution
 * of an app that surfaces user-generated content.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PolicyScreen() {
    val nav = LocalNavigator.current
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    fun open(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    @Composable
    fun H(t: String) = Text(
        t,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = cs.primary,
        modifier = Modifier.padding(top = 18.dp, bottom = 6.dp),
    )

    @Composable
    fun P(t: String) = Text(
        t,
        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 1.45.em),
        modifier = Modifier.padding(bottom = 8.dp),
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Content & conduct policy") },
                navigationIcon = {
                    IconButton(onClick = { nav.pop() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = padding.calculateTopPadding() + 8.dp,
                bottom = padding.calculateBottomPadding() + 32.dp,
            ),
        ) {
            item {
                P(
                    "Ilay is an independent, third-party client for Reddit. It is not made by, endorsed by, or " +
                        "affiliated with Reddit, Inc. All content is hosted by Reddit and provided through your own " +
                        "Reddit account.",
                )
                H("No tolerance for objectionable content")
                P(
                    "By using Ilay you agree not to use it to post, share, or promote content that is illegal, " +
                        "abusive, harassing, hateful, sexually exploitative, or otherwise objectionable. There is " +
                        "zero tolerance for objectionable content or abusive users.",
                )
                H("Reporting and moderation")
                P(
                    "You can report any post or comment from its menu, block users so you no longer see their " +
                        "content or messages, and hide posts. Reports are sent to Reddit and the relevant subreddit " +
                        "moderators, who review and act on them. Where you moderate, you can remove content directly.",
                )
                H("Reddit rules apply")
                P(
                    "All activity is also governed by Reddit's Content Policy and User Agreement. Violations may be " +
                        "actioned by Reddit independently of this app.",
                )
                FlowRow(Modifier.padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    TextButton(onClick = { open("https://www.redditinc.com/policies/content-policy") }) {
                        Text("Reddit Content Policy")
                    }
                    TextButton(onClick = { open("https://www.redditinc.com/policies/user-agreement") }) {
                        Text("Reddit User Agreement")
                    }
                }
                H("Adult content")
                P(
                    "Mature (NSFW) content is off by default and blurred until revealed. By enabling it you confirm " +
                        "you are of legal age to view such content in your jurisdiction.",
                )
                H("Your data")
                P(
                    "Ilay stores your API credentials, tokens, history, and settings only on this device, and talks " +
                        "directly to Reddit. Apart from the optional features below, the only other data it sends is anonymous usage stats and crash reports, " +
                        "to Ilay's own server (Countly): sessions, which screens are used, load times, errors and crashes, " +
                        "app version, OS and the phone's region — no account info, no ad identifiers, nothing that " +
                        "identifies you or what you read. You can turn it off in Settings › About. " +
                        "\"Sign out and delete keys\" in Settings › Account signs you out and deletes your saved keys " +
                        "(AI, Giphy, Azure, DeepL, a Reddit client ID); it leaves your history and settings. Those go when you uninstall " +
                        "Ilay, or one by one: Clear history on the History page, Clear cache and Clear translation " +
                        "cache in Settings. To delete your Reddit account, visit Reddit's settings.",
                )
                H("Features that send content to other services (optional)")
                P(
                    "A few features send content to a service other than Reddit. Each is off until you set it up " +
                        "or use it:\n\n" +
                        "• AI summaries, Digest's \"Use AI\" and translation with your AI service send the posts and " +
                        "comments involved to the AI endpoint you configure (OpenAI by default, or your own URL), " +
                        "with your own key. What an AI writes may be inaccurate.\n" +
                        "• Translation with Azure Translator or DeepL sends the text to Microsoft or DeepL, with " +
                        "your own key. Translation by your phone stays on it.\n" +
                        "• Videos you attach to a comment, and anything you attach to a private message, are " +
                        "uploaded to catbox.moe, where anyone with the link can see them; so is a comment's image " +
                        "where the community doesn't allow images.\n" +
                        "• The GIF picker sends your search to Giphy, with your own key.\n\n" +
                        "Your keys are stored securely and never included in backups.",
                )
                H("No warranty")
                P("Ilay is provided \"as is\", without warranty of any kind. You use it at your own risk.")
            }
        }
    }
}
