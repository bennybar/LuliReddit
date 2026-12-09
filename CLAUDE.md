# Ilay for Reddit — native Kotlin (branch `main`)

A full Kotlin/Jetpack Compose port of the Flutter app (≤ v1.0.51), released as
2.0.0. Same applicationId (`com.bennybar.luli_for_reddit`), same signing key,
so it installs as an update over the Flutter build and keeps the user's data.
The iOS app is native Swift in `swift/` (see `swift/PORTING.md`); updates go to
Kotlin and Swift only. Its Release build installs over the old Flutter iOS app
and keeps its data. iOS never ships GitHub releases (Android releases are this
Kotlin app). The Flutter app was removed from `ios/` on 2026-11-03: its last
state is in `main`'s history (`git show 4d6bbfd:ios/...`), its older history on
the GitHub branches `flutter` and `flutter-port`.

## Never rename (users depend on these)
applicationId/namespace `com.bennybar.luli_for_reddit`; OAuth redirect
`luli://oauth` (+ `redreader://rr_oauth_redir`); GitHub repo `bennybar/LuliReddit`;
Countly app key (analytics, countly.ibarak.org); cache dir `luli_cache`; every prefs key and secure-storage key.

## Build
Android builds run on **bennybar2**, not on this Mac (they spin up its fan; the user
wants the Mac free for their own work). `~/.local/bin/ilay-build [gradle tasks…]`
rsyncs the working tree (uncommitted changes included; no .git, swift/, named/) to
`/root/ilay-build` there, runs Gradle (`-q`, `nice`), and copies the APKs back to
`app/build/outputs/apk/` here. Default tasks: `:app:testDebugUnitTest :app:assembleRelease`.
```
~/.local/bin/ilay-build                       # tests + signed release APKs
~/.local/bin/ilay-build :app:assembleDebug    # compile check only
```
The server has its own `key.properties` + .jks (synced with the tree) and Gradle settings
in `/root/.gradle/gradle.properties` (4 GB heap, Kotlin in-process, daemon quits after
15 idle minutes: the box also runs media services). Incremental builds take seconds.
Local Gradle only as a fallback if bennybar2 is unreachable (say so):
`JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ANDROID_HOME="$HOME/Library/Android/sdk" ./gradlew …`.
iOS builds (xcodebuild) can only run on this Mac.
Release: versionCode scheme 20000+build: it must stay above the Flutter per-ABI codes, abi*1000+build, e.g. 2051 (needs `key.properties` + the .jks at
the repo root; both gitignored).
Emulator: the remote one on bennybar2 (see ~/.claude/CLAUDE.md): `~/.local/bin/remote-emu up`,
then `adb -s 127.0.0.1:15557` (x86_64: install `ilay-X-x86_64.apk`); **`remote-emu down` when done**.
adb at `~/Library/Android/sdk/platform-tools/adb`. Local AVDs only as a fallback.

Stack: AGP 9.4 (built-in Kotlin), Kotlin 2.4, Compose BOM 2026.09 +
Material 3 1.5 (Expressive), Navigation Compose (type-safe routes), OkHttp 5,
kotlinx.serialization (JsonElement parsing), Coil 3, Media3, WorkManager,
commonmark-java. minSdk 33 (Android 13; lowered from 34 in 2.0.19, issue #21 — no lower). No Play Services (F-Droid/IzzyOnDroid-safe).

## Architecture (package `com.bennybar.luli_for_reddit`)
- `app` (global, `AppContainer`) — manual DI: `app.prefs`, `app.secureStore`,
  `app.settings` (StateFlow<Settings>), `app.session` (SessionManager),
  `app.repository` (every Reddit endpoint), `app.client`, `app.rateLimit`,
  shared stores `app.postOverrides`, `app.hiddenPosts`, `app.history`,
  `app.threadVisits`, `app.contentFilters`, `app.offline`, `app.drafts`, and
  feature modules `app.feed`, `app.post`, `app.forYou`, `app.inbox`, `app.media`.
  Module constructors must use their `c: AppContainer` param, not `app`
  (the global is assigned after construction); `app` is fine inside methods.
- Per-account state implements `UserScoped.onUserChanged(username)`; keys via
  `userScopedKey(prefs, username, base)`.
- `core/` — Json helpers (`el["a"]["b"].str()`), RedditConstants, deep links,
  media links, net (RedditClient, Http, Catbox, Redgifs), storage (Prefs with
  Flutter-compatible types, FlutterMigration, SecureStore reading the Flutter
  encrypted file in place), Analytics + Countly (stats and crash reports to our own Countly server, plain HTTP, no SDK), Backup, UpdateChecker.
- `model/` — Post, Comment, InboxItem, Subreddit, RedditUser, Multireddit,
  Flair, Listing (immutable data classes, parsed exactly like the Dart models).
- `nav/` — `Route` (all destinations), `NavCache` (pass Post/InboxItem by id),
  `AppNavigator` = `LocalNavigator.current` / `app.navigator`: push, pop,
  openPost, openLink, openInBrowser, openImage/openGallery/openVideo,
  openPostVideo, share, shareWithTitle, showSnackbar, showActionError.
- `ui/` — theme (`IlayTheme`, Bloom palettes, `LocalVoteColors`, fonts),
  `Overlays.show { done -> … }` for imperative bottom sheets/dialogs (the
  Flutter `showModalBottomSheet` pattern), `ErrorView`, `friendlyError`.
- `feature/*` — screens. ViewModels hold screen state as StateFlow.

## Porting rules
- Port behaviour 1:1 from the Dart file(s): every setting, edge case, comment
  and speed trick (cache-first paint, prefetch, retries, debounces). Keep the
  "why" comments.
- Visual parity with Flutter's Material 3 "Bloom" design: cards
  `surfaceContainerLow` radius 28, stadium buttons/chips, filled inputs
  radius 18, floating pill nav, etc. Read the Dart widget tree for sizes.
- Lists: LazyColumn with stable `key`s and `contentType`; images via Coil
  `AsyncImage` sized to the slot; no work in composition that can be remembered.
