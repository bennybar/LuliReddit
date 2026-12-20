# Ilay for Reddit

**Why Ilay:** a native, fast Reddit client with a For You feed that learns on
your phone, not on a server, and that keeps working without an API key.

A fast, modern Reddit client for Android, built natively with Kotlin and
Jetpack Compose in a Material 3 Expressive design. You sign in on reddit.com
itself; no API key needed. The app talks
directly to Reddit; the only other data it sends is anonymous usage stats and
crash reports, to Ilay's own server (app launches, version, OS, country, which
feed you use, and a rough count of posts opened per visit — no account names,
ad IDs, subreddits or posts). Turn it off in Settings → About → Send anonymous
usage stats.

## Features

- Browse the frontpage, subreddits, custom feeds, and users, with
  Favorites a tap away from the title
- A personalized **For You** feed built entirely on-device, with explainable
  "why you're seeing this" labels and per-post tuning
- **Digest**: the posts that stood out in the last 24 hours in your favourite
  communities, in one short list, with an optional daily notification. Picked by
  how unusual a post is for its own community — no AI needed
- Full participation: vote, comment, reply, submit text/link/image/gallery/video
  posts, edit, and delete — with
  image/video attachments (and clipboard paste) in replies and messages
- Inbox with Replies, Mentions and chat-style Messages, optional background
  notifications (polling only — no Firebase/push services), and swipe to mark
  read/unread or delete
- Full-screen media: pictures grow out of the feed into the viewer, galleries,
  videos and GIFs, and **Browse media** to swipe through a feed's photos and
  videos
- Swipe actions on posts and comments (vote, save, reply, hide, mark read —
  your choice), collapsible threads, and in-thread search
- Translation of posts and comments (including DeepL or an AI service with
  your own key), and optional AI thread summaries with your own OpenAI-compatible
  key
- Themes: Material You or any colour you pick, palette styles, separate dark-mode
  colours, AMOLED black, several fonts, post layouts and corner roundness
- Saved, upvoted, history, read later, drafts, and post reminders
- Content filters, multiple accounts, backup and restore, and moderation actions
  on subreddits you moderate
- Offline cache, rate-limit awareness, and an in-app updater

## Screenshots

<p>
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="200" alt="A community feed">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="200" alt="A post with its comments">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="200" alt="Search">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="200" alt="Appearance settings">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5.png" width="200" alt="Settings">
</p>

## Compared with Infinity and RedReader

Two well-known open-source Android clients, as of December 2026:

| | Ilay | Infinity | RedReader |
|---|---|---|---|
| Sign-in | Reddit's own website sign-in, no API key | Reddit's API | Reddit's API (accessibility exemption from 2023) |
| Recommendations | On-device For You feed, Blend and Digest | Reddit's feeds | Reddit's feeds |
| Design | Material 3 Expressive, Compose | Material, Views | Lightweight, built for screen readers |

RedReader is the better pick if you rely on a screen reader; Infinity has years
of polish and a large settings catalogue. Ilay is for you if you want a modern
look, a feed that learns what you like, and a sign-in that doesn't depend on
Reddit's API keys. Spotted something out of date? Open an issue.

## How the "For You" feed works

Reddit doesn't give third-party apps access to its own recommendation engine, so
Ilay builds one on your device. Nothing about your interests ever leaves the
phone.

1. **Candidates.** Ilay pulls a pool of posts from the sources that actually
   matter to you: your subscription frontpage, fresh posts from your favourite
   subreddits, the communities you engage with most, what's rising in your
   subscriptions, and a small slice of r/popular for discovery. The feed is
   endless — scrolling past the first batch pages deeper into those sources and
   re-ranks as you go.
2. **On-device learning.** As you use the app it quietly learns which
   subreddits you care about — commenting counts most, then saving, upvoting,
   sharing, viewing media, and opening posts. It also learns *within* a
   community from post titles (a tiny local keyword model — so it can tell your
   F1 from your NBA). Everything decays over time, so the feed tracks your
   current taste, not last month's binge. All of it lives only in local
   storage, separately per account.
3. **Ranking.** Each candidate is scored by *community weight* (favourites ≫
   subscribed ≫ discovery, boosted by what you've learned), the post's
   popularity *relative to its own community* (so small subreddits aren't
   drowned out by big ones), recency, upvote ratio, and your keyword affinity.
   Posts you've opened — or that were shown twice and ignored — are demoted, so
   refreshes feel fresh.
4. **Diversity.** No single subreddit can dominate — posts are capped per
   community, and discovery picks are sprinkled in at roughly 1 in 6 so the
   feed stays mostly *your* communities without becoming repetitive. Discovery
   that matches your learned keywords outranks generic popular posts.
5. **Explainable & tunable.** Every post shows why it's there ("★ Favourite",
   "Because you engage with r/…", "Because you read posts about …",
   "Trending"), and a long-press lets you ask for more or less of a community,
   or mute it entirely.

## Install

Download the APK from the
[latest release](https://github.com/bennybar/LuliReddit/releases/latest) and
install it, or add it to Obtainium (Ilay is also listed in
[Obtainium's app directory](https://apps.obtainium.imranr.dev/)):

[<img src="docs/badge_obtainium.png" alt="Get it on Obtainium" height="54">](https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22com.bennybar.luli_for_reddit%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2Fbennybar%2FLuliReddit%22%2C%22author%22%3A%22bennybar%22%2C%22name%22%3A%22Ilay%20for%20Reddit%22%7D)

The app checks GitHub for newer releases and can update itself. News, help and
feedback: [r/IlayFR](https://www.reddit.com/r/IlayFR/).

## First run

Tap **Sign in with Reddit**. Reddit's own sign-in page opens inside Ilay; your
password goes only to Reddit, and no API key is needed.

> ⚠️ This uses Reddit's website rather than its official API. It can stop
> working if Reddit changes its site, and Reddit could treat it as against its
> usage policy. (See `docs/hydra-fallback.md`.)

**Signed in with an API key from an older version?** Reddit ended
self-service API keys on 11 November 2025 and stopped taking new requests for
API access on 31 October 2026. It starts cutting off personal keys on
**12 January 2027** and ends the remaining public API in **March 2027**. Ilay
shows a notice on Home; tap *Switch to website sign-in* (or Settings → Account)
and sign in with the same username to keep all your data.

## Build from source

Requires Android Studio (its bundled JDK) and the Android SDK.

```
./gradlew :app:assembleRelease
```

Release signing reads `key.properties` and the keystore from the repo root
(not committed). Without them, build a debug APK with `./gradlew :app:assembleDebug`.

## Tech

Kotlin, Jetpack Compose with Material 3 Expressive, Navigation Compose, OkHttp,
kotlinx.serialization, Coil, Media3, WorkManager. Reddit's
website sign-in, credentials stored in Android's encrypted storage.
No Google Play Services.

Not affiliated with Reddit, Inc.
