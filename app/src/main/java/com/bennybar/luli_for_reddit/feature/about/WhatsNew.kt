package com.bennybar.luli_for_reddit.feature.about

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bennybar.luli_for_reddit.BuildConfig
import com.bennybar.luli_for_reddit.app
import com.bennybar.luli_for_reddit.feature.feed.BloomTopBar
import com.bennybar.luli_for_reddit.feature.home.ILAY_SUBREDDIT
import com.bennybar.luli_for_reddit.feature.home.ilaySubredditActionNow
import com.bennybar.luli_for_reddit.feature.home.joinIlaySubreddit
import com.bennybar.luli_for_reddit.feature.markdown.RedditMarkdown
import com.bennybar.luli_for_reddit.nav.Route
import com.bennybar.luli_for_reddit.ui.Overlays

/** One release's highlights, as shown in What's new. */
class Release(val version: String, val date: String, val highlights: List<String>)

/**
 * What's new, newest first: the notable changes of each release since Ilay
 * 2.0 (the native app, with Reddit Home). Add the new release at the top
 * with every release.
 */
val CHANGELOG = listOf(
    Release(
        "2.0.213", "Dec 31, 2026",
        listOf(
            "New: Open Ilay with, in Settings › Feed under Favorites on Home: Home starts on the custom feed or favorite community you choose (#559)",
        ),
    ),
    Release(
        "2.0.212", "Dec 31, 2026",
        listOf(
            "New: Show parent in a reply's ⋯ menu shows the comment it answers, with a button to go to it (#558)",
            "Top bar menu, Explore sections and Side bar entries are put in order by dragging (#556)",
            "Tap the age on an opened post for its full date and time; a comment's is at the top of its ⋯ menu (#557)",
            "Fixed: Sign in could close the app every time, when the phone could no longer read the saved login",
            "Fixed: on Android 13, big GIFs filled the app's memory",
        ),
    ),
    Release(
        "2.0.211", "Dec 29, 2026",
        listOf(
            "New: a keyword, domain or flair filter can be for one community only: Settings › Read & hidden › Content filters (#552)",
            "New: Follow post in a post's ⋯ menu: Reddit notifies you about its new comments. With the website sign-in (#554)",
            "Settings › Navigation: the short choices are picked right on the page, with a Preview of the bars and the floating button (#551)",
            "Swiped rows land with a light bounce and round out as they come loose, and the rows beside them move less (#543)",
            "Fixed: videos could fill the app's memory and close it",
            "Fixed: renewing the website sign-in could close the app",
        ),
    ),
    Release(
        "2.0.210", "Dec 28, 2026",
        listOf(
            "Fixed: the app closed on the way back from a post to the Inbox's Reddit tab (#550)",
            "Fixed: the Inbox and Search could close the app when Reddit listed something twice",
            "The Inbox's Reddit tab has connected rows under Today and Earlier, as its other tabs (#550)",
            "The rows either side of the one you swipe move along a little, as Android's notifications: Inbox, History, Drafts and a profile's comments (#543)",
            "Fixed: a row you swiped and jerked back past its start could still be removed",
        ),
    ),
    Release(
        "2.0.209", "Dec 28, 2026",
        listOf(
            "New: hide the \"Ask about this thread\" button: Settings › Posts & comments (#548)",
            "Fixed: a row you swipe in the Inbox, History, Drafts or a profile's comments slides to the edge of the screen, instead of being cut off, and keeps its corners (#549)",
        ),
    ),
    Release(
        "2.0.208", "Dec 28, 2026",
        listOf(
            "New: Auto-translate titles in feeds (Settings › Translation), off by default. With a second language set, automatic translation can go into that one instead of your phone's (#547)",
            "Website sign-in: when something covers Reddit's sign-in form and the page looks blank, Ilay taps it away by itself",
            "Settings' categories have their icons in coloured circles, with a new one for Data & storage (#540, #541)",
            "Fixed: a swipe can start on a link (#546)",
            "Fixed: commenters' pictures that didn't load are asked for again (#544)",
            "Fixed: no loading indicator flashes when a picture or video opens (#545)",
            "Fixed: the floating button stays open on a page too short to scroll (#539)",
            "Fixed: rows keep their round corners while you swipe them (#543)",
            "Fixed: Translate no longer offers your language twice, once with its country",
        ),
    ),
    Release(
        "2.0.207", "Dec 27, 2026",
        listOf(
            "New: swipe left in the Inbox to hide one of Reddit's notifications (on Reddit too), or to delete a conversation under Messages",
            "New: Translate as a swipe on posts: Settings › Posts & comments › Customize swipes",
            "Fixed: the pull to refresh indicator no longer shows over the divider on a profile",
        ),
    ),
    Release(
        "2.0.206", "Dec 27, 2026",
        listOf(
            "New: App lock (Settings › Account): your phone's fingerprint, face or PIN to open Ilay, and again after a minute away. Off by default",
            "New: Translate in a post's ⋯ menu shows its title and text translated on the card, in any feed",
            "The side bar's Inbox shows its unread count in a coloured badge, like the bottom bar",
        ),
    ),
    Release(
        "2.0.205", "Dec 27, 2026",
        listOf(
            "Hide NSFW posts can now spare the pages you open yourself: turn off \"Also in communities and custom feeds\" to hide them only in Home's feeds (#535)",
            "Blur NSFW media can be turned off inside NSFW communities only (#535)",
            "Pulling to refresh blurs the NSFW and spoiler media you had revealed again (#535)",
            "Pulling to refresh in a community no longer cuts off the top of its banner (#532)",
            "The folded floating button no longer shows a piece of its label (#533)",
            "Going back to a user's page keeps its header as you left it (#529)",
        ),
    ),
    Release(
        "2.0.204", "Dec 26, 2026",
        listOf(
            "Best on the Frontpage, with the website sign-in, loads a proper batch of posts at a time instead of a few that trickle in (#531)",
            "Going back from a post on a user's page returns to where you were in the list, not the top (#529)",
            "A renamed custom feed shows its new name when you open it (#527)",
            "The floating button opens and folds faster, with a bounce both ways (#528)",
            "The first tab is called Home, and Saved is called Saved in the Profile menu (#530)",
            "Hide NSFW posts has its own switch for search: turn off \"Also in search\" to hide them only in feeds (#471)",
        ),
    ),
    Release(
        "2.0.203", "Dec 25, 2026",
        listOf(
            "Swiping back while a page is still opening goes back cleanly, without the two pages trading places (#525)",
            "The community's name no longer slides over the \"Viewing a single thread\" capsule (#522)",
            "\"Look further back\" looks twice as far with each tap (1,000, 2,000, then 4,000 posts), and shows how many posts it has looked through (#492)",
            "Usernames on comments are bolder in the Calm style (#524)",
        ),
    ),
    Release(
        "2.0.202", "Dec 25, 2026",
        listOf(
            "A big round of fixes from a full review of the app",
            "New post: picking a community no longer overwrites that community's saved draft; it asks which to keep. A post still uploading when you leave keeps going, and never goes out as another account",
            "Signing out also signs you out of Reddit's website inside Ilay, so the next sign-in starts clean",
            "Feeds: a failed refresh keeps the list and says why, the loading spinner at the end no longer sticks, and votes or saves made on Reddit elsewhere show up",
            "Saved, search and community pages show a Retry instead of loading forever when Reddit fails",
            "Posts open faster with the website sign-in (the thread was being fetched twice)",
            "Download saves every picture of a gallery, with the original image where there is one",
            "The video viewer closes with a swipe down, and a clip that fails shows Retry",
            "Editing a comment while it's translated edits your own text, not the translation",
            "Comment search opens collapsed threads when you step to a match",
            "Reddit links to a search open Ilay's search; wiki and submit links open in the browser",
            "\"Clear all data\" is now \"Sign out and delete keys\", which is what it does",
        ),
    ),
    Release(
        "2.0.201", "Dec 25, 2026",
        listOf(
            "A link to a comment opens on that comment, highlighted for a moment, instead of at the top of the post (#520)",
            "With the website sign-in, a comment you post shows your flair in that community straight away (#521)",
            "In long threads, every commenter's profile picture loads, not only the first 200 (#519)",
            "The Posts tab and menus use Material's current rounded home icon (#518)",
        ),
    ),
    Release(
        "2.0.200", "Dec 24, 2026",
        listOf(
            "A hidden spoiler covers its emojis too, and spoilers are drawn as rounded boxes (#517)",
        ),
    ),
    Release(
        "2.0.199", "Dec 24, 2026",
        listOf(
            "With Hide read posts, a feed where everything new is already read stops after 500 posts and offers \"Look further back\", instead of going through every post for over a minute (#492)",
            "Ilay remembers your last 20,000 read posts instead of 5,000, so posts you read a while ago no longer come back with Hide read posts (#516)",
            "A community you open after a few hours shows the loading view, not the posts from your last visit (#512)",
            "Vote arrows stretch a little toward their direction when you vote (#515)",
        ),
    ),
    Release(
        "2.0.198", "Dec 22, 2026",
        listOf(
            "With the website sign-in, changing your flair in a community, or your post's flair, works again instead of failing with an error (#510)",
        ),
    ),
    Release(
        "2.0.197", "Dec 21, 2026",
        listOf(
            "The top bar finishes whichever way is nearer when you stop scrolling, so a small scroll no longer hides or shows it all at once (#504)",
            "Polls show their options in search results (#505)",
            "Even space above and below the chips in search (#506)",
            "Browse media opened while the feed loads no longer runs through every post on its own (#507)",
            "\"Show N replies\" lines up with the comment in the Calm style, off the thread lines (#508)",
            "A pull to refresh no longer hangs on a request Reddit is slow to answer: it asks once more, and Feed activity notes slow answers (#492)",
        ),
    ),
    Release(
        "2.0.196", "Dec 20, 2026",
        listOf(
            "Scrolling right after you pull to refresh no longer leaves a blank band above the list, and coming back to the top while it refreshes moves the content back below the indicator, which no longer covers it (#503)",
            "Poll options stand out from the card in the Calm layout's light mode (#502)",
        ),
    ),
    Release(
        "2.0.195", "Dec 20, 2026",
        listOf(
            "With the website sign-in, commenters' profile pictures load like with an API key: quickly, all the way down long threads and in replies you expand later; post cards and Inbox get posters' and senders' pictures too (#501)",
        ),
    ),
    Release(
        "2.0.194", "Dec 19, 2026",
        listOf(
            "The website sign-in no longer gets stuck on a grey screen where Reddit shows its cookie banner: Ilay answers it for you with only essential cookies (#497)",
            "With the website sign-in, Best on the Frontpage keeps to the communities you've joined, without Reddit's recommended posts (#499)",
            "A suspended account gets a card on Posts saying how long is left, and a refused vote or comment says why (#500)",
        ),
    ),
    Release(
        "2.0.193", "Dec 18, 2026",
        listOf(
            "Faster feeds with the website sign-in: once Reddit turns down a feed's old format, Ilay asks for it the way Reddit's own app does straight away, instead of first making a request Reddit always refuses for every page",
        ),
    ),
    Release(
        "2.0.192", "Dec 18, 2026",
        listOf(
            "Videos have a rotate button, in the viewer and in Browse media: watch in landscape even with your phone's rotation locked. Closing the video turns the app back to portrait (#496)",
        ),
    ),
    Release(
        "2.0.191", "Dec 18, 2026",
        listOf(
            "Reddit is ending sign-ins with your own API key (from January 12, 2027, fully in March). If you use one, a notice on Home lets you switch to the website sign-in in one tap, keeping your settings, history and drafts",
            "New sign-ins use the website sign-in only, since Reddit no longer issues API keys",
            "Browsing without an account will stop working when Reddit ends API keys: Ilay now asks you to sign in instead of showing empty feeds",
        ),
    ),
    Release(
        "2.0.190", "Dec 17, 2026",
        listOf(
            "Read posts no longer vanish as you scroll: with hiding read posts on, they leave the feed when it next loads, so you can scroll back up (#490)",
            "Back from a profile or community opened in Browse media returns to the post you left (#490)",
            "Hide read posts (floating button) now jumps to the first post you haven't seen, and the button is in custom feeds too (#493)",
            "Videos zoom in Browse media, with a pinch or a double tap (#494)",
        ),
    ),
    Release(
        "2.0.189", "Dec 17, 2026",
        listOf(
            "Feeds with Hide read posts on open up to 4 times faster when you've read their newest posts: looking further down for unread ones no longer counts as Reddit being too slow, which started the load over twice (#492)",
        ),
    ),
    Release(
        "2.0.188", "Dec 17, 2026",
        listOf(
            "Browse media in For You and Blend no longer races through all the media by itself when Mark read on scroll and hiding read posts are both on (#490)",
            "History: hold down a row to start selecting, as well as tapping its picture (#491)",
        ),
    ),
    Release(
        "2.0.187", "Dec 16, 2026",
        listOf(
            "Pull to refresh: on feeds only the posts come down, and the chips stay put, as in Inbox (#485)",
            "Pull to refresh: let go past the loading indicator and the list springs back to it with the same bounce (#484)",
            "Pull to refresh: the indicator sits halfway between what's above it and the list (#484)",
            "Pull to refresh: scrolling while it refreshes takes the list back up under the indicator, with no blank band left above it (#485)",
            "Pull to refresh: pushing the indicator away no longer folds the expandable header in one go; it folds as you keep scrolling (#486)",
            "Search: pull to refresh keeps the results on screen under its indicator, instead of swapping them for a loading screen (#487)",
            "Catbox uploads that never finish end with an error after a while, so you can try again (#488)",
        ),
    ),
    Release(
        "2.0.186", "Dec 16, 2026",
        listOf(
            "Explore's carousels: the narrow card at the edge shows its name and Join cut off, as its picture is, rather than hiding them (#478)",
            "Side bar: your name at the top shows only the accent fill when pressed, without a grey layer over it (#483)",
            "Pull to refresh: the list follows your finger right under the loading indicator, which no longer sits on the chips, and springs back once refreshed (#484)",
        ),
    ),
    Release(
        "2.0.185", "Dec 16, 2026",
        listOf(
            "Swiping a reply down, or tapping the thread above it, folds it into a small bar with your text kept, so you can read and scroll the thread; tap the bar to go on. Back asks what to do with it (#481)",
            "A light tick when a tap folds or unfolds a comment (#482)",
            "Pull to refresh brings the list down with it, and it springs back once refreshed (#484)",
            "Side bar items fade their press fill in and out, and your name at the top squares off when pressed like the rest (#483)",
        ),
    ),
    Release(
        "2.0.183", "Dec 15, 2026",
        listOf(
            "r/all says Reddit has retired it, with a button to r/popular, instead of a blank feed: with the website sign-in Reddit now sends it back empty",
            "With Mark read on scroll on, posts you see in Browse media count as read too, so Hide read posts skips them later (#480)",
        ),
    ),
    Release(
        "2.0.182", "Dec 15, 2026",
        listOf(
            "Side bar items that aren't selected show a light fill while pressed, so you see them square off too, not just a quick flash (#477)",
        ),
    ),
    Release(
        "2.0.181", "Dec 15, 2026",
        listOf(
            "Home loads new posts when Android reopened Ilay's screen without restarting the app, as it does on any return, instead of showing the old ones until you pulled down (#470)",
            "Unblock a user from their profile: its ⋯ menu, or the Unblock button on a blocked user's page, which now says they're blocked instead of \"You don't have permission\" (#472)",
            "The refresh spinner moves up with the top bar as it slides away (#473)",
            "Back from Browse media to a post further down folds the big header, as scrolling there does (#474)",
            "A user's flair sits closer to their name and the time on post cards (#475)",
            "Browse media's menus and the post's ⋯ sheet are always black, like the page (#476)",
            "Side bar items square off a little while pressed, as the app's buttons do (#477)",
            "Explore's carousels keep the name and Join on mid-size cards; only the narrow one at the edge hides them (#478)",
        ),
    ),
    Release(
        "2.0.180", "Dec 14, 2026",
        listOf(
            "A RedGifs clip your phone can't play in HD plays RedGifs' SD file, with the same sound, in Browse media and the full-screen viewer (#469)",
            "Browse media tries a video's other addresses before saying it can't be played, as the feed does",
            "A community feed that opened before the network was up loads again when it's back, as Home does (#470)",
            "Feed activity covers community feeds too, with their checks for new posts (#470)",
        ),
    ),
    Release(
        "2.0.179", "Dec 14, 2026",
        listOf(
            "Settings › Feed › Feed activity: when Home / For You loaded, what started it and what came back, to copy into a report if the feed shows old posts on opening (#470)",
        ),
    ),
    Release(
        "2.0.178", "Dec 14, 2026",
        listOf(
            "Browse media can show only images, or only videos and GIFs: the filter button at its top, kept for next time (#468)",
            "RedGifs clips in Browse media and the full-screen viewer always play RedGifs' own file, which has the sound, as the feed does (#469)",
        ),
    ),
    Release(
        "2.0.177", "Dec 14, 2026",
        listOf(
            "Browse media: a pause button, and the speed and sound buttons moved next to the seek bar, so Share and ⋯ no longer go off the screen on videos (#465)",
            "Browse media on profiles: in a user's ⋯ menu (#465)",
            "Browse media can be your floating button, on Home and in communities: Settings › Navigation › Floating button (#465)",
            "Back from a community, profile or comments opened from Browse media goes straight to it, without the feed flashing first (#465)",
            "A post's page always shows its Save button: with Translate there too, it could be pushed off the edge, and now Share makes room instead. Save is in the post's ⋯ menu too (#467)",
            "Translate can be a comment swipe action: Settings › Posts & comments › Swipe actions (#466)",
            "Usernames on comments and on a post's page press as a pill (#463), and the ⋯ panel's shadow no longer blinks as it bounces open (#461)",
        ),
    ),
    Release(
        "2.0.176", "Dec 13, 2026",
        listOf(
            "A community's description card no longer jumps when you change the sort: 2.0.175's fix missed the moment the posts load (#460)",
            "The ⋯ menu panel opens with a little bounce, and follows the back gesture: swipe back and it shrinks toward its button (#461)",
            "Settings opened from the ⋯ panel has the same top bar as Settings in the side bar: the full search bar, or the search button that grows into one (#464)",
            "Pressing a post's community icon shows a circle, and its community name and username show a pill; the username showed nothing before (#463)",
            "Search results: the Browse media button has a filled icon, as the app's other floating buttons (#459), and the time button has the same room either side as the Profile tab's (#462)",
        ),
    ),
    Release(
        "2.0.175", "Dec 13, 2026",
        listOf(
            "A comment's ⋯ menu can hide all comments from that user; \"N comments hidden · Why?\" at the end of a thread says whose, and Show brings them back. Users you've blocked, on Reddit or here, have their comments and posts left out (#453)",
            "Search results: Browse media is a floating button, the sorts are filter chips and the time range is a clock button at the end of their row, always in view (#457)",
            "Communities and users in search results sit in grouped containers, their rows pressing as the rest of the app's (#452)",
            "The ⋯ menu panel grows out of its button and shrinks back into it (#454), and closes when you leave the app (#455)",
            "On a post's page, pressing one vote arrow no longer lights up the other one too (#443)",
            "Changing a community's sort no longer makes its description card jump (#456)",
            "Browse media follows the \"r/ and u/ before names\" setting (#458)",
        ),
    ),
    Release(
        "2.0.174", "Dec 13, 2026",
        listOf(
            "Browse media: opening a community, a profile or the comments from it and going back brings you back to Browse media, on the post you left (r/IlayFR)",
            "Browse media shows the post's flair under its title and the poster's flair beside their name (r/IlayFR)",
            "A post's ⋯ menu can download its image, GIF, video or all of a gallery's images, without opening it (r/IlayFR)",
        ),
    ),
    Release(
        "2.0.173", "Dec 12, 2026",
        listOf(
            "Long-press a link in a post or comment to copy it, share it or open it in your browser (#451)",
            "Search results have a Browse media button: page through the results' images and videos full screen (r/IlayFR)",
            "Explore: Popular and All form one connected pair in either order, All first included (#450)",
            "The highlight on a reply you just posted is lighter (#448)",
            "A community's name keeps its letter spacing as it moves from the post up into the top bar (#449)",
            "Back from Search to the page it opened from shrinks the search bar into its button again after you've opened a community from the results (#446)",
        ),
    ),
    Release(
        "2.0.172", "Dec 11, 2026",
        listOf(
            "A reply you just posted, and a comment search match, are highlighted with a light tint of your accent colour: in some palettes (Monochrome) the highlight was dark grey under dark text (#442)",
        ),
    ),
    Release(
        "2.0.171", "Dec 11, 2026",
        listOf(
            "Settings › Translation: with \"Your AI service\" picked, an AI key row shows whether your key is set and takes you to Settings › AI to add it (r/IlayFR)",
        ),
    ),
    Release(
        "2.0.170", "Dec 11, 2026",
        listOf(
            "Browse media has a seek bar for videos and GIFs, as the full-screen viewer has: tap or drag it to jump (r/IlayFR)",
            "Translation: a second language with a region (English (UK), Portuguese (Brazil)) works with your phone's translator, isn't offered for text already in that language, and \"Nothing to translate\" now says when your phone can't translate a language rather than blaming your phone's language (r/IlayFR)",
            "The theme row in the ⋯ menu shows the picked mode's icon: auto for System, a sun for Light, a moon for Dark (#445)",
            "A collapsed comment's preview is in the comment's own font and size, no longer italic (#434)",
        ),
    ),
    Release(
        "2.0.169", "Dec 10, 2026",
        listOf(
            "The side bar shows your picture and karma at once, as last loaded, and your favorite communities too, then updates them (#444)",
            "Pressing one vote arrow on the split vote pill no longer ripples the other one too (#443)",
            "A collapsed comment's one-line preview is at the comment's own text size, and in the Cards style it no longer shows the comment's markdown (#434)",
            "The search tag of a flair shows its images, not their :codes:, and \"Search in\" follows the r/ and u/ setting (#437)",
        ),
    ),
    Release(
        "2.0.168", "Dec 10, 2026",
        listOf(
            "On a community's or a user's page, tapping the name in the folded top bar takes you back to the top (#431)",
        ),
    ),
    Release(
        "2.0.167", "Dec 10, 2026",
        listOf(
            "Tapping a post's flair shows the community's posts with that flair: its search, with the flair as a tag in the field, newest first, with search's sorts and times (#437)",
        ),
    ),
    Release(
        "2.0.166", "Dec 10, 2026",
        listOf(
            "Opening the app after Android ended it overnight tries again when the network isn't up yet, rather than showing last night's posts as if they were new (#442)",
            "Fixed a crash that could happen when coming back to the app after a while (#435)",
            "Tapping a post's title opens the post, not its community: the community and user links take taps on their own text only (#440)",
            "Sliding a finger along the bottom bar highlights each tab and opens the one you lift on, rather than loading every tab on the way (#432)",
            "A collapsed comment keeps its header as it was: the name, flair and time stay put, and the Expand pill grows in at the end (#434)",
            "Reply and Collapse keep their words wherever they fit, at any font size, rather than losing them from the 4th reply level (#434)",
            "Videos in comments play by themselves, muted, as feed videos do (Settings › Autoplay media) (#441)",
            "Closing an image from a gallery carousel shrinks it back into its place: the carousel follows along as you swipe in the viewer (#433)",
            "Gallery dots stretch into a pill toward the next image as you swipe, in Browse media and post galleries; Browse media's counter has more room (#436)",
        ),
    ),
    Release(
        "2.0.165", "Dec 9, 2026",
        listOf(
            "Back from a post, community or profile opened from a link in another app returns to that app; the arrow at the top still goes to Ilay's Home (#430)",
            "Opening Ilay for a link no longer loads your feed underneath it; it loads when you go to Home (#430)",
        ),
    ),
    Release(
        "2.0.164", "Dec 9, 2026",
        listOf(
            "The New comment button's icon is filled again, like the other floating buttons, with its tail still on the left (#426)",
        ),
    ),
    Release(
        "2.0.163", "Dec 9, 2026",
        listOf(
            "The New comment button shows while the comments load, and works then too (#424)",
            "Join shows at once on the post page from your loaded subscriptions, rather than popping in with the comments (#424)",
            "The New comment icon is outlined, with its tail on the left like the other bubbles (#426)",
            "Meme and humour flairs get a single smiling face icon (#426)",
        ),
    ),
    Release(
        "2.0.162", "Dec 9, 2026",
        listOf(
            "The feed loads again by itself when the network comes back, if it couldn't reach Reddit when you opened the app (#428)",
            "A load that hangs on opening the app is given up and tried again, rather than waiting up to half a minute (#428)",
            "Coming back to the app after a while starts fresh network connections, so the first load doesn't wait on a dropped one (#428)",
            "Images on the post page no longer flash when the comments finish loading (#424)",
            "Outlined flair icons for the generic tag and news flairs too (#426)",
        ),
    ),
    Release(
        "2.0.161", "Dec 9, 2026",
        listOf(
            "Home loads faster: it shows as soon as Reddit's first posts are read rather than waiting for ten, and the rest follow",
            "Home's following pages come about half a second sooner",
            "Home no longer stalls before starting to load on some app starts",
        ),
    ),
    Release(
        "2.0.160", "Dec 8, 2026",
        listOf(
            "Gallery carousel applies on the post page too, and moved to Settings › Appearance › Layout, shown in its preview (#427)",
            "Post page while comments load: search, menu, comment sort, Join and the community picture show at once, and nothing shifts when the comments arrive (#424)",
            "The expandable header stays folded while a page's search is open (#423)",
            "New icons: flairs (picture, comedy mask, play, discussion) and comment counts (#426)",
            "Start screen in the icon's shades, with the orb swinging into place (#425)",
            "Palette styles work with wallpaper colours on phones that don't share the wallpaper's colour; round ripples on the colour circles (#422)",
            "Flair and OP pills slightly thicker (#415)",
            "Feeds load faster: hidden-post catch-up fetches more at a time, community pages download about half as much, and For You / Blend wait less on slow sources",
        ),
    ),
    Release(
        "2.0.159", "Dec 8, 2026",
        listOf(
            "Comment ⋯ menu: all icons in the outlined style (#420)",
            "Post page: the community name no longer jumps in size as it slides up into the bar or back down (#417)",
        ),
    ),
    Release(
        "2.0.158", "Dec 8, 2026",
        listOf(
            "\"N posts hidden\" at the end of a feed is now \"N posts hidden · Why?\": tap it to see what hid them (posts you hid, hidden communities, content filters, Hide NSFW…) with a button to show each again (#419)",
            "Post page: videos play by themselves, as in the feed, under Settings › Autoplay (#418)",
            "A spoiler or NSFW video or GIF starts playing once you reveal it, in the feed and on the post page (#418)",
            "Comment ⋯ menu: an icon beside every entry, and Colour / Block follow the setting that hides \"u/\" (#420)",
        ),
    ),
    Release(
        "2.0.157", "Dec 8, 2026",
        listOf(
            "User flairs and the OP badge are fully rounded pills, and flairs are in the accent colour again: the grey was too faint (#415)",
            "Image viewer: its top bar sits at the same height as every other screen's (#416)",
            "Image viewer: no more Open in browser button (the post page still has one), and Share uses the usual share icon (#416)",
            "Galleries: a Download all button at the bottom of the viewer saves every image in order (#416)",
            "Post page: as the community goes up into the bar, the poster's picture stays on top of its icon, and the name keeps one bolder weight all the way (#417)",
        ),
    ),
    Release(
        "2.0.156", "Dec 8, 2026",
        listOf(
            "Image viewer: double-tap and hold, then slide down to zoom in or up to zoom out (one-finger zoom)",
            "Slimmer OP badge and user flairs; flairs are now a neutral grey, so they aren't taken for post flairs or the OP badge (#415)",
            "User flairs on post cards too, beside the poster's name; Settings › Posts & comments › User flairs in comments / on posts turn them off (#415)",
            "A comment that's new since your last visit shows a small dot at the end of its header instead of a NEW label (#415)",
        ),
    ),
    Release(
        "2.0.155", "Dec 8, 2026",
        listOf(
            "Colour a user from a comment's or post's ⋯ too; their name now sits on the full colour, in a darker or lighter shade of it, on a rounded pill in post lines; the picker has a shade square, a hue bar and a hex code (#407)",
            "Settings › Posts & comments › OP and NEW badges: hide the badges beside commenters' names; NEW is no longer cut to \"NE\" at the end of a line (#412)",
            "Search on History and Settings: room under the open search field, so the list doesn't run up against it (#409)",
        ),
    ),
    Release(
        "2.0.154", "Dec 8, 2026",
        listOf(
            "After 2.0.152's menu bug: a one-time sheet lists what it may have done (posts hidden, communities hidden from the front page, filtered out or muted in For You) and undoes what you tick (#414, #410, #411)",
        ),
    ),
    Release(
        "2.0.153", "Dec 8, 2026",
        listOf(
            "Menus work again: in 2.0.152 opening a menu ran its actions by itself (a post's ⋯ hid the post, filtered out its community and opened the browser; Settings' choices picked the last option). If it happened to you, Settings › Read & hidden › Content filters lists the communities to remove (#414, #410, #411)",
        ),
    ),
    Release(
        "2.0.152", "Dec 7, 2026",
        listOf(
            "Press shapes on more buttons: Follow and Join, the profile sort, Explore's Popular / All and feed chips, Collapse / Expand, the reply sheet's buttons, Post and Send (#404)",
            "Your flair in a community: each choice shows as the flair itself, with its emoji and colours, in grouped rows; your flair shows the same way (#405)",
            "Colour a user: ⋯ on their profile › Colour user, and their name shows on that colour in comments and on posts; only on this device (#406)",
        ),
    ),
    Release(
        "2.0.151", "Dec 7, 2026",
        listOf(
            "Opening Ilay before the network is up, the feed tries again after a few seconds instead of keeping the saved posts until a pull (#393)",
        ),
    ),
    Release(
        "2.0.150", "Dec 7, 2026",
        listOf(
            "Settings › Appearance › Comments: Comment style, Vote indicator (was Mark what you voted on) and Comment buttons only on tap, shown in the preview; the text size is now called Comment body (#400)",
            "Threads: a New comments button switch hides the \"X new\" button (#401)",
            "Post page: the comment sort is joined to the comment count, your post's Edit to Join, and Sort comments is in ⋯ too (#402)",
            "Send buttons keep their colour while sending instead of turning grey (#403)",
        ),
    ),
    Release(
        "2.0.149", "Dec 6, 2026",
        listOf(
            "Floating chips slide over the status bar's fade instead of under it (#396)",
            "A plain launch screen: just the Ilay mark, no circle (#397)",
            "Subreddits: the rules are a rounded group with the press effect, and the ⋯ menu pairs its buttons and shows Theme and Hide read posts only if Home's menu does (#398)",
            "Top bar menus: buttons round out when pressed, the picked layout is a soft pill, and Dark mode is now a System / Light / Dark choice (#399)",
            "Floating buttons round out when pressed (#392)",
        ),
    ),
    Release(
        "2.0.148", "Dec 6, 2026",
        listOf(
            "Press shapes everywhere: Inbox, History, Drafts, Explore, Search, profile comments and menus round a pressed row out like Settings; post cards square off when pressed or held; chips and Calm's vote buttons show a quick tap too (#392)",
            "Appearance: the comments preview follows Profile pictures in comments (#395)",
        ),
    ),
    Release(
        "2.0.147", "Dec 6, 2026",
        listOf(
            "Feed previews no longer show \"&#x200B;\" on some posts (#390)",
            "Settings: a pressed row rounds its corners, like the rest of Material 3 Expressive (#392)",
            "Coming back to Ilay, the feed's reload tries again if the network isn't ready yet (#393)",
        ),
    ),
    Release(
        "2.0.146", "Dec 3, 2026",
        listOf(
            "Mini cards: Settings › Appearance › Thumbnail on the left puts the picture before the title, with smaller buttons (#389)",
        ),
    ),
    Release(
        "2.0.145", "Dec 3, 2026",
        listOf(
            "Post page: reading down a post while its comments load no longer jumps back to the top when they arrive (#388)",
        ),
    ),
    Release(
        "2.0.144", "Dec 2, 2026",
        listOf(
            "Comments: a video shows a preview of its first frame, in its own shape, instead of an empty box (#385)",
        ),
    ),
    Release(
        "2.0.143", "Dec 2, 2026",
        listOf(
            "Post page: leaving a community with the ✓ button can be undone, and Settings › Posts & comments › Join button on posts hides it (#383)",
            "Recent apps shows \"Ilay\", like the home screen (#382)",
        ),
    ),
    Release(
        "2.0.142", "Dec 2, 2026",
        listOf(
            "Messages: the bubble's tail on the first message of a run, and a new reply bar: one rounded field with Attach inside and a round Send beside it (#358)",
            "Appearance: each colour setting is a row of its own, like the rest of Settings (#375)",
            "Fixed: sending a new message failed with \"HTTP 401\" when signed in through the Reddit website",
        ),
    ),
    Release(
        "2.0.141", "Dec 2, 2026",
        listOf(
            "Communities' ⋯ menu: Settings, and Hide read posts and Dark mode switches, as in Home's menu (#380)",
        ),
    ),
    Release(
        "2.0.140", "Dec 2, 2026",
        listOf(
            "Videos: double-tap the left or right side to skip 10 seconds back or forward; keep tapping to skip more (#379)",
            "Appearance › Post title weight: bold or regular titles in feeds and on the post page alike (#378)",
            "Collapsed comments with a picture, GIF or video show its icon and label instead of the link (#377)",
            "Buttons and chips show their press animation on a normal tap too (#376)",
            "Appearance: the accent and palette settings have their own card, under the Light/Dark mode switch (#375)",
            "Profile pictures in comments moved to Appearance › Comments (#373)",
        ),
    ),
    Release(
        "2.0.139", "Dec 1, 2026",
        listOf(
            "What's new now has a button for r/IlayFR, Ilay's own community: news, help and ideas (#372)",
        ),
    ),
    Release(
        "2.0.138", "Dec 1, 2026",
        listOf(
            "Videos: when Reddit refuses a video's stream, Ilay plays its other copy instead of an error, and the error says what really went wrong (#371)",
            "Profile pictures in comments: Pictures, Initials or None, which hides the circle completely (#369)",
            "Home's menu: Dark mode and Hide read posts switches (#370); For You's \"Hide opened posts\" setting is named for what it does",
            "Custom feeds: removing a community shows Undo",
        ),
    ),
    Release(
        "2.0.137", "Dec 1, 2026",
        listOf(
            "New post: the community's rules while you write (post types, required flair, title and text rules), a searchable community picker, and Reddit's errors in plain words",
            "New post: one Images type (an image or a gallery with captions, links and reordering), text on every post type, photos and videos inside a text post, Preview, OC, and a full draft per community",
            "Photos and videos upload with the website sign-in too",
            "AI: write your own summary prompts or copy a built-in one to change it (kept in backups)",
            "Translation: any language as the second one (type its code), and translations are kept on the phone so a thread doesn't spend your quota twice",
            "Inbox notifications go away once their items are read (#366)",
            "Settings › Open videos without controls: just the video, a tap for the controls (#365)",
            "Custom feeds: adding more communities to a feed works again (#368); clearer comment pictures setting (#364)",
            "The post page keeps the card's picture while its own loads, instead of a blank and a second load",
        ),
    ),
    Release(
        "2.0.136", "Nov 30, 2026",
        listOf(
            "Posts: the community name and icon now slide up from above the title into the top bar as you scroll (#348)",
            "Different colours in dark mode: give dark mode its own wallpaper colours, accent or palette, e.g. Monochrome (#356)",
            "Quote is first in the text menu, closing a reply with only the quote doesn't ask to keep it, and Select text opens taller and drags up (#363)",
            "Appearance › Post flair: hide the flair chip on posts and the post page (#359)",
            "Messages: grouped bubbles with the time inside, cleaner date pills and message bar (#358)",
            "Buttons and chips square off a little while you press them (#361)",
            "Filter chips hide with the header on the first scroll (#362), Inbox's chips follow the transparent setting (#360), and the layout grid in Home's menu fills its last row (#357)",
        ),
    ),
    Release(
        "2.0.135", "Nov 30, 2026",
        listOf(
            "Posts: the community name is shown once; as you scroll, it and its icon move up from above the title into the top bar (#348)",
            "Pulling to refresh no longer folds the floating button (#346)",
            "Side bar: content fades under the status bar like the feeds, and its dividers are the same light grey as the tab bars (#347)",
            "Appearance: choice chips match the app's filter chips (fonts with ✓, styles with their icons) and selections use the light accent again (#351)",
            "Comment corner roundness moved to the Comments section, beside the preview (#349); the \"Default\" post style is now called \"Classic\" (#350)",
            "Monochrome theme: the tick in on/off switches is visible again (#352)",
            "Calm comments: the search and new-reply highlight fills the whole card (#353)",
        ),
    ),
    Release(
        "2.0.134", "Nov 30, 2026",
        listOf(
            "Inbox in Profile: the envelope now shows Inbox right in the Profile tab, and a person icon brings your profile back (no page on top)",
            "Your profile (from Home's top panel) switches to the Profile tab instead of opening a second copy of it",
        ),
    ),
    Release(
        "2.0.133", "Nov 30, 2026",
        listOf(
            "Translate no longer goes missing when you reopen a post you've seen (#345)",
            "Your own comments show first in a thread (under its default sort), with their replies (#344)",
            "Settings › Appearance › Subreddit icons: Icon, Letter, or Hidden for a cleaner feed and post page (#343)",
            "Post page title size: a new slider under Post titles makes the big title on the post page smaller or larger (#342)",
        ),
    ),
    Release(
        "2.0.132", "Nov 29, 2026",
        listOf(
            "Comment search uses the same search bar as Settings and History, with the match count and ↑ ↓ beside the field (#341)",
            "Inbox: the Sent tab is gone; your sent messages are in each chat under Messages (#340)",
        ),
    ),
    Release(
        "2.0.131", "Nov 29, 2026",
        listOf(
            "Swiping a comment or post no longer scrolls the page when your finger drifts up or down (#338)",
            "Calm comments: a swiped comment snaps back into its thread much faster, and the pieces above and below round their corners while it's out (#339)",
            "Quote: select text in a comment or the post and tap Quote to start a reply with it quoted (#337)",
        ),
    ),
    Release(
        "2.0.130", "Nov 29, 2026",
        listOf(
            "Search and Profile tabs now match: the same rounded indicator that bounces between tabs, a light divider, and only the picked tab in your accent colour (#335)",
        ),
    ),
    Release(
        "2.0.129", "Nov 29, 2026",
        listOf(
            "Calm comments: swiping to vote slides the whole comment, which comes loose from its thread with the vote colour beside it, then snaps back in (#331)",
            "Back gesture previews: the side bar slides away with your finger, pictures, galleries and videos shrink back toward their spot, and going back to Posts from another tab shows Posts behind it (#332)",
        ),
    ),
    Release(
        "2.0.128", "Nov 29, 2026",
        listOf(
            "Opening a picture or video: the page behind it no longer slides up and back while the status bar hides (#326)",
            "Favorites on Home: the second chip row is gone; tap Home's title (▾) to pick Home or a favorite (#333)",
            "A post you report leaves your feeds right away, with Undo (#325)",
            "Settings: hide the Saved tab in Profile (#330), choose how many Recently visited shows (#334), and set comment corner roundness (#331)",
        ),
    ),
    Release(
        "2.0.127", "Nov 29, 2026",
        listOf(
            "Videos and GIFs open from where they are too: they grow out of their card or the post into the player and shrink back on close (#326)",
            "Opening a picture or video no longer scrolls the page behind it up (#329)",
            "Report: the community's own rules are listed above Reddit's, so the report goes to its mods (#325)",
            "Switching from your profile to Home no longer leaves the status bar in the header's colours (#328)",
            "Profile and user pages: on tabs without a sort, its space closes smoothly and the tabs get the room (#327)",
        ),
    ),
    Release(
        "2.0.126", "Nov 29, 2026",
        listOf(
            "Pictures and galleries open from where they are: tap one in the feed, on a post or in a comment and it grows out of its spot into the viewer, then shrinks back into it when you close it, even into another gallery image you swiped to (#319)",
            "Profile and user pages: the tabs stay put when you switch, and the sort is a round icon button with a fixed place (#324)",
        ),
    ),
    Release(
        "2.0.125", "Nov 29, 2026",
        listOf(
            "Your profile's and users' Comments tab: connected rows with the community and author pictures, swipe to upvote or downvote (#321); comment post titles show emoji instead of HTML codes",
            "Threads: an ↑ arrow beside ↓ goes to the previous comment and then to the post; tapping the community name at the top opens it (#322)",
            "The top bar and the filter chips hide and come back together, Favorites row included (#320)",
            "GIFs that stayed on one frame now play in the feed and on the post page (#323)",
            "Redgifs in full screen: a failed lookup is retried and Ilay tells you if it can't reach Redgifs, instead of playing Reddit's silent copy (#323)",
            "Closing a community or profile picture: the header no longer shifts, so the picture shrinks back into its circle (#318)",
            "Anonymous usage stats and crash reports now go to Ilay's own server instead of Aptabase: no account, names or content, country only; turn it off in Settings › About",
        ),
    ),
    Release(
        "2.0.124", "Nov 28, 2026",
        listOf(
            "Inbox redesign: rows grouped by day with the subreddit's and the replier's pictures; Messages shows one row per person with a count of new ones, and opening a person shows all your messages with them in one chat (#315)",
            "Favorites on Home: Settings › Feed › Favorites on Home adds a row of your favorite custom feeds and communities under Home's chips; tap one to show it right there, tap your feed (or Back) to return (#311)",
            "Long-press Ilay's icon: Home and the 3 communities you open most (#317)",
            "A reply that's just a GIF or a picture shows a GIF or Image icon in the inbox instead of its link (#313), and inbox titles show emoji instead of HTML codes",
            "Settings › Feed › Refresh feed on open: coming back to Ilay after a minute or more loads new posts (#312)",
            "Redgifs clips in the feed play with sound (#310)",
            "AI translation and summaries wait and retry when the service says too many requests, and cope with odd replies, so one comment no longer fails a whole thread (#308)",
            "Profile banner fills the space under the status bar (#305); plain buttons when there's no banner (#307)",
            "Profile search: tighter user tag, no \"From\", follows \"r/ and u/ before names\" (#314)",
            "Inside a post: the poster's picture (with that setting on) and the round join button (#306); custom avatars get a solid background (#316)",
        ),
    ),
    Release(
        "2.0.123", "Nov 27, 2026",
        listOf(
            "Updates install inside the app: Update downloads the release for your phone and Android asks to install it. The first time, Android asks you to allow Ilay to install apps. Settings › About › Install updates in the app; off: download it in your browser as before",
            "Settings › About › Once a week at most: the update check at launch runs no more than once every 7 days (#303)",
            "User pages, your Profile tab and community pages: the banner scrolls away sharp instead of leaving a smear under the status bar, the picture no longer flashes a plain circle as it slides into the bar, and a big centred picture reaches the bar before the name (#298)",
        ),
    ),
    Release(
        "2.0.122", "Nov 27, 2026",
        listOf(
            "User pages and your Profile tab fold exactly like a community page: the picture and name slide into the top bar, the round buttons keep their blur, and the banner no longer lingers under the status bar (#298)",
            "A low-resolution banner no longer shows a blurry line where it meets the page",
            "Settings › Floating button in subreddits: its own choice, separate from Home (#300)",
            "Hide the floating button while scrolling: it disappears as you scroll down and comes back on the way up (#301)",
            "Settings › Read & hidden › Save search history: turn it off to keep no recent searches (#302)",
            "Translation: the \"OpenAI\" service is now \"Your AI service\"; it uses your AI summaries key and base URL, so OpenAI-compatible services like Grok, Groq or Gemini work too (#299)",
        ),
    ),
    Release(
        "2.0.121", "Nov 26, 2026",
        listOf(
            "User pages and your Profile tab get the community page's header: the banner under the status bar with round buttons on it, the picture over its edge, the name once, karma and account age, a round Follow and the description; without a banner, a large centred picture and name (#293)",
            "Another user's page has a 🔍 that searches their posts",
        ),
    ),
    Release(
        "2.0.120", "Nov 26, 2026",
        listOf(
            "Image posts upload their image again: Reddit had started rejecting how Ilay asked for the upload, so posts went up as text only (#296)",
            "Community banners: the status bar icons follow the banner under them and come back right when you leave (#291); a short, low-resolution banner shows sharp over its soft backdrop (#294)",
            "Settings › Feed › \"New posts\" button: turn off the pop-up that offers newer posts (#292)",
            "Search suggestions sit in a rounded group like the rest of the search page (#290)",
            "Explore, Profile and Inbox open search with the same growing animation as Posts (#295)",
        ),
    ),
    Release(
        "2.0.119", "Nov 26, 2026",
        listOf(
            "Appearance: a Preview button on each group (Layout, Colour, Text, Comments) opens the real post with that group's options under it, instead of a preview pinned over the page (#288)",
            "\"r/ and u/ before names\": the setting now also hides the u/ before user names (#289)",
            "Search: a full-width field with ← inside it, growing out of the search button with the words travelling along; page searches (Saved, History, Settings, Summaries) grow from their own 🔍 as a thicker pill, and with the Full top bar they and communities get the round search bar (#285)",
            "Community and profile pictures grow out of their circle into the viewer and back; the viewers close with a back arrow instead of × (#287)",
            "A community's description grows and shrinks smoothly on Show all / Show less (#286)",
            "Spoilers in the Home feed show the photo when tapped, not a blur, and stay revealed on the post page",
        ),
    ),
    Release(
        "2.0.118", "Nov 26, 2026",
        listOf(
            "Appearance: a live preview of a real post at the top, at true size, that changes as you change any option; it switches to a sample comment thread for comment sizes and steps aside for options it can't show",
            "Appearance: options change right on the page (layout chips, segmented choices, colour swatches, sliders), grouped as Layout, Colour, Text and Other, so nothing closes while you try them",
        ),
    ),
    Release(
        "2.0.117", "Nov 26, 2026",
        listOf(
            "Appearance: Corner roundness (Round, Medium, Small, Square) for posts' cards and media (#283)",
            "Two new post layouts: Compact (flat rows, a meta line on top, a slim action row) and Compact cards (the poster's picture, votes on the right) (#284)",
            "The poster's picture shows with the website sign-in too, where Reddit sends it with the post",
        ),
    ),
    Release(
        "2.0.116", "Nov 26, 2026",
        listOf(
            "Home feed: posts arrive complete on the first paint (flair, icons, size), and faster",
            "Feeds: cards fly in once, stay put when updated, and a fresh page doesn't yank you to the top",
            "Search: the search box grows into the search page (#271); with the Expandable top bar, Saved, History, Settings and Summaries search from a 🔍 in the bar (#247)",
            "Subreddit page: the icon sits lower, Join is a + by the name with a \"Joined\" note, no empty description card, and the description keeps its size (#277, #278); search and ⋯ share one pill (#282)",
            "Tap a community's or user's picture to see it full screen (#279)",
            "Side bar: long-press a recently visited community to remove it (#280)",
            "Search history: no more bare author: entries; a search in someone's posts shows their u/name tag (#281)",
            "Subreddit banners: the phone banner when there is one, and no more blurry zoom",
        ),
    ),
    Release(
        "2.0.115", "Nov 25, 2026",
        listOf(
            "Home feed: posts appear at their final size, the photo stays put instead of loading twice, and galleries fill in without resizing",
            "Home feed: the flair fades in when it arrives",
        ),
    ),
    Release(
        "2.0.114", "Nov 25, 2026",
        listOf(
            "Subreddit header: a bigger icon and name, the banner folds with the name, blurred button circles, and status bar icons that follow the banner's lightness (#268)",
            "Settings: the big header when opened from the side bar, and the list split into two groups (#268, #276)",
            "Videos: autoplay Off / On Wi-Fi only / Always, and pinch to zoom in the full-screen viewer",
            "Posts: the poster's picture on post cards, in Appearance (off by default) (#270)",
            "Comments: collapsing and expanding animate (#273); a setting to not reopen threads where you left off (#269)",
            "User pages: the actions in a ⋯ menu (#275); searching a profile shows a \"From u/…\" tag (#271)",
            "Fixes: popups spring back when not swiped away (#269), the ☰ looks like Material's (#258), AI shows busy errors instead of spinning (#267), Notification activity shows your check interval",
        ),
    ),
    Release(
        "2.0.113", "Nov 25, 2026",
        listOf(
            "GIFs: GIF posts Reddit labels as images now play, as Reddit's small mp4 copy (#265)",
            "Updates: the update notice shows what's new in the release it offers (#266)",
        ),
    ),
    Release(
        "2.0.112", "Nov 25, 2026",
        listOf(
            "Subreddit header: a community without a banner or a colour of its own gets a soft band of your accent colour instead of grey (#257)",
        ),
    ),
    Release(
        "2.0.111", "Nov 25, 2026",
        listOf(
            "Videos: a playback speed button (0.5× to 4×) next to Mute, in the viewer and Browse media (#260)",
            "Expandable top bar: the big title on Profile, Saved, History, Read later, Drafts, Custom feeds and Digest too, folding into the bar as you scroll (#247)",
            "Subreddits, with Header height on Medium or Tall: the community's banner (or its colour) as the header, the icon and name sliding into the bar as you scroll, and the description in a card with Show all (#257)",
        ),
    ),
    Release(
        "2.0.110", "Nov 25, 2026",
        listOf(
            "Videos from search and the Home feed can be downloaded again, with their sound (#261)",
            "Viewing a single thread: the capsule floats over the post without leaving a gap, stays while you scroll, and swipes away sideways, as does \"Back where you left off\" (#264)",
            "Top bars: the buttons sit at the same height on every tab and side bar page (#263)",
            "Side bar: the ☰ turns a little more as it fans (#258)",
        ),
    ),
    Release(
        "2.0.109", "Nov 24, 2026",
        listOf(
            "Search: pick a time range (Hour to All time) with any sort, not only Top (#255)",
            "AI: Gemini's OpenAI-compatible URL works as the custom base URL (#254)",
            "Galleries: no more \"X images · tap one to view\" line under them (#256)",
            "Side bar: the ☰ now fans out as the side bar opens, instead of spinning (#258)",
        ),
    ),
    Release(
        "2.0.108", "Nov 24, 2026",
        listOf(
            "Settings regrouped: new Read & hidden and Navigation pages, \"AI summaries\" is now AI, and Account holds your account, keys and API usage. Nothing was changed or removed, and search finds every setting",
            "Viewing a single thread: a floating capsule with Show all, like the scroll-to-top one, that slides away as you scroll (#253)",
            "Side bar: the ☰ turns as the side bar opens and closes (#252)",
        ),
    ),
    Release(
        "2.0.107", "Nov 24, 2026",
        listOf(
            "Expandable top bar: the filter chips no longer vanish for a moment while you pull the header open (#251)",
        ),
    ),
    Release(
        "2.0.106", "Nov 23, 2026",
        listOf(
            "Inbox: one row of chips (All, Unread, Replies, Mentions, Messages, Sent) in place of the tabs and the second row of filters. The bar and chips slide away as you scroll, and you can still swipe between them (#246)",
            "Expandable top bar: a fling back to the top opens the header too (#249), and the chips no longer blink while it folds (#248)",
            "Inbox and Profile: no more shading over the search bar (#248)",
        ),
    ),
    Release(
        "2.0.105", "Nov 23, 2026",
        listOf(
            "Post text in feeds shows its bold, italic, strikethrough and spoilers instead of the markdown marks (#241)",
            "Expandable top bar: scrolling back to the top opens the header as your finger moves, not all at once (#242), and the big title lines up with the chips (#243)",
            "Comment buttons only on tap: the buttons and the score slide and fade in and out; Explore's Show all opens smoothly; no more pop on Save and the Favorites star (#244)",
            "App font: \"Roboto\" is now called \"Default\", as it's your phone's own font (#245)",
        ),
    ),
    Release(
        "2.0.104", "Nov 23, 2026",
        listOf(
            "Settings › Appearance › Header height, for the Expandable top bar: Folded (always the small bar), Medium (as now) or Tall (as in 2.0.96) (#240)",
        ),
    ),
    Release(
        "2.0.103", "Nov 23, 2026",
        listOf(
            "Settings › Comment buttons only on tap: comments show just their text, with the score by the time; tap a comment for Vote, Reply and the rest (#239)",
            "New posts: the title and text start sentences with a capital letter",
            "The big title sits a little higher in the expanded header (#232)",
        ),
    ),
    Release(
        "2.0.102", "Nov 23, 2026",
        listOf(
            "Digest: a post you open and come back from leaves the list too, not only one you swipe (Show read keeps them)",
            "Digest: Standard is now about 20 posts (was 12). Rebuild today's digest from its menu to see it now",
        ),
    ),
    Release(
        "2.0.101", "Nov 23, 2026",
        listOf(
            "Digest: marking a post read takes it off the list at once, as hiding a post does in your feed; Undo puts it back",
            "Haven't tried Digest yet? A card at the top of Posts offers it, once",
        ),
    ),
    Release(
        "2.0.100", "Nov 23, 2026",
        listOf(
            "Text sizes for post titles, post text and comments, each on its own (Settings › Appearance, under Font size). They start at today's size, and \"Reset text sizes\" puts them all back",
        ),
    ),
    Release(
        "2.0.99", "Nov 23, 2026",
        listOf(
            "New: Digest. The posts that stood out in the last 24 hours in your favourite communities, in one short list. Turn it on in Settings › Digest, where \"How Digest works\" explains it",
            "It picks by how unusual a post is for its own community, so a small community's big day isn't drowned out, and a quiet day gives a short digest. No AI needed",
            "Your choice of communities (your favourites, or up to 15), how long it is, and where it shows: a chip at the top of Posts, its own tab, or only in the side bar and Profile menu",
            "Optional: with your own AI key, \"Use AI\" picks the posts, says why each matters, and can open with a short overview. It's off unless you turn it on, and a refresh only sends the new posts",
            "Order it your way: most notable, most upvoted, newest, or the AI's assessment",
            "Swipe a post to mark it read (left, right or both: your choice). Pull down for what's new: a refresh only adds posts, nothing already there goes away",
            "A daily notification at the time you pick, with your digest ready",
            "Settings › Appearance › Inbox in Profile: Inbox opens from an envelope at the top of Profile, for a three-tab bottom bar",
            "Our own subreddit: r/IlayFR, for news, help and ideas (Settings › About)",
            "Top bar: a hidden header stays hidden when you come back from a post; the folded big title sits as snug as other bars; Profile's buttons line up with the other tabs'; pushing a pull to refresh back up no longer folds the header first",
        ),
    ),
    Release(
        "2.0.98", "Nov 23, 2026",
        listOf(
            "Expandable top bar: the big title sits a little higher, and it stays folded when you come back from a post",
            "Settings › Feed: one \"Posts tab feed\" choice (For You, Blend, Reddit Home, Subscriptions) instead of the \"Home shows…\" switches",
        ),
    ),
    Release(
        "2.0.97", "Nov 22, 2026",
        listOf(
            "Home and Blend scroll more smoothly as you go deeper: Ilay reads only the new posts from your Reddit Home",
            "For You loads its later pages faster, and a slow source no longer holds up the first one",
            "On a slow connection, For You keeps what arrives late for the next page instead of dropping it",
            "With Hide read posts on, For You pages come back full",
        ),
    ),
    Release(
        "2.0.96", "Nov 22, 2026",
        listOf(
            "Expandable top bar: the big title sits at the foot of a taller header, and once folded the bar slides away as you scroll, as before",
            "A softer fade behind the status bar when the top bar is away",
            "Back leaves the app (when on) with Android's own back-to-home animation",
            "Search button on Profile, spoiler galleries in a post covered image by image, and outlined icons in Settings",
        ),
    ),
    Release(
        "2.0.95", "Nov 22, 2026",
        listOf(
            "Comments deep in a thread keep their ⋯ menu (Edit, Delete…): on narrow rows Reply and Collapse show just their icons",
            "Polls: \"Vote on reddit.com\" opens the post on Reddit's site, where you can vote",
        ),
    ),
    Release(
        "2.0.94", "Nov 22, 2026",
        listOf(
            "Expandable top bar: a big title at the top of Posts, Explore and Inbox that shrinks into the bar as you scroll",
            "Full top bar on Inbox and Profile too, with a search for your own posts on Profile",
            "New app font: Google Sans Flex, with rounded titles (Settings › Appearance › App font)",
        ),
    ),
    Release(
        "2.0.93", "Nov 22, 2026",
        listOf(
            "Long threads reopen where you left off after using the jump buttons too, and \"Back where you left off\" sits at the top instead of over the buttons",
            "More commenters' pictures show in long threads, and your own on your comments",
            "A reply with an image no longer says it failed when Reddit posted it",
            "Collapse AutoModerator and pinned comments: every pinned comment now starts collapsed",
            "New comment in the thread's ⋯ menu, your picture on the Profile tab, and Report for comments and users",
        ),
    ),
    Release(
        "2.0.92", "Nov 17, 2026",
        listOf(
            "The screen stays on while a video plays full screen",
            "Saved images and videos are named after the post's title",
            "Tap a user flair that's cut short to read all of it",
            "New setting: Hide thread buttons while scrolling (Posts & comments). They step aside while your finger scrolls a thread",
        ),
    ),
    Release(
        "2.0.91", "Nov 16, 2026",
        listOf(
            "New setting: Back leaves the app (Appearance). Off by default: when on, back on Posts leaves once there's nothing else for it to do",
            "Shorter For You tags: \"From r/x\" for communities you engage with, \"Subscribed · r/x\" for yours, and a fire icon for Trending",
            "When the next page fails to load, the feed says so with a Retry button instead of just stopping. Profile, Saved and Search lists show where they end",
            "Swiping to delete a message asks first",
        ),
    ),
    Release(
        "2.0.90", "Nov 16, 2026",
        listOf(
            "Spoiler posts keep their text covered, in feeds and in the thread, until you tap it",
            "Threads in contest mode say so above the comments: random order, scores hidden",
        ),
    ),
    Release(
        "2.0.89", "Nov 16, 2026",
        listOf(
            "Collapse AutoModerator and bots is only in Settings › Posts & comments now: it was also in Content filters, the same switch twice",
        ),
    ),
    Release(
        "2.0.88", "Nov 16, 2026",
        listOf(
            "Translation: DeepL with your own API key, as a service for languages your phone can't translate (Settings › Translation service)",
        ),
    ),
    Release(
        "2.0.87", "Nov 16, 2026",
        listOf(
            "Settings › Feed › Post text in feeds: show 5 or 10 lines of a post's text in feeds",
            "Your own comments have Edit and Delete at the top of their ⋯ menu",
            "Removing an entry from History slides it all the way out before it goes",
        ),
    ),
    Release(
        "2.0.86", "Nov 16, 2026",
        listOf(
            "Notifications: choose how often Reddit is checked, from every 15 minutes to every 6 hours",
            "A comment's ⋯ menu has Select text, to copy just part of it",
            "Names in comments have their own softer colour, so they stand apart from the text",
        ),
    ),
    Release(
        "2.0.85", "Nov 16, 2026",
        listOf(
            "Tapping the top bar's empty space no longer opens the post under it",
            "Flairs beside long names shorten or step aside instead of showing as an empty chip, and their images are bigger",
            "Links in a community's description, About and rules open",
            "Search suggests communities as you type",
            "Profile pictures in comments also work when signed in with an API key",
            "Mark read on scroll now marks a post once you've scrolled past it",
            "Collapse AutoModerator also collapses pinned bot comments, and it's in Posts & comments settings too",
            "The bottom bar hides with the same scroll as the floating buttons",
            "One Back gesture leaves the media viewer; Tune For You has the new menu look",
            "Settings: the For You and Blend switches say what they are: what Home shows",
        ),
    ),
    Release(
        "2.0.84", "Nov 15, 2026",
        listOf(
            "Explore: Popular and All are separate sections, so you can move or hide each one (side by side, they stay a pair)",
            "Filtering your communities shows Favorites, Recently visited and Subscriptions under their own headers",
            "The filter bar is one connected piece: its filter icon opens the sort, and the Favorites star is attached to it",
        ),
    ),
    Release(
        "2.0.83", "Nov 15, 2026",
        listOf(
            "Threads reopen where you left off, with a button to jump back to the top",
            "Notifications: a clearer app icon, short titles like \"u/name replied\" with the post's title above, and Mark as read and Reply buttons",
            "Menus have a fresh look: options in rounded groups with icons, and what's picked as a tinted pill",
            "Profile's sort: Top's time ranges show in the same menu",
        ),
    ),
    Release(
        "2.0.82", "Nov 15, 2026",
        listOf(
            "Posts you voted on glow in the vote's colour, as comments do (Settings › Mark what you voted on › Glow)",
            "Floating buttons fold only once you really scroll, open with a little bounce, and have less rounded corners",
            "Explore: each community in a list is its own segment, and the community rows move like the gallery carousel",
            "Explore's Full top bar is the same as Home's; with the side bar on, your picture is smaller and the search bar centred",
        ),
    ),
    Release(
        "2.0.81", "Nov 15, 2026",
        listOf(
            "Calm comments: swiping a comment to vote no longer hides its thread lines; they slide with it",
            "History and Summaries: the selection bar's × and count line up with the title",
            "For You's subtitle is now \"On your phone\", so it fits beside the title",
        ),
    ),
    Release(
        "2.0.80", "Nov 12, 2026",
        listOf(
            "Explore: Popular communities, a row of Reddit's popular communities you haven't joined, with Join",
            "It's loaded at most once a day, and you can hide or move it in Settings › Appearance › Explore sections",
        ),
    ),
    Release(
        "2.0.79", "Nov 12, 2026",
        listOf(
            "Explore redesign: each section sits in its own rounded card",
            "Recommended communities show their banner, with the picture over it",
            "Favorites is a row of community pictures; long press one to remove it",
            "Recently visited shows the first three, with Show all for the rest",
            "Explore's top bar follows Settings › Appearance › Top bar, like Home, and hides as you scroll",
        ),
    ),
    Release(
        "2.0.78", "Nov 12, 2026",
        listOf(
            "Settings › Appearance › Explore sections: show, hide and reorder Explore's sections",
            "Recommended for you is a carousel of up to 10 communities, each with its picture and a Join button",
        ),
    ),
    Release(
        "2.0.77", "Nov 12, 2026",
        listOf(
            "Spoiler and NSFW galleries cover each image, so you can still swipe through them; one tap reveals them all",
            "Spoiler covers have the same rounded corners as the media under them",
            "Calm comment threads: the lines run unbroken, each depth in its own soft colour, with rounded ends",
        ),
    ),
    Release(
        "2.0.76", "Nov 11, 2026",
        listOf(
            "Drafts gets the new look: a top bar that hides as you scroll and rounded containers",
            "Selecting in History flips the picture over to a tick",
            "Softer placeholder pictures, and people's profile pictures in search",
            "The side bar shows your name and karma beside your picture, with an option to hide the u/",
            "The full top bar keeps the ☰ and your picture outside the search bar; calm posts show round community pictures",
        ),
    ),
    Release(
        "2.0.75", "Nov 11, 2026",
        listOf(
            "Explore: Recommended for you, communities you enjoy in For You but haven't joined, with a Join button",
            "History is split by day: Today, Yesterday, then the date",
            "Swiping from the edge on Inbox and Profile drags the side bar out with your finger",
        ),
    ),
    Release(
        "2.0.74", "Nov 11, 2026",
        listOf(
            "Settings › Media › Loop videos: turn it off and full-screen videos stop at the end, with a replay button (GIFs still loop)",
        ),
    ),
    Release(
        "2.0.73", "Nov 11, 2026",
        listOf(
            "History shows each community's picture; tap the name to open the community",
            "History: tap a picture to select posts, then remove them together",
            "Removing from History offers Undo",
            "Profile: its ⋯ menu puts short entries side by side, and its header lines up with Home's",
        ),
    ),
    Release(
        "2.0.72", "Nov 11, 2026",
        listOf(
            "A subreddit or custom feed you open again after a few minutes loads its latest posts, no pull needed",
            "Inbox reloads when you open it and when new mail arrives, and new items show at the top",
        ),
    ),
    Release(
        "2.0.71", "Nov 11, 2026",
        listOf(
            "Read posts stay read: Hide read posts remembers far more of them, covers For You too, and a page of only read posts loads the next",
            "Saved and History: the top bar hides as you scroll, with a 🔍 to bring the search back; Saved's chips have room and float under the bar",
            "History looks like Gmail: one connected list with each community's letter and when you read it; swipe a row left to remove it",
            "Search: Recent in connected cards; a community or user you open from the results takes its search's place, with its picture; long-press one to remove it",
            "Profile: tap your name (▾) to switch accounts, now with their pictures; History, Read later, Drafts and more are in the ⋯ menu",
            "Full top bar without New post: one round bar, Search Reddit in the middle, a smaller picture",
            "With the side bar on, Inbox and Explore leave out the Settings button too",
            "The search tab you pick before searching shows as picked",
        ),
    ),
    Release(
        "2.0.70", "Nov 10, 2026",
        listOf(
            "The side bar slides fully closed before the next page opens",
            "Swiping a post to vote springs back smoothly, even after a quick flick",
            "Votes: no circle or pop on the arrows, just their colour; the glow fades in softly in Calm and shows on the thread's post too",
            "Settings › Posts & comments › Mark what you voted on: Glow, the old edge line, or Off",
            "With the side bar on, Profile leaves out the Settings button and the shortcuts the side bar already has",
        ),
    ),
    Release(
        "2.0.69", "Nov 9, 2026",
        listOf(
            "Settings › Appearance opens normally again (it jumped straight into Theme & colours, and Back couldn't leave)",
            "The side bar closes again after you pick a page or a tab",
        ),
    ),
    Release(
        "2.0.68", "Nov 9, 2026",
        listOf(
            "New Theme & colours page: preview presets, enter any hex colour, and pick a Material palette style (Expressive, Vibrant, Rainbow and more), with a live preview",
            "A short setup on a fresh install: restore a backup, pick your look, navigation and front page, then sign in. Every step can be skipped",
        ),
    ),
    Release(
        "2.0.67", "Nov 9, 2026",
        listOf(
            "Comments show their authors' profile pictures (with the website sign-in), in place of the letter dot. Settings → Posts & comments can turn it off",
        ),
    ),
    Release(
        "2.0.66", "Nov 9, 2026",
        listOf(
            "Comments you voted on glow softly in the vote's colour instead of a line down the side",
            "Threads: put the floating buttons left, middle or right; jump between OP's or your own comments (long-press goes back); hide the next-comment button; link posts show their picture at the top",
            "Unread inbox items stand out with a coloured card, and flairs sit on a light tint so they're easier to read",
            "Explore: a softer fade under the status bar, a search bar that lines up with Search, and long-press a Recently visited subreddit to remove it",
            "The side bar's pages open without a slide and their icons fill in; the floating buttons move down with the bottom bar as it hides",
            "Backups go to a folder you pick once; the History note can be closed; new search icon; no pop on Calm vote arrows",
        ),
    ),
    Release(
        "2.0.65", "Nov 5, 2026",
        listOf(
            "Reposts made with a Reddit share link now show the original post's photo or video instead of a reddit.com link",
        ),
    ),
    Release(
        "2.0.64", "Nov 5, 2026",
        listOf(
            "Crossposts that showed up as a bare reddit.com link now show the original post's photo or video",
            "A link to a Reddit post opens it in the app, and crossposts from someone's profile say \"from u/name\"",
        ),
    ),
    Release(
        "2.0.63", "Nov 5, 2026",
        listOf(
            "Subreddits and custom feeds: a tidier top bar (more actions under ⋯) that hides as you scroll down and comes back when you scroll up, like Home's",
            "Inbox: swiping from the edge (or right on All) opens the side bar, and swiping between sections works again",
        ),
    ),
    Release(
        "2.0.62", "Nov 5, 2026",
        listOf(
            "Pages you open from the side bar act like side-bar tabs: ☰ instead of the back arrow, and the side bar shows where you are",
            "Choose and order the side bar's entries, and the buttons in the top bar's menu (Settings → Appearance)",
            "Dim read posts can be turned off while keeping your history",
            "Browse media: closing it no longer makes the feed jump",
        ),
    ),
    Release(
        "2.0.61", "Nov 5, 2026",
        listOf(
            "Search shows community and user icons, and letter avatars get their own colour",
            "Mini cards: tap the thumbnail to open the photo or video full screen",
            "Clear Recently visited from Explore, or hide it (Settings → Data & storage). Thanks, Nath5!",
            "New option: the Posts tab can show r/all (Settings → Feed)",
        ),
    ),
    Release(
        "2.0.60", "Nov 5, 2026",
        listOf(
            "Browse media: swipe up through a feed's photos, galleries and videos full screen, with votes, comments and saving at hand. Find it in a subreddit's top bar or the Home menu",
        ),
    ),
    Release(
        "2.0.59", "Nov 5, 2026",
        listOf(
            "r/ and u/ mentions in comments and posts are links, and \"Crossposted from\" opens the original post",
            "Hide NSFW posts now also hides them in search, profiles, Saved and History",
            "Recently visited counts your visits, and can list the most visited first (Settings → Data & storage)",
            "The floating button can hide the posts you've read, and floating chips can be transparent or solid",
            "Show subreddit names without the r/ (Settings → Appearance)",
            "Comments: a small pin instead of the PINNED badge, and long flairs no longer hide the username",
            "Calm vote buttons fill with the vote colour and change shape when tapped",
        ),
    ),
    Release(
        "2.0.58", "Nov 3, 2026",
        listOf(
            "Choose the floating button on Home and in subreddits: New post, Search, Scroll to top, Refresh or none. Threads have their own choice (Settings → Appearance)",
            "Filter chips float back under the top bar in subreddits and custom feeds too, on a solid background",
            "Pick any accent colour with the new Custom colour option",
            "Edit the text of your image and gallery posts, not only text posts",
        ),
    ),
    Release(
        "2.0.57", "Nov 3, 2026",
        listOf(
            "For You and Blend: Blend shows more of your Reddit Home, fewer repeats on top, stories you've read step aside, and communities you enjoy but haven't joined show up",
            "Swiping a post or comment only starts on a clearly sideways swipe, so diagonal scrolls stay scrolls",
            "A new flair picker you can search, and Edit flair on your own posts",
            "Replies wait for an attachment to finish preparing, ask before discarding, and show a counter near the length limit",
            "Floating filter chips line up and no longer jump with the Full top bar; the search box is fully round",
        ),
    ),
    Release(
        "2.0.56", "Nov 2, 2026",
        listOf(
            "Full top bar: a wider search bar, and your profile picture opens the menu. New post beside it is optional (Settings → Appearance)",
            "Floating filter chips have an outline and settle into place smoothly, and you can turn them off (Settings → Feed)",
            "On Home the feed now runs softly under the status bar, and a small scroll up always brings the top bar back",
            "The search bar lines up better when you open search",
        ),
    ),
    Release(
        "2.0.55", "Nov 2, 2026",
        listOf(
            "Status bar icons follow the app's theme, so they stay visible when it differs from your phone's",
            "Comments: a big New comment button that folds as you scroll, and larger buttons above it",
            "Home: the filter chips float under the top bar when you scroll back up",
            "Search opens with a fade instead of sliding in, and search bars are fully rounded",
            "Saved and flair chips match the feed's, and content fades out below the status bar",
        ),
    ),
    Release(
        "2.0.54", "Nov 2, 2026",
        listOf(
            "With the side bar on, Back takes you to the top of the page, then to Posts, then opens the side bar",
            "Re-tapping the Profile tab scrolls it back to the top",
        ),
    ),
    Release(
        "2.0.53", "Nov 2, 2026",
        listOf(
            "Settings redesigned: categories with their own pages, rounded containers, and switches with a tick and a cross. Search still finds everything",
            "The floating buttons fold and open smoothly, and the Inbox's New message button folds too",
            "Your profile picture shows in the expanded header and the top bar",
            "Side bar: tap your profile at the top to open the Profile tab, in place of its own row",
        ),
    ),
    Release(
        "2.0.52", "Nov 2, 2026",
        listOf(
            "Recently visited now means the subreddits you actually opened, subscribed or not, in the side bar and in Explore. The list starts fresh with this update",
        ),
    ),
    Release(
        "2.0.51", "Nov 2, 2026",
        listOf(
            "The side bar shows your avatar and karma, your recently visited subreddits and your favorites",
            "A floating button on Home that folds as you scroll: New post or Search (Settings → Floating button on Home)",
            "The New post button in subreddits folds as you scroll, too",
            "The launcher label is now just \"Ilay\"",
        ),
    ),
    Release(
        "2.0.50", "Nov 2, 2026",
        listOf(
            "\"More replies\" works again, after a change on Reddit's side stopped it loading anything",
            "Each subreddit can have its own default sort (its About & rules sheet → Default sort)",
            "Search keeps its sort chips on screen while results load",
            "The tick in the sort chips sits properly toward the chip's edge",
        ),
    ),
    Release(
        "2.0.49", "Nov 1, 2026",
        listOf(
            "The top bar slides away and back with your finger, over the feed, and hides on your first scroll",
            "Comment style: pick Cards or Calm for comments, apart from your post style (Settings → Posts & comments)",
            "Post flairs show their own images, instead of a generic icon",
        ),
    ),
    Release(
        "2.0.48", "Nov 1, 2026",
        listOf(
            "Feeds: sort with one tap on a row of chips (Best, Hot, New, Top, Rising), and on Home switch to For You, Blend or Home the same way",
        ),
    ),
    Release(
        "2.0.47", "Nov 1, 2026",
        listOf(
            "Swiping a post or comment now brings in the action as its own card beside it, Gmail style",
        ),
    ),
    Release(
        "2.0.46", "Nov 1, 2026",
        listOf(
            "Expandable top bar: the title, search and ⋯ come back as soon as you scroll up",
            "Swipe actions fill with the action's color past the trigger point, and the icon pops, Gmail style",
            "Votes and saves pop when you tap them",
            "A Downvoted tab on your own profile",
            "Full-screen videos have a mute button, and Settings → Media can open them muted",
        ),
    ),
    Release(
        "2.0.45", "Oct 30, 2026",
        listOf(
            "Explore: the people you follow have their own Following section, and open their profile",
        ),
    ),
    Release(
        "2.0.44", "Oct 30, 2026",
        listOf(
            "Profiles: sort posts and comments by New, Hot or Top, and the profile header slides away as you scroll",
            "Custom feed share links (reddit.com/u/…/s/…) open the feed, not the user",
            "Swiping a comment in the Calm style slides it over the vote icon like a card, instead of tinting it",
            "The side bar no longer shows the page behind it while it opens",
        ),
    ),
    Release(
        "2.0.43", "Oct 29, 2026",
        listOf(
            "Translate posts, comments and AI summaries: on the post, in a comment's ⋯ menu, into your phone's language or a second one (Settings → Translation). On the phone where it can, else with your OpenAI key or Azure Translator",
            "Reddit Home and Blend load again with the website sign-in, with their galleries, videos and GIFs, and Home no longer falls back to For You after a while away",
            "Quarantined and restricted communities: \"View anyway\" right in Ilay",
            "Comments: collapse only the replies, and an edge marks the ones you voted on (Settings → Posts & comments)",
            "Preview a reply before sending it",
            "Clear cache now empties images and videos too and shows how much it frees; choose the image and video cache sizes",
            "With the website sign-in, feeds, comments, votes and saves switch to Reddit's app API if the website refuses them",
        ),
    ),
    Release(
        "2.0.41", "Oct 28, 2026",
        listOf(
            "Search works again with the website sign-in (Reddit had started refusing it)",
            "Share a Reddit post to \"Summarize with Ilay\": its AI summary opens over the app you're in",
            "\"Open in Ilay\" in the share menu opens a shared post in Ilay",
            "Search no longer crashes when Reddit refuses a request, and a failing tab doesn't hide the others' results",
        ),
    ),
    Release(
        "2.0.40", "Oct 26, 2026",
        listOf("Galleries in your feeds use the carousel too (turn it off in Settings → Media → Gallery carousel in feeds)"),
    ),
    Release(
        "2.0.39", "Oct 26, 2026",
        listOf(
            "Material 3 Expressive menus: grouped, with the current choice highlighted (Display, sort, comment ⋯)",
            "Join, Follow, Save and favourite stars are real toggles that change shape when on",
            "For You mix slider fills from the middle, so you see which way it leans",
            "Buttons' corners tighten as you press them (dialogs, Retry, back, ☰, ⚙)",
            "One pick-one style everywhere: post type, sign-in method, feed privacy",
            "Better with screen readers: tabs, votes, layouts, toggles and the video seek bar announce their state",
            "Galleries: a fling skips several images, and each image is labelled",
        ),
    ),
    Release(
        "2.0.38", "Oct 26, 2026",
        listOf(
            "Connected button groups: the Inbox filters, Search sort and Explore's Popular / All",
            "Polls show as one segmented list",
            "The side bar's ☰ sits in exactly the same spot on every tab",
        ),
    ),
    Release(
        "2.0.37", "Oct 25, 2026",
        listOf(
            "Material 3 Expressive loading: morphing-shape indicators everywhere Ilay is loading, including pull to refresh",
            "Saving media shows a wavy progress bar",
        ),
    ),
    Release(
        "2.0.36", "Oct 25, 2026",
        listOf(
            "User flairs show their emoji (club badges and the like), not just their text",
            "Calm layout: images and links have evenly rounded corners",
        ),
    ),
    Release(
        "2.0.35", "Oct 25, 2026",
        listOf(
            "Gallery posts open as a Material 3 carousel: one big image with the next ones peeking beside it",
            "Bottom bar outline can be turned off (Settings → Appearance)",
        ),
    ),
    Release(
        "2.0.34", "Oct 25, 2026",
        listOf(
            "User flairs next to names in posts and comments, and set your own flair from a community's About",
            "Custom feeds: one screen with all of them, rename, describe, make public or private, share, copy someone's public feed, and tap a community to open it",
            "A ⚙ button opens Settings directly; the Expandable top bar gets a search button",
            "Neater ☰ alignment and a cleaner New post icon",
        ),
    ),
    Release(
        "2.0.33", "Oct 22, 2026",
        listOf("And the other way: replies you opened in Reddit's notifications show as read in Ilay's Inbox (website sign-in)"),
    ),
    Release(
        "2.0.32", "Oct 22, 2026",
        listOf("With the website sign-in, replies you read in the Inbox are marked read in Reddit's notifications too (and Mark all read clears them there)"),
    ),
    Release(
        "2.0.31", "Oct 22, 2026",
        listOf("With the side bar on, swiping back on the main screen opens it, and back again closes it"),
    ),
    Release(
        "2.0.30", "Oct 22, 2026",
        listOf(
            "What's new: this list, once after each update, and any time in Settings → About",
            "Side bar navigation: Settings → Appearance → Navigation (bottom bar, side bar, or both)",
        ),
    ),
    Release(
        "2.0.29", "Oct 21, 2026",
        listOf(
            "AI summaries work with other providers (Groq, OpenRouter…) and any model ID",
            "Add a community to a custom feed from a post's ⋮ menu or the community's top bar",
            "Autoplay with sound, for feed videos (Settings → Media)",
        ),
    ),
    Release(
        "2.0.26 – 2.0.28", "Oct 18, 2026",
        listOf("Remind me about a saved post: pick when, get a notification, and see the reminder on the post"),
    ),
    Release(
        "2.0.24 – 2.0.25", "Oct 17, 2026",
        listOf(
            "Reddit's own notifications in the Inbox (website sign-in), with unread dots and older ones",
            "When Reddit rate-limits you, Ilay says how long to wait",
            "Select and delete several summaries at once",
        ),
    ),
    Release(
        "2.0.22 – 2.0.23", "Oct 17, 2026",
        listOf(
            "Profile tab: your posts, comments, saved and upvoted, with your stuff a tap away",
            "Settings moved to the ⋮ menu at the top of each tab",
            "Reddit Chat, voting in polls and Reddit's account settings (website sign-in)",
            "Poll results and your vote show in the post",
        ),
    ),
    Release(
        "2.0.20 – 2.0.21", "Oct 17, 2026",
        listOf(
            "Your votes stick when you go back into a thread or your profile",
            "Blend: choose Mostly Ilay, Balanced or Mostly Reddit",
            "Already seen elsewhere: drop a post you read in another app",
        ),
    ),
    Release(
        "2.0.19", "Oct 17, 2026",
        listOf(
            "Android 13 support",
            "Follow users",
            "Hide or dim read posts in more places",
        ),
    ),
    Release(
        "2.0.15 – 2.0.18", "Oct 16, 2026",
        listOf(
            "For You is out of beta and learns from more of what you do",
            "Familiar ↔ Discover: how adventurous For You should be",
            "Blend (Beta): your Reddit Home ranked by For You",
        ),
    ),
    Release(
        "2.0.11 – 2.0.14", "Oct 16, 2026",
        listOf(
            "Notification activity, Drafts and Ask AI about a thread",
            "Volume keys jump between comments; saved searches; collapse settings",
            "Smoother scrolling past GIFs in threads",
        ),
    ),
    Release(
        "2.0.1 – 2.0.7", "Oct 14, 2026",
        listOf(
            "Smoother scrolling in image-heavy feeds",
            "GIFs and stickers from your keyboard in replies and messages",
            "Hide a community from your front page, or filter it out everywhere",
            "Back never leaves the app from the main screen",
        ),
    ),
    Release(
        "2.0.0", "Oct 12, 2026",
        listOf(
            "Ilay rebuilt as a native Android app: faster, smoother, same data",
            "Reddit Home (experimental): your real reddit.com Home feed",
        ),
    ),
)

private const val SEEN_PREF = "whatsNewSeen"

private fun parts(v: String) = v.substringBefore(' ').split('.').map { it.toIntOrNull() ?: 0 }

/** Whether release [a] (its first version, for a range) is newer than version [b]. */
internal fun newer(a: String, b: String): Boolean {
    val x = parts(a)
    val y = parts(b)
    for (i in 0 until maxOf(x.size, y.size)) {
        val d = x.getOrElse(i) { 0 } - y.getOrElse(i) { 0 }
        if (d != 0) return d > 0
    }
    return false
}

/** The update notice's text: [message], then the new release's notes, scrolling when long (#266). */
@Composable
fun UpdateNoticeText(message: String, notes: String?) {
    Column {
        Text(message)
        if (notes != null) {
            Spacer(Modifier.height(12.dp))
            Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                RedditMarkdown(notes, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/**
 * Once after an update: what changed since the version you last saw here
 * (or this release's, the first time). Never on a fresh install.
 */
@OptIn(ExperimentalMaterial3Api::class)
suspend fun maybeShowWhatsNew() {
    val current = BuildConfig.VERSION_NAME
    val seen = app.prefs.getString(SEEN_PREF)
    app.prefs.setString(SEEN_PREF, current)
    if (seen == current) return
    val releases = if (seen == null) {
        val info = runCatching { app.context.packageManager.getPackageInfo(app.context.packageName, 0) }.getOrNull()
        if (info == null || info.firstInstallTime == info.lastUpdateTime) return // a fresh install: nothing is "new"
        CHANGELOG.take(1)
    } else {
        CHANGELOG.filter { newer(it.version.substringAfterLast(' '), seen) }.take(3)
    }
    if (releases.isEmpty()) return
    val ilayAction = ilaySubredditActionNow()
    val choice = Overlays.show<WhatsNewChoice> { done ->
        ModalBottomSheet(onDismissRequest = { done(WhatsNewChoice.Close) }) {
            Column(
                Modifier.navigationBarsPadding().verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
            ) {
                Text("What's new in Ilay $current", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(12.dp))
                for (r in releases) ReleaseNotes(r, showVersion = releases.size > 1)
                // Ilay's subreddit, where its news and help are (#372).
                Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(20.dp), modifier = Modifier.padding(top = 4.dp)) {
                    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 10.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Forum, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("r/$ILAY_SUBREDDIT", fontWeight = FontWeight.SemiBold)
                            Text("News, help and ideas", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        FilledTonalButton(onClick = { done(WhatsNewChoice.Subreddit) }) { Text(ilayAction) }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { done(WhatsNewChoice.All) }) { Text("All changes") }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = { done(WhatsNewChoice.Close) }) { Text("Got it") }
                }
            }
        }
    }
    when (choice) {
        WhatsNewChoice.All -> app.navigatorOrNull?.push(Route.WhatsNew)
        WhatsNewChoice.Subreddit -> joinIlaySubreddit()
        else -> {}
    }
}

private enum class WhatsNewChoice { Close, All, Subreddit }

@Composable
private fun ReleaseNotes(r: Release, showVersion: Boolean = true) {
    val cs = MaterialTheme.colorScheme
    Column(Modifier.padding(bottom = 12.dp)) {
        if (showVersion) {
            Row {
                Text(r.version, fontWeight = FontWeight.Bold, color = cs.primary)
                Spacer(Modifier.width(8.dp))
                Text(r.date, fontSize = 13.sp, color = cs.onSurfaceVariant)
            }
            Spacer(Modifier.height(6.dp))
        }
        for (h in r.highlights) {
            Row(Modifier.padding(bottom = 6.dp)) {
                Text("•", color = cs.primary)
                Spacer(Modifier.width(10.dp))
                Text(h)
            }
        }
    }
}

/** Settings → About → What's new: every release's highlights. */
@Composable
fun WhatsNewScreen() {
    val cs = MaterialTheme.colorScheme
    Scaffold(topBar = { BloomTopBar("What's new") }, containerColor = cs.surface) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(top = padding.calculateTopPadding()),
            contentPadding = PaddingValues(start = 12.dp, top = 8.dp, end = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(CHANGELOG, key = { it.version }) { r ->
                Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), color = cs.surfaceContainerLow) {
                    Column(Modifier.padding(start = 18.dp, top = 16.dp, end = 18.dp, bottom = 6.dp)) { ReleaseNotes(r) }
                }
            }
        }
    }
}
