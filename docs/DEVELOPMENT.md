# Development notes

Technical documentation for TripleA Mobile. For an overview of the app, see the
[README](../README.md).

## Project layout

| Module    | What it is                                                                                   |
|-----------|----------------------------------------------------------------------------------------------|
| `engine/` | The TripleA game engine (delegates, data model, XML parser, AI), stripped of Swing/AWT, networking, lobby, chat and desktop forum posting (Play by Forum has its own client in `org.triplea.mobile.forum`). Plain Java 17 library, runs on the JVM and on Android. |
| `protocol/` | The JSON messages between the app and the game server (Kotlin, kotlinx.serialization). No engine dependency. |
| `online/` | Human seats played over those messages: `RemoteHumanUi` (host side, one per seat), `OnlineClient` (device side), `EventEncoder` and the placeable-units query. Kotlin on top of `engine/`; the server compiles the same sources against the desktop engine. |
| `online-client/` | The device's link to the game server (Kotlin on the JVM, OkHttp): `ServerApi` (REST, login and token refresh, save download), `GameConnection` (the WebSocket, question runner, reconnect) and `TokenStore`. Kept out of `online/` because the server compiles that one. |
| `app/`    | The Android application (Kotlin, Jetpack Compose). Map rendering, phase interaction, dialogs. |

### Engine

The engine is based on desktop tag `2026-10.16.15815` (commit `1f6b0edfd2`); the multiplayer
server runs the desktop engine at the same tag. `sh engine/upstream/diff.sh <desktop checkout> [tag]`
lists the files that differ from a tag: `mobile-only` files are expected (the `org.triplea.mobile`,
`org.triplea.geom` and `org.triplea.tree` packages and the other replacements listed below);
`differs` files are the adaptations listed below, and edits that are not part of a whole-file
replacement carry a `// mobile:` comment. To move to a newer tag: list the desktop commits since the base
tag that touch the files the engine has, port them, update the tag here, in
`engine/upstream/*.sh`, in `ENGINE_BASE_TAG` (`protocol/.../Protocol.kt`) and in the server repo, rename the resource in
`LocalGameSmokeTest.desktopSaveLoadsAndPlaysOn` and delete the old
`engine/src/test/resources/saves/desktop-<old tag>.tsvg`, then regenerate the desktop save fixture with
`sh engine/upstream/generate-desktop-save.sh <desktop checkout>` (needs git, internet (Gradle dependencies)
and a locally installed JDK 25 that Gradle can auto-detect, e.g. one downloaded by IntelliJ or Android
Studio into `~/.jdks`, plus any JDK 17 or newer on `JAVA_HOME` to start the Gradle wrapper; builds the
desktop engine in a temp folder, about a minute after the first run).

The engine sources were copied from the desktop project (`game-core`, `ai`, `map-data`,
`domain-data`, `xml-reader`, `java-extras`) and then reduced. It is synced with the upstream
release tag in `engine/src/main/resources/META-INF/triplea/product.properties` (upstream keeps a
placeholder there); *About* shows it after seven taps on the version. To sync, diff the upstream
engine modules from that tag to the new one, apply the changes, and update the tag in that file.
Notable changes compared to the desktop engine:

- `java.awt.{Point,Polygon,Rectangle,Dimension,Color}` are replaced by `org.triplea.geom.*`.
- `javax.swing.tree.*` (used by the game history) is replaced by `org.triplea.tree.*`.
- `ResourceLoader` uses plain file lookups instead of a `URLClassLoader`.
- `ClientSetting` is an in-memory stub holding only the settings the engine reads.
- Websocket message types, `PbemMessagePoster` and `Chat` are compile-time stubs. Play by Forum
  does not post through `PbemMessagePoster`: the app posts while the game thread waits at the
  end-turn step (see *Play by Forum* below).
- `games.strategy.triplea.ui.history.HistoryLog` keeps only the turn summary text of the desktop
  class (no Swing dialog, no territory/dice/production summaries); it builds the forum post.
- Language level and library usage are Java 17 (no `List.getFirst()` etc.).
- `MapData.getTerritoryAt` takes a filter for the current game's territory names: a map folder
  shared by several games (world_at_war) has polygons of other games on top of this game's ones,
  which otherwise swallow the tap ("Lower Burma" over "Burma").
- `InstalledMap.findContentRoot` prefers the closest folder with a `polygons.txt` that also has
  `baseTiles`: the cybertank repo ships a stray copy of its text files above the real `map/`
  folder, and desktop's closest-only rule finds no unit images there.
- `AbstractAi.movePause` / `combatStepPause` skip the pause while a hidden nation (map
  `isHidden`) plays its own step; desktop pauses for them too, which held 11_rings' helper
  nation `none` for about two minutes before the first human turn.
- Small fixes for SonarQube findings, each marked with a `// mobile:` comment: `Integer.compare`
  in comparators, a mutable copy in `FinishedBattle.unitsLostInPrecedingBattle` and
  `ProBattleUtils`, `BigDecimal.compareTo` in `MovableUnitsFilter`, linear regexes in
  `PointFileReaderWriter`, and the constants `AbstractTriggerAttachment.NOTIFICATION_TYPE` and
  `UnitAttachment.BOMBARD_PROPERTY` (renamed because they clashed with the serialized fields
  `notification` and `bombard`, which must keep their names for save games). Unused code was
  removed instead of fixed: `Timers.executeAfterDelay` (Swing), `PlayerEmailValidation` (lobby),
  `FileUtils.newTempFolder/createTempFile/replaceFolder`, `InstalledMap.readGameNotes` and
  `LocalizeHtml`. `org.triplea.geom.Color` has no lowercase aliases (`Color.black` is
  `Color.BLACK`).
- `SafeObjectInputStream` does not allow `java.awt.*` (Android has none), so a save that carries
  AWT objects fails on the JVM tests exactly as on the phone. `GameDataManager.loadDelegates`
  loads delegate classes without initializing them before the `IDelegate` check.
- `SafeObjectInputStream` reads `java.util.CollSer` (how a JVM serializes `List.of`, `Set.of` and
  `Map.of`) as `org.triplea.mobile.CollSer`, which rebuilds unmodifiable collections: Android has
  that class only from API 30, so a save written by the server, a computer or a newer phone would not load on Android 10
  otherwise (#40).

The mobile specific API lives in `org.triplea.mobile`:

- `MobileEngine` – configuration (data folder), map discovery, parse/load/save games
- `LocalGameSession` – creates and runs a local `ServerGame`
- `HumanPlayerUi` / `HumanPlayerUiAdapter` – the blocking questions the engine asks a human
- `MobilePlayer` – the human `Player` implementation (port of the desktop `TripleAPlayer`)
- `GameEventListener` / `MobileDisplay` – battle and message events
- `UnitImageNames` – unit icon file naming rules
- `forum.*` – Play by Forum on the two NodeBB forums desktop posts to, `Forum`
  (forums.triplea-game.org: games in category 45; www.axisandallies.org/forums: Browse and new
  games in the game category the player picks, "Play Boardgames" 16, "League" 29, "Tournaments"
  25 or "Team Games" 33, My games anywhere below "Play Online Axis & Allies" 65; each with desktop's
  `FORUM_POSTER_NAME`, so saves cross between desktop and mobile; every `GameThread` carries its
  forum): `NodeBbClient` (port of desktop
  `NodeBbGameThreads` from the `feat/modern-ui` branch: games, threads, save downloads, uploads,
  replies, new threads; plus editing and deleting the player's own posts and loading post
  pictures), `ForumMarkdown` (the editor's Markdown as HTML, for the preview), `MartiDice` (dice.triplea-game.org as `IRandomSource`, never a local
  fallback), `PbfPost` (desktop's exact post title, text and save name), `TurnPoster` (upload
  once, retry the reply), `PbfProperties` (desktop's game property names) and `Http` (the one
  network seam, `HttpURLConnection`; forum requests follow no redirect so the session cookie
  stays on the forum). Tests in `engine/src/test/java/org/triplea/mobile/forum` answer from fixed
  JSON.

`engine/src/test` contains a smoke test that runs an AI-only game on the minimap for three rounds
and round-trips a save game.

### App

- `GameController` – singleton that owns the session, implements `HumanPlayerUi` and publishes
  `UiRequest`s (move, purchase, place, battle, casualties, ...) as Kotlin flows
- `MapSnapshot` – rendering data (territory paths, owner colors, unit stacks) built under the
  engine read lock whenever the game data changes
- `MapView` – Compose canvas with pinch zoom/pan, tile drawing and tap-to-territory hit testing
- `GameScreen` / `Dialogs` – phase panel and the dialogs for engine questions
- `forum/` – Play by Forum: `ForumLoginScreen` (the forum's login page in a WebView; the
  `express.sid` cookie is kept by `ForumAccount`, AES-GCM encrypted with an Android Keystore
  key), `ForumGamesScreen` (my games with a "your turn" guess as desktop makes it, browse
  the first 3 pages of the forum's game category, a switch between the two forums, each with its
  own sign-in, search and a 60-day inactive filter via `GameSearch`), `ForumThreadScreen` (posts on cards with their pictures, a "new posts" line,
  pull to refresh, quote / edit / delete per post, a reply kept as a draft per thread with
  pictures and the player's own saves attached, Join (Start game in a one-page thread without a
  save: the setup's game list and dice emails, the first turn posted to that thread), open a save with a
  missing-map download; each save asks Watch or Join: Watch is `GameController.watchSave`, a
  session whose game loop is never started, so nothing is asked, rolled or posted),
  `ForumTurnSheet` (end-turn review: Keep playing or Send; the same dialog posts the game as it
  stands from the game menu's Multiplayer > "Post save to forum", desktop's "Manual Gamesave Post" with the
  turn so far, not marking the turn posted; "Ask opponent" in every must-answer dialog and in the
  battle window footer opens it with the question quoted and a screenshot (`ForumScreenshot`,
  PixelCopy of the game window) attached, then offers to stop until the answer; the save is taken
  while the engine waits for the answer and resumes at that question, see
  `HumanPlayerFlowTest.saveWhileAskedResumesAtTheQuestion`), `ForumEditor` (the shared Markdown
  editor: toolbar, preview, @mention of the thread's players), `ForumTurnJob` (a JobScheduler
  job every 15 minutes, Android's shortest period, while signed in, and once when the app comes to
  the front: one "your turn" notification per unseen last post of a game active in the last 60
  days; the tap opens the thread; the forum has no web push plugin, so there is no push. While
  open, My games refreshes quietly every minute and a thread offers newer posts every minute),
  `ForumThreadState` (drafts, last
  post seen, last notified, and games the player stopped following: off My games, no
  notifications, a "Stopped" chip lists them; the bell in the thread's top bar switches it),
  `ForumThreadPicker` (a new game in an existing thread: the player's and the forum's open threads,
  searchable, those opened in the app most recently first) and
  `ForumSaves` (which thread a downloaded save belongs to, and the rule that a forum game keeps
  only its newest save: a download, a sent turn or a manual post deletes the thread's older saves;
  a turn put off with "send later" survives downloads; the load screen applies the rule to saves
  already on the device and shows the thread title). A forum game's setup writes the dice
  emails: the player's as `DICE_SERVER_EMAIL_1`, every other player's in `DICE_SERVER_EMAIL_2`
  separated by spaces (desktop's "CC"; "Add player" adds one); every address used or read from a
  save is remembered (`AppSettings.diceContacts`) and offered in each field. `GameController` sets
  `FORUM_POSTER_NAME`/`FORUM_POSTER_TOPIC_ID` and the dice source.
  At Send it marks the turn posted, saves as `triplea_<topic>_<round><abc>.tsvg`, uploads and
  replies, as desktop does. Unlike desktop, the player's message stands right under the title, set
  apart by a rule from the game line and summary (`PbfPost.content`); the title stays first, as
  desktop reads the turn from the post's teaser. The thread view shows the message highlighted
  above the summary for both layouts (`PbfPost.parts`). The turn review lists the nations the
  post covers ("Keep playing") and says when the next nation is an ally (`PbfTurn.nextAlly`).

## Building

Requirements (nothing needs to be installed system wide):

- Any JDK 17 or newer to run Gradle. Android Studio's bundled JDK works; on the command line a
  portable JDK in `C:\dev\tools\jdk-17` was used. The engine is compiled with `--release 17`, so
  the JDK version running Gradle does not matter.
- Android SDK with platform 36 and build-tools 36.0.0 – `C:\dev\tools\android-sdk`
  (`local.properties` points to it; adjust `sdk.dir` for another machine)

In Android Studio simply open the project folder; the Gradle wrapper (9.6) and the Android Gradle
plugin (9.4) are configured in the project. Do not run a command line build while Android Studio
is building: both write to the same `build/` folders and the outputs end up incomplete.

```powershell
$env:JAVA_HOME = "C:\dev\tools\jdk-17"
.\gradlew :engine:test            # engine unit/smoke tests (JVM)
.\gradlew :protocol:test :online:test   # message golden file, online seats playing the minimap
.\gradlew :online-client:test     # REST client and WebSocket against a scripted MockWebServer
.\gradlew :app:testDebugUnitTest  # app logic without Android (app/src/test, e.g. AppUpdaterTest; CI runs it too)
.\gradlew :app:assembleDebug      # APK in app\build\outputs\apk\debug\
.\gradlew :app:installDebug       # install on a connected device / emulator
```

The app runs on Android 10 (API 29) and newer. The engine relies on Java 11/17 library methods
(`String.isBlank`, `Stream.toList`, ...), provided through desugaring.

### Release builds

`assembleRelease` runs R8 (the engine itself is kept unobfuscated, see `app/proguard-rules.pro`,
because it relies on reflection and Java serialization). The APK is signed only when a keystore
is configured; it is never signed with the debug key:

```
RELEASE_STORE_FILE=release.keystore      # path relative to the project root
RELEASE_STORE_PASSWORD=...
RELEASE_KEY_ALIAS=...
RELEASE_KEY_PASSWORD=...
```

Put these into `~/.gradle/gradle.properties` (never into the repository). Without them the
build produces `app-release-unsigned.apk`.

### Code quality: SonarQube Cloud

The project is analysed on [SonarQube Cloud](https://sonarcloud.io/project/overview?id=xXEddieXxx_TripleA-Mobile)
(organization `xxeddiexxx`, project key `xXEddieXxx_TripleA-Mobile`; free for the public GPL
repository). The Gradle plugin `org.sonarqube` in the root `build.gradle.kts` uploads an analysis
of all five modules (engine, protocol, online, online-client, app) and the server computes the findings. The bundled maps and images under
`assets/` are excluded.

```powershell
$env:JAVA_HOME = "C:\Users\<you>\AppData\Local\Programs\Android Studio\jbr"   # the scanner needs Java 17+
$env:SONAR_TOKEN = "<token>"
.\gradlew :engine:testClasses :protocol:testClasses :online:testClasses :online-client:testClasses :app:compileDebugKotlin sonar    # the sonar task itself does not compile
```

The token is a personal one from SonarQube Cloud (My Account, Security); keep it in the
`SONAR_TOKEN` environment variable, never in the repository or in Gradle files. Automatic
Analysis must be off for the project (Administration, Analysis Method), otherwise the server
refuses scanner uploads. Android Studio's SonarQube for IDE plugin is bound to the same project
in connected mode (`.idea/sonarlint.xml`), so the IDE shows the server's rules and issue states.

Locally the Claude Code Stop hook runs this analysis after every turn that edited code and blocks
until no unresolved issue sits on a line the working tree changes; the older findings in the
copied upstream engine are left alone until their lines are touched. A false positive is
resolved in SonarQube Cloud (Accept or False positive) rather than with `NOSONAR` comments.

## Releases

Official releases are built by `.github/workflows/release.yml`, started by hand: GitHub →
Actions → *Release* → *Run workflow* → enter the version (for example `0.2.0`). The workflow
refuses an existing version, runs the engine tests, builds `assembleRelease` signed with the
release key, tags the commit `v0.2.0` and publishes a GitHub release with generated notes and the
APK attached as `triplea-mobile-0.2.0.apk` and `triplea-mobile.apk`. The README links
`releases/latest/download/triplea-mobile.apk`, which GitHub resolves to the newest release.

`versionName` is the entered version and `versionCode` is derived from it (`0.2.0` → 200,
`1.2.3` → 10203), so every release has a higher code than the one before, as Android requires.
Local builds show `0.0.0-local`, dev builds `dev-<date>-<commit>`.

The signing key lives only in repository secrets: `RELEASE_KEYSTORE_B64` (the keystore,
base64), `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`. Create it once
and keep a backup outside the repository; Android only updates an installed app when the new APK
is signed with the same key:

```
keytool -genkeypair -v -keystore release.keystore -alias triplea-mobile -keyalg RSA \
  -keysize 4096 -validity 10000 -dname "CN=TripleA Mobile"
base64 -w0 release.keystore      # -> secret RELEASE_KEYSTORE_B64
```

Release and dev builds use different keys, so one does not install over the other.

Release builds run R8. `app/proguard-rules.pro` keeps the engine untouched and keeps the names and
serialized fields of every `Serializable` class (Guava included): a save game stores class names,
`SafeObjectInputStream` allows them by name, and a save must load in every build. After touching
the rules, check that a save made by the release build loads again and that a save made by a debug
build loads in the release build.

## Dev builds

Branches: `develop` has everything, including experimental work. `main` holds only the commits
picked for the next release (`git cherry-pick` from `develop`); the Release workflow is started on
`main`. The branch is not called `dev` because the rolling pre-release below owns the tag `dev`.

Every push to `develop` runs `.github/workflows/android.yml`: engine tests, debug APK, and a rolling
pre-release named **dev** with the APK attached twice: once with the date and commit in its name
(`triplea-mobile-dev-<date>-<commit>.apk`) and once as `triplea-mobile-dev.apk`, so the dev link
in the README always points at the newest build. The release page is
`https://github.com/xXEddieXxx/TripleA-Mobile/releases/tag/dev`. Android only updates an installed
app when the new APK is signed with the same key; the workflow header explains how to store a
fixed debug keystore as the secret `DEV_KEYSTORE_B64`. The workflow writes it to `dev.keystore`
in the project root, and `app/build.gradle.kts` signs debug builds with that file when it exists
(AGP ignores `~/.android/debug.keystore` on the runner). Copy the same file there locally and your
own debug builds install over the GitHub dev builds too.

## Security notes

- Network: only HTTPS, to the TripleA server (the map list from
  `prod.triplea-game.org/support/maps/listing`, as the desktop client loads it) and to GitHub
  (map archives and previews); cleartext traffic is refused by the
  network security config (and `usesCleartextTraffic="false"` in the manifest) and by the
  download code, also after redirects.
- Map archives are unpacked with path traversal checks and size/entry limits.
- Save games are Java serialized; they are read through `SafeObjectInputStream`, which only
  resolves engine, JDK and Guava classes, so a crafted save cannot instantiate arbitrary classes.
- Game XML is parsed with DTDs and external entities disabled.
- The app asks for no permissions beyond INTERNET, VIBRATE, POST_NOTIFICATIONS,
  RECEIVE_BOOT_COMPLETED (the forum's "your turn" check survives a restart) and
  ACCESS_NETWORK_STATE (JobScheduler refuses a job that waits for a network without it; on
  Android 16 a missing one crashed the app at start once signed in) and
  REQUEST_INSTALL_PACKAGES (in-app updates, below), and stores everything in its private app
  folder. Firebase Messaging and WorkManager merge in what they need for online play (WAKE_LOCK,
  FOREGROUND_SERVICE, the FCM receive permission).
- Online play (see "Online play"):
  - Cleartext `http://` and `ws://` to a local game server is allowed only in debug builds, through
    the `app/src/debug/` override of the network security config. The
    debug manifest also adds `ACCESS_LOCAL_NETWORK`: Android 17 blocks private addresses (the
    emulator's `10.0.2.2`, a LAN server) without it. Release builds have neither, and no Server URL
    setting: they always play on `DEFAULT_SERVER_URL`.
  - The push token (to deliver notifications) is stored on the server until logout, account deletion
    or until Firebase reports it invalid; the recipient is Google Firebase Cloud Messaging. No token
    exists before the user plays online (auto-init is off in the manifest).
  - Access and refresh tokens live in the private SharedPreferences file `online`
    (`PrefsTokenStore`), never in logs, and are cleared when the Server URL changes.
  - The app never uploads a save. It only downloads the server's saves, at most 64 MB compressed
    and 256 MB unzipped, and reads them through `SafeObjectInputStream`
    (`GameDataManager.loadGameUncompressed`).
- In-app updates (`update/AppUpdater`): at most once a day (switch in Settings, button on About)
  the app asks the GitHub API (`api.github.com/repos/xXEddieXxx/TripleA-Mobile/releases`,
  unauthenticated, nothing about the user is sent) for the newest build of its own channel:
  `releases/latest` (`triplea-mobile.apk`, version from the tag) for release builds,
  `releases/tags/dev` (the dated asset with the same checksum as `triplea-mobile-dev.apk`: its
  name is the version, and a later push does not replace it, so `android.yml` uses one date for
  the version and the file name) for `dev-…` builds, a dev build of a later day only (all dev builds share one
  versionCode); `0.0.0-local` builds never check. An asset without a SHA-256 `digest` is not
  offered. The APK is downloaded over HTTPS with the map download code, must match the asset's
  size and digest, and is handed to the system installer through the FileProvider
  (`cache/updates/`, one file per version, written as `.part` until checked, removed when the
  app is up to date). *What's new* lists the commit titles between the installed and the offered
  version from the compare API (`compare/v0.4.0...v0.4.2`, or the two dev commits), without
  merges and `ci`/`docs`/`chore`/... housekeeping; `feat:` shows as New, `fix:` as Fixed. Commit
  titles are therefore what players read. A failed check retries after an hour.
  Android installs it only when it is signed with the installed app's key.
- Beta build: `-PBETA=true` (with `-PAPP_VERSION=beta-<date>-<sha>`) turns the debug build into
  "TripleA Beta": package `org.triplea.mobile.beta` (`applicationIdSuffix`), launcher label via the
  manifest placeholder `appLabel`, so it installs next to the normal app with its own local data
  (saves, settings, login). `google-services.json` is applied only when it lists a client for the
  build's package, else the beta runs without push. The updater derives its channel from the version
  prefix (`dev-` -> `releases/tags/dev`, `beta-` -> `releases/tags/beta` with `triplea-mobile-beta.apk`,
  otherwise official); a channel never offers another channel's builds.
- Usage statistics (`stats/UsagePing`): at most once per local day, on app start, while the Settings
  switch *Send anonymous usage statistics* is on (default on), the app POSTs
  `{"platform":"android","appVersion":"<versionName>"}` to `https://play.triplea-mobile.de/stats/ping`
  (10 s timeouts, off the main thread). No identifier, account or device data is sent; the day is
  stored only after a 2xx answer, failures are silent and retried at the next start.
- Post pictures load over https only; the session cookie goes with forum-hosted pictures only.
  The Markdown preview escapes the player's text before it adds its own tags.
- Play by Forum: each forum's session cookie is stored encrypted (Android Keystore AES-GCM),
  never logged, sent only to the forum it belongs to (no redirects followed), and save games are only
  downloaded from the forum's own host and path. The password never passes through the app: the
  login is the forum's own page in a WebView.

## How a game runs

1. `SetupScreen` parses the chosen game XML and lets the user assign Human/AI per nation.
2. `LocalGameSession.create` builds the `ServerGame` with a `LocalNoOpMessenger` (no network) and
   starts the game loop on a background thread. The UI sees it only through the app interface
   `GameSession` (`LocalSession` wraps the `LocalGameSession`), so an online session can stand in.
3. When the engine reaches a human phase, `MobilePlayer` calls into `GameController`, which
   publishes a `UiRequest` and blocks the game thread until the UI completes it.
4. Every game data change bumps a version counter; `GameScreen` rebuilds the `MapSnapshot` and
   redraws the map.
5. The history replay works like the desktop's "Show History" mode: `HistoryView` clones the game
   data under the write lock (`GameDataUtils.cloneGameDataKeepSameHistory`) and winds the clone to
   the tapped event with `History.gotoNode`; the map, stats and territory panel are built from the
   clone while the game goes on. Unlike the desktop there is no `HistorySynchronizer`: the clone
   is dropped when the replay closes and made anew for an event it does not contain. "Back to
   game", the back key or a battle window (the game needs the player) end the mode.

## Online play (protocol and online modules)

Milestone 2 of `docs/superpowers/specs/2026-10-12-multiplayer-lobby-design.md`. The server runs
the game; a human seat on a phone is played through JSON messages (`protocol/`):

- The host gives every remote seat a `RemoteHumanUi` (`LocalGameSession.create` with a UI per
  nation, an overload taking a `Function<String, HumanPlayerUi>`). Each `HumanPlayerUi` question
  becomes an `Ask`, sent through a `HostLink`.
  - The answer (`Reply`) is checked against the game before the engine sees it: ids exist, chosen
    items were offered, amounts are not negative, the casualty count matches.
  - Beyond that the host checks: affordability counted in 64-bit (no int overflow), duplicate unit
    ids, casualty damage limits, tech payers (only the player and its `helpPayTechCost` allies) and
    repair (only own or allowed units).
  - A bad answer gets `Rejected` with a reason, and the question is asked again.
  - Tech answers follow the map's tech model as `TechnologyDelegate` reads it: a category of the
    player in WW2V3, exactly one available advance in the revised model (WW2V2 or Selectable Tech
    Roll), no target in the classic model; at least one roll. Amounts above `MAX_AMOUNT` (10,000)
    are rejected.
  - "Select fixed dice" (edit mode, and under Selectable Tech Roll which advances the hits
    discover) is never asked online; the host rolls those dice.
- The device keeps a read-only copy of the game, loaded from the host's save of the question's
  `version`. `OnlineClient` decodes the question against that copy and calls the same
  `HumanPlayerUi` that plays local games.
  - Units travel by UUID, territories and nations by name.
  - The save carries the move and place delegates' "moves made", so the device reads them
    locally.
  - To undo, the device UI throws `UndoRequest(index)` from `getMove`/`getPlacement`; that is
    sent as `Reply.Undo` and the question follows again. An undo the engine refuses comes back
    as `Rejected` with the engine's reason, so the host takes no new save for it.
  - "Which units can be placed here" is the only query to the host
    (`PlaceableQuery`/`PlaceableResult`).
- Battle, dice and step events go to every device as `GameEvent`s (`EventEncoder` on the host,
  `OnlineClient.event` on the device). Units the device's copy does not know are left out of an
  event. `GameEnded` carries `aborted` (v3) for every server abort; the app plays no victory sound then
  (`GameEventListener.gameAborted`), and `winners` (the winning nations, empty for no winner and for
  aborts). The game screen shows `ResultDialog`: Victory/Defeat for a player, "<nations> win" for a
  spectator, and, only when there are winners, every nation with player and outcome (seats from
  `GET /games/{id}`; local games "You"/"AI"); "Stay on map" keeps the board, replays show none. Local
  games report their winners from `MobileLaunchAction.promptGameStop` (the engine's end hook), which
  also gives them the game-over state and the Menu button for the first time.
- Messages are limited to 64 KB (`MAX_MESSAGE_CHARS`). The app's first message is `Hello` with
  `PROTOCOL_VERSION` and `ENGINE_BASE_TAG`; a mismatch is answered with `UpdateRequired`.
- **Changing a message:**
  1. Bump `PROTOCOL_VERSION`.
  2. Run `.\gradlew :protocol:test`; it fails and writes `protocol/build/golden/protocol-v<N>.json`.
  3. Read that file and copy it to `protocol/src/test/resources/golden/`.

  A golden file that was released is never edited.
- **No clocks** (no-clocks plan, 2026-12-08; replaces the clocks of milestone 3b): a game has no turn
  timers. `CreateGameRequest.timeControl` is only a pace preference (`TimeControlDto.type` `live`,
  `hours` or `daily`, null = "No preference"; the old `blitz`, `rapid` and `correspondence` of old
  games are shown as their own labels, `paceLabel` in `OnlineSetupScreen.kt`). The setup screen has a pace
  chip (a menu) and "More" with "Abandoned after 30 days" (`abandonAfterDays` 30 or 0, on by default) and
  "Spectators"; "AI takes over" and "Resign after missed turns" are gone, and Rated needs no pace. The
  cards show "Your turn · Live" (the pace when set), never a running time. A teammate (same team, not
  resigned) whose oldest open question waits 72 h or more (`GameInfoDto.waitingSince`, username to
  epoch ms) gets a "Take over <name>" entry in the game menu under Multiplayer (`takeOverNames` in `GameScreen.kt`) with a
  confirm dialog (`TakeOverDialog`): `ServerApi.takeOver` = `POST /games/{id}/take-over`, 403 not allowed or
  too early, 409 not running; the server moves all of the player's seats and counts them as resigned. The
  server sends no `Clock` any more and `/vacation` and `/back` are no-ops, so the app has no vacation, "I'm
  back", clock bar, header timer, clock-skew correction or countdown in the defender banner; `Social` ignores a `Clock`.
  The online game screen has a "Standing orders" sheet; its casualty order is Default, Cheapest first, Weakest
  first, Aircraft last or "My order" (`StandingOrdersDto.casualtyOrder`: the unit types of the player's nations,
  read from the game data, moved with arrows; #84). "Game settings" in the same menu shows the lobby settings and
  every rule of the running game read-only (`GameSettingsPage`, #85), and the "Dice" tab of Game info the dice
  per player as the desktop's "Show Dice Stats", counted from the history's dice rolls so every device and a
  loaded save agree (`DiceStats.kt`, #90, #98). Online the edit mode entry stands in the Multiplayer menu (#98):
  "Edit mode" on the player's own move in a game that allows it, else "Ask for edit mode" at any time, a request
  the other players answer like an offer to end the game (#118, see Edit mode). A running game whose map is not on
  the device offers the download when it is opened (`MissingMapDialog`, #99). "Confirm before ending a phase"
  decides for online games too (#108 took the separate online switch of #101 back); units left unplaced are
  asked about whatever it says. A game can end by agreement (#105, protocol v6): "Offer a draw" and "Ask to cancel
  the game" in the Multiplayer menu post an offer to the server (`ServerApi.offerEnd`), at any time, whoever is to
  move. The game's info carries the open offer (`GameInfoDto.endOffer`): the other players get a dialog in the game
  (`AnswerEndOfferDialog`; closed without an answer it comes back from the menu), a line in the games list and a push,
  and answer with `ServerApi.answerEndOffer`; the menu of the player who offered has "Take back your offer". When all
  have accepted, the server ends the game as a draw (finished without winners) or cancelled (aborted); one decline, a
  resignation or three days end the offer. The server tells every change with a `LobbyUpdate`: the game screen
  fetches its info again, and `Social` shows a notification for a new offer to answer (the server pushes only to
  players without a connection); `TurnCheckWorker` does the same every 15 minutes for a device without push, and
  both remember the offer shown in the worker's prefs (`newEndOffer`) and take the notification away once the
  offer is gone. Its tag is `battle:end:<gameId>`, the one the server's push has, apart from a battle question's. With no other player left the game ends at once, and the dialog says so. An app with a newer protocol than the server is refused, so the server is deployed
  first. Where a nation's turn opens
  with its end-turn step (Feudal Japan Warlords, the minor nations of Total World War) the button reads
  "Collect income", or "Continue" for a `NoPuEndTurnDelegate`, and asks nothing (#102). The battle window shows the last roll only (#91); with Low Luck its one
  die and the certain hits stand in a line of their own (`LowLuckLine`, #92).
  The Online screen keeps its last lists in the cache folder (`OnlineCache`, per server and user, deleted on
  logout) and shows them at once; without them a spinner stands in for the tabs' empty states until the server
  answered (#88). `ServerApi` reports an unreachable server as "No connection to the server…" with the socket
  error as the cause, and retries a failed name lookup once (#87). A game whose save did not arrive says the
  same, and "Could not load the game: …" names the server's reason or "this app cannot read the save" (#95).
  While the server waits for somebody else in the player's own phase (the defender's losses, a scramble, an
  offer, edit-mode consent), the map shows "Waiting for <user> to decide": the game info is fetched again after
  every change of the game, not only after a step (#89). The host also continues a battle that was under way
  when its engine was unloaded instead of asking for the battle again (`RemoteHumanUi.chooseBattle`), which
  kept the defender's open question from being dropped when several battles were pending.
  The server never says that it answered a question itself. A defender's window (the only question the
  server answers on its own) is closed by its `DefenderNoticeClosed`, which the game socket gets too: it closes
  the dialog if it is the open question (only that one: a reloaded game may close the notice and send the same
  question again); otherwise `Question.deadline` + 2 s on the device's time. (`GameConnection` still contains
  the former `Clock`-based expiry; no current server triggers it.)
  All server calls go through `OnlineApi.forUrl`, one `ServerApi` per process, because refresh tokens
  are single-use and two instances refreshing at once would log the user out.
- **Away and computer nations** (protocol v4): a player to move who closed the app shows as "away" in the Games
  list and as a chip in the game (`isAway`: live `Social.presence`, which the server now also sends for fellow
  players of running games, else `TurnInfoDto.away`). Online games offer the Hard AI again (#93; a server
  started with `HARD_AI_SEATS=false` refuses it with a 400 the app shows), and nations a map hides get the map's AI and no row in the setup, as offline.
- **Spectators** (milestone 3b, protocol v3): the Online screen's Lobby tab lists the running games
  of others it may see (public, password or a friend's friends-only game, no seat of theirs); those
  that allow spectators (`CreateGameRequest.allowSpectators`) can be watched, a password game after
  its password. "Watch" opens the game screen read-only:
  `GameController.startOnline(..., spectate = true)` builds an `OnlineSession` whose `GameConnection`
  sends `Watch(gameId)` after `Hello`, downloads `GET /games/{id}/save?spectate=true&version=<the
  announced one>` (so held events match the copy; the newest allowed once it is no longer kept) and drops every
  `Question`; the server sends it none, so `pending` stays empty. The server sends spectators each
  `GameVersion` and its events `spectator_delay_versions` (3) saves late, and the final state at once
  when the game ends. `WatchRefused` closes the connection. The chat sheet is the game's chat
  (`game:<id>`: the server counts the users watching right now as its members, #111; the separate
  `spectate:<id>` is what older apps use; after a reconnect of the game connection the screen loads
  the history again, as the server sent the spectator nothing meanwhile), and the header, "Players" and "Game settings" read
  `GET /games/{id}`, which gives a spectator the game as their lobby lists it (so `OnlineScreen.open`
  refuses a game without a seat of the user unless it is opened to watch). Standing orders and
  take-over are hidden. In the lobby a running game whose turn started 48 h ago or more says
  "No move for 3d" instead of "Running" (`GameInfoDto.turnSince`).
- **Turn notifications** (milestone 3b): `TurnCheckWorker` (WorkManager) polls `GET /me/turns`
  (`TurnDto`: the open questions for the user's seats) every 15 minutes on a network, while logged
  in (enqueued and cancelled by the Online screen). It notifies once per new waiting question
  (`turn-check` prefs: game to question id), skips the game open on the screen, and remembers nothing
  while notifications are off. Since milestone 3c `TurnsDto.unreadDirect` > 0 also fetches the
  friends list and shows "New message from <name>" per friend whose unread count is higher than the
  count saved by the last check (prefs key `dm:<name>`, updated per friend on every check; kept when the
  friends list fails). Reading the friend's chat in the app (`Social.markRead`) resets the saved count
  to 0 once the server accepted the read, so the next message after reading notifies again; a check
  running at the same time does not write that friend's old count back. A chat read on another device
  resets the count only once a check sees 0 unread for that friend; a new message before that notifies
  only when the count exceeds the saved one. `POST_NOTIFICATIONS` is asked on the Online screen.
- **Push and defender notices** (sub-project 4): `push/` holds `PushPlatform` and
  `TripleAMessagingService` (Firebase Messaging, in every build). The google-services plugin is applied only when
  `app/google-services.json` exists (gitignored) and lists the build's package, so without it the app builds and runs
  without push. The beta and release workflows write the file from the secret `GOOGLE_SERVICES_JSON_B64` (one file with
  both packages, `org.triplea.mobile` and `org.triplea.mobile.beta`) and warn when it is missing;
  Firebase auto-init stays off until the first registration. The app sends `PUT /me/devices` on every
  login or Online visit and on a new token, and `DELETE /me/devices/{token}` on logout (the server's
  `devices` table keeps the newest 10 tokens per account; the server sends only with `FCM_CREDENTIALS`,
  the path of the Firebase service-account key). Notification channels: `turns` ("Your turn") and
  `battle` ("Battle decisions", high importance), `lobby` (quiet) and `invites` ("Invitations", high
  importance). An invitation (the creator gives a friend a seat: `SeatDto.invited` until that friend's
  Ready) is pushed as `lobby_invite`, shown by `Social` when its `LobbyUpdate` arrives over an open
  socket, or found by `TurnCheckWorker`; `TurnCheckWorker.newInvitation` keeps the last two from showing
  it twice. The Games tab lists it on top with Decline (leaves the seat). In front with the social socket open no notification
  is shown. A tap opens the game through `MainActivity.EXTRA_GAME_ID`, `NavArgs.pendingGame` and
  `OnlineScreen.open(id)`; with a live local game running it first asks "Leave this game to decide?"
  (nothing is quit before the answer). From another online game the game screen leaves first and the new
  session replaces `GameController.session` before its first copy is there: `GameScreen` shows an
  `OnlineSession` only once it is `loaded` (#109). A game that has opened takes its turn, battle and end-offer notifications
  away, so none is left that would open the game already on the screen. Notifications of the same game on different channels do not
  replace each other (`Notifications.show` tags them `<channel>:<tag>`).
  The server's defender window depends on the pace: hours and daily 12 h, live and no pace 5 min / 30 min
  (online / offline; online = at least one WebSocket). The battle push goes out in every game type; it names
  the territory where the question has one (casualties: the battle's, `Ask.Casualties.territory`, null
  for AA fire during a move; kamikaze: when all targets lie in one territory).
  **Leaving the app:** `MainActivity.onStop` calls `Social.background()`; 5 s later (before Android's
  freezer, about 10 s, would hold the timer) the social socket closes and the open game's
  `GameConnection.pause()` closes its socket without reconnecting or reporting RECONNECTING (its open
  question is cancelled; a game start that runs meanwhile pauses too and waits for the return, up to its
  60 s, then fails with "The server did not send the game"). The server then counts the player offline:
  "Your turn" and battle decisions arrive by push, with the offline window. `onStart`
  (`Social.foreground()`) reconnects both (the game screen shows "Connecting..."); the server re-sends
  the open question, notices and clocks, the Online lists reload and every chat loaded since login
  loads its newest page again (lobby updates and chat sent meanwhile were missed). A notice that
  came as a push while the sockets were closed rings once more in the app when the reconnect re-sends
  it (a missed alert would be worse); one that arrived before the pause rang as the push only. Both connections pause in place (`pause()`/`resume()`, no new connection per return):
  nothing is interrupted, so a token refresh in flight still stores the rotated refresh token, and a
  drop or open of a socket the pause gave up is ignored. The delay counts
  uptime, which stops while the phone sleeps; the server's ping timeout closes the sockets then. A turn
  left for more than 5 s asks its open question again on return: a dialog's unsent choices (a purchase
  being put together) are lost. `DefenderNotice` and
  `DefenderNoticeClosed` arrive on the social socket and fill `Social.notices` (deduplicated by game
  and question; the server re-sends open notices on connect). `DefenderBanner` sits above `NavHost`
  ("1 of n", hidden in that same game; sound and vibration only in front);
  "Decide now" sets `NavArgs.pendingGame`. The Account screen has the switch "Battle decisions by
  e-mail" (disabled without a confirmed address; the server mails after 1 h for hours and daily games,
  10 min otherwise). Local test: with `DEV_MODE=true` the server has `POST /admin/defender-notice`
  `{"gameId": ...}`, which opens a notice for the game's open question.
- **Standing orders** (milestone 3b, protocol v3): out-of-turn questions (the seat is not the current
  step's player) follow the player's defender mode (`live`, `hybrid` with the window of the game's
  time control (see above), `standing`) and their standing orders (`StandingOrdersDto`,
  `DefenderModeRequest`; REST `GET`/`PUT /games/{id}/orders`, `PUT /games/{id}/defender-mode`). The
  server's answers go through `RemoteHumanUi` like any other. Details in the server README.
  Lobby option "Automatic casualties" (`autoCasualties` in `CreateGameRequest`, `UpdateGameRequest`,
  `GameInfoDto`; default on, #47): the server answers every out-of-turn casualty choice at once by the
  player's casualty order, or cheapest first, whatever the defender mode. The game settings' "More options" dialog shows it
  as a switch (read-only for everyone but the creator in the lobby, like its other switches).
  Pushes: "Your turn" (kind `turn`) for the first question of a turn while offline; every other question
  push has kind `decision` (battle channel) and its reason as title ("Choose casualties in X", "Retreat
  from X?", "Pick a rocket target", ... `decisionTitle` on the server): defender questions with a notice,
  and later questions of the own turn while offline. A question answered before its push goes out sends
  none. The tap opens the game, which shows the open question (re-sent on connect).
- Copying the game for a device takes its write lock. Events are therefore not synced while the
  engine emits them (the game thread may hold the read lock then). `OnlineGameTest` syncs at every
  question under a timeout.
- The game server lives in `../triplea-mobile-server` (its README has the run steps). It compiles
  `protocol/`, `online/` and six `org.triplea.mobile` files against the desktop engine at tag
  `2026-10.16.15815` instead of the mobile engine fork; `MobileDisplay.unitsMoved` therefore has no
  `@Override`. Its WebSocket frame limit (`maxFrameSize` = 64 KB) refuses oversized frames before
  they are buffered, which closes the earlier "64 KB check after buffering" gap.
- **App versions**: the release and the beta app use the same server. It accepts the protocol versions
  `MIN_PROTOCOL_VERSION..PROTOCOL_VERSION` (`Hello.isCompatible`) with the same `ENGINE_BASE_TAG`; everybody else gets
  "Please update the app". Additions to the messages bump only `PROTOCOL_VERSION`; raising the minimum or changing the
  engine tag locks out every installed app of both channels until it is updated, so publish both apps then. A newer app
  than the server is refused too: deploy the server first, then push `multiplayer-beta` or start a release.
- **In the app** (milestone 2c): Home > Multiplayer
  has an "Online (Beta)" card next to Play by Forum (`MultiplayerScreen`). The app plays on `https://play.triplea-mobile.de` (`DEFAULT_SERVER_URL`) and shows no
  address. In debug builds another server is set in a hidden Developer section of Settings, unlocked by seven taps on
  the version in About: "Default server" off, then the URL (`http://10.0.2.2:8080` reaches a local
  server from the emulator). The Online screen logs in or registers (registering needs the "I am 16 or
  older" checkbox; the server refuses `ageConfirmed = false`). On Android 17 it asks for
  `ACCESS_LOCAL_NETWORK` first. Its menu has "Log out" (also ends the login on
  the server, `POST /auth/logout`), "Account" and "Privacy policy".
  Account, privacy and password reset (milestone 3c):
  - The app asks `GET /server/features`; with `email: true` the register form shows an optional
    e-mail field and "Forgot password?" appears under the password. Registering also needs the
    checkbox that accepts the terms of use and the rules and links the privacy policy. After registering with
    an e-mail the Account screen opens, where "I have a code" takes the mailed code.
  - **Account** (`AccountScreen`): username and confirmed e-mail (`GET /account`); add or change
    the e-mail (new address and the current password, "Send code", then the 6-digit code; the
    server refuses a wrong password with 403, so a stolen token alone cannot move the reset mails;
    the address is stored only once confirmed);
    change password (`POST /account/password`: the server revokes every token, also on this
    device, and answers with a new pair, which the app stores; open sockets close and reconnect);
    "Delete account" (moved here from the menu; password confirmation, a wrong one is refused
    with 403 and changes nothing).
  - **Forgot password** (`ForgotPasswordScreen`, two steps): username or e-mail, then the code and
    a new password; success logs in (`POST /auth/reset` revokes every older token).
  - **Legal texts** (`LegalScreen`): `assets/terms.md`, the terms of use, and `assets/privacy.md`, a copy of
    the server's `PRIVACY.md` (short, plain English), drawn by a small line-based renderer
    (headings, quotes, lists, paragraphs). The server file is the source: change both together
    (`cmp` must find them equal). Reached from the register checkbox, the footer of the Online screen
    and About; the policy also from the menu. Written without a lawyer.

  Three tabs (milestone 3a):
  - **Games:** the player's games and "New online game". A running game opens on tap ("Your
    turn"), a finished one shows its winners, an aborted one its reason (`GameInfoDto.error`). A
    lobby game (every new game starts in status `lobby`) opens the setup screen.
  - **Lobby:** games with their name (`GameInfoDto.title`, set by the creator with the setup's "Name the game"
    chip; else the scenario) and their players, creator first; my own lobby games too ("Open"), my running
    ones only in Games. A swipe down reloads the lists and checks the turns (`PullToRefreshBox`). Sections: Open games ("Join" takes the first free
    seat at once and opens the setup; a tap on the card only opens it), Full · waiting for ready ("View") and
    Running ("Watch"; greyed out with "No spectators" when the game allows none), picked by one row on top:
    the search (game, map and creator) and a Filter button with the number of active filters, whose sheet holds
    the chips Open / Full / Running, pace and "Hide password games" (`LobbyFilter`, kept in `OnlineScreen`
    across tab switches). An empty list offers "Reset filters" or "New game". Password games (visibility
    `password`) show a lock; Join, Take seat and Watch ask for the password once per process (`GamePasswordDialog`,
    `ServerApi.unlock`, `POST /games/{id}/unlock`, remembered in `unlockedGames`); the creator sets it
    with the visibility chip. The small + at the bottom right offers "New game" and "Join with code"; the latter takes the
    code (or the `<game id>:<code>` invite the copy button shares), looks the game up
    (`ServerApi.gameByCode`, `GET /games/by-code/{code}`) and offers its open seats, then opens the setup
    screen; the lobby chat underneath.
  - **Friends** (redesigned in milestone 3c): cards in sections Requests (Accept / ✕), Online and
    Offline, then Blocked ("Unblock"). Each friend card has an avatar initial with a status dot
    (green online, amber in a running game, grey offline), a status line (`activity`, "online" or
    "last seen …"), the unread badge, a chat button and a ⋮ menu (Remove friend, Block, Report; Remove and Block ask first). A
    floating "Add friend" button asks for the username.
  - **Look of the online screens** (`OnlineComponents.kt`): kept plain, few small icons. The games
    list has the sections Your turn (least time first), Waiting, Setting up and Finished (folded);
    each game is one row (`GameRow`): map thumbnail, name, one status line ("Your turn · 2h left",
    "bob to move · for 5 d", "1 free · Public", "2/3 ready", "Won") and the map and round, with a
    labelled button on the right in the lobby ("Join", "Watch"). Who holds which nation shows in the
    setup screen and the game. Finished games colour the outcome: "Won" green with a trophy, "Lost" in
    the error colour. Tabs are text with count badges (my turns; friend requests plus unread
    messages); Refresh sits in the account menu, as pushes keep the lists current. Chat messages are
    bubbles, profile stats are tiles, and explanations moved behind (i) buttons (`InfoButton`);
    destructive consequences stay visible.
  - **Private chat** (`DirectChatScreen`, route `chat/{username}`, milestone 3c): `ChatPanel` on the
    friend's `dm:<a>:<b>` channel (`FriendDto.channel`). While the screen is resumed it marks the
    newest message read (`POST /chat/{channel}/read`). `Social.unread` holds the counts per channel:
    the friends list's `unread`, plus live `dm:` messages from others since.
  - **Setup screen** (`OnlineSetupScreen`, route `onlineSetup?game=<id>`, milestone 3c): "New online
    game" first picks an installed game (the single player chooser; the nations come from parsing
    its XML on the device) and creates it with defaults (first nation me, the others free
    seats, so the game shows in the lobby; visibility Friends), then everything is edited live. A map card (preview, nations, "Change
    map" while nobody else holds a seat: a new game with the same options replaces the old one,
    as there is no server call to change the map; so the game id changes, an invite code shared
    for a link game no longer works and the old game's chat is not carried over), chips for visibility, pace and "More" (automatic casualties, abandoned after 30 days,
    spectators; read-only for joiners), the nation rows of `SetupScreen` (`NationRow`,
    `PickerButton`), Ready / Leave / Delete and a chat bar for `game:<id>` (last message, a count
    of messages that came since the screen opened, unfolds in place). The creator's dropdown: own
    name, Free, "Invite friend…" (accepted friends), the AIs, Does nothing (`PUT
    /games/{id}/seats/{nation}`, one seat, so a join that happened meanwhile is kept; a whole faction, the
    nations' alliances of the installed game, goes through `PUT /games/{id}/seats`, all or none); options go through `PATCH /games/{id}`. Others take a free seat ("Take
    seat"), give their own back ("Free") and toggle Ready. The creator's Ready is "Start game": disabled as "Waiting for
    players" until every other human seat is held and ready (server 409 "Waiting for the other players"); the server pushes
    `lobby_join` / `lobby_ready` to the creator and `game_start` to the others, and a tap opens the lobby setup (status
    `lobby`) or the game (`OnlineScreen.open`). Ready also needs the map installed on this
    device (the game is played with the local map files, so a start without them left the player
    stuck on "map not installed"): the map banner then shows "Download map" for a map of the download list, which
    downloads it in place with its progress ("Downloading 42%", `MapDownloadManager`, #45; the screen refreshes when it
    finishes), or "Not installed · Get map" (opens the map browser) for one that is not in the list; the installed maps
    are read again on resume. The listing's `Quality` tag (`MapEntry.quality`: Excellent, Good, Experimental,
    Unplayable) stands on each row of the map browser with a filter chip per value; a map marked Unplayable shows
    only with its chip or when it is on the device, and is not offered for a new online game (#107). A tap on the map card opens the single player game details (Notes / Rules / Units) of the
    installed map (#44). The "Rules" chip (#43) opens the game's editable properties: the creator edits them in the
    lobby (sent as `options`, only the values that differ from the game's defaults; Apply waits for the map), everyone
    else sees them read-only. "More" holds "Automatic casualties" (#47, on by default), "Abandoned after 30 days" and
    "Spectators". The creator's own seat is not ready by itself; their Ready is "Start game" (#46). In a running game
    the game menu's Multiplayer has "Players" (every nation with its player, online dot, AI, resigned, waiting since) and the status
    line shows "Nation · player" (#50). The Online screen's top bar shows the active players (seen within the last hour)
    with a count; a tap opens the list with "Add friend" and "Profile" (#52, `GET /players/active`). Every picture of a
    user is `UserIcon`: where the server sent only the name (chat, seats, the account screen) the icon comes from `UserIcons`,
    which asks `GET /players/icons` for the names on screen in one request and keeps the answers for 5 minutes; a server
    without the route leaves the initial (#82). While `mapReady` is false it shows "Map
    is loading on the server…" and Ready is disabled (the server answers 409); an aborted game
    shows its `error`. The screen reloads on every `LobbyUpdate` and on resume (the start arrives as a
    running game's `LobbyUpdate` and replaces the shown game directly); seat holders of a
    lobby game also poll every 10 s while the screen is resumed (a dropped social socket must not
    make them miss the start; taking a seat starts the poll, losing the last one stops it); once the game is `running`, every seat holder on
    the screen calls `GameController.startOnline` and switches into the game (back from the game
    goes to the Online lists). Ruling: the chat unfolds in the screen instead of a bottom sheet,
    whose window got no keyboard insets on the emulator (the keyboard hid the text field).
  - The game screen of an online game has a chat button: a bottom sheet with the `game:<id>` chat
    and quick messages (Good luck, Well played, Thanks, One moment).
  - Long-pressing someone else's chat message offers "Block user" (their messages disappear at
    once; the server stops sending new ones and leaves them out of history) and "Report" (a
    reason of up to 1000 characters, with the message id).
  - `SocialConnection` (`online-client`) is a second WebSocket next to the game's
    `GameConnection`, open while the Online screen or an online game is shown (`Social` in
    `app/.../online/` starts it when logged in and stops it on log out and when the Online screen
    is left with Back). The server sends every message to all of a user's sockets, so each socket
    ignores the other's messages; the social one hands `ChatMessage`, `ChatError`, `Presence`,
    `LobbyUpdate`, `FriendsChanged`, `DefenderNotice` and `DefenderNoticeClosed` to `Social`,
    whose `StateFlow`s the screens collect (and calls `onConnected` before each Hello). Every `LobbyUpdate`
    changes the Online screen's lists in place (`Social.gameUpdates`, `LobbyLists`: what the next GET /games and
    GET /lobby would show, so no request per change); `FriendsChanged`, a (re)connect of the social socket and a
    return from the background reload them (300 ms debounce), since updates sent while it was down are lost. The
    setup screen applies its own game's updates; a deleted one is loaded once more. An open game takes its own as its seat info (also fetched 3 s after a new step, which catches take-overs and `waitingSince`); chat is merged by id and sorted (ids may arrive out of order), at most 200 per
    channel. Ruling: a second socket instead of splitting `GameConnection` keeps its 2c behaviour
    untouched; cost: two connections per device during a game.
  - `OnlineSession` (`app/.../online/`) is the online `GameSession`. It owns the `GameConnection`;
    its game data is the connection's copy, and its map images come from the installed map
    ("The map X is not installed on this device" otherwise).
  - `currentDelegate` returns a reflection proxy: `getMovesMade` reads the
    copy's current delegate, `undoMove` fails the open request with `UndoRequest` (which
    `GameController.ask` rethrows to the engine side), `getPlaceableUnits` asks the server.
    Any other delegate method throws `UnsupportedOperationException`.
  - Undo works one move per question: a second undo before the server's next question gets
    "Undo already sent", and "Undo all" is hidden online.
  - `GameController.startOnline` waits up to 60 s for the first copy. A drop, a closed connection
    ("please log in again"), `UpdateRequired`, a save that does not load or a missing map before
    that fails the start with the reason on the Online screen. Afterwards a drop cancels the open
    question, shows a "Reconnecting" banner and holds new questions until the connection is back;
    the server then sends the question again. A link that died without an error (the answer goes
    nowhere) is only found by the WebSocket ping: the game socket pings every 10 s
    (`GAME_PING_SECONDS`, the social socket every 20 s), so that takes 10 to 20 s (a shorter ping would drop links that only stall), and meanwhile the
    player's own step without a question says "Waiting for the server…" after 3 s (#110; only while
    `GameInfoDto.turn` names this player and not the AI). An answer
    lost that way is not sent again: the server re-sends its question and the player answers once more.
  - The per-round autosave is off online (the server keeps the game); "Save" still writes the
    copy to a local file.
  - A local server must be reachable from the device: `10.0.2.2` on the emulator, the PC's
    LAN address on a phone (with the server's port open in the firewall). The manual two-device
    check is `docs/online-test-checklist.md`.
- **Milestone 3d** (profiles, history, AI limits; spec
  `docs/superpowers/specs/2026-10-13-profiles-history-ai-limits-design.md`, protocol v3 extended):
  - **Turn in the lists:** `GameInfoDto.turn` (nation, username, ai) for running games. The status line
    of a card (`gameStatus` in `OnlineScreen.kt`) reads "Your turn · Live", "bob to move" or "AI to move",
    with the pace when set; no running time, and the game header has none either (the former
    `turnRemainingMs`, `turnDeadline` and `Clock` timers were removed with the clocks, see above).
  - **Turn push:** when the turn passes to another nation the server sends `LobbyUpdate` (the full
    `GameInfoDto`) to the seat holders, and the spectators' view to those who may watch (also for the
    start: only seat holders get a running game live). `Social` hands
    a running game's `LobbyUpdate` to `gameUpdates`; the Online screen replaces that card in both lists
    (also in the result of a reload that was in flight), and the setup screen takes it as the start. No
    REST list reload per turn. A game in neither list waits for the next reload. When a game ends (finished or aborted) the same `LobbyUpdate` goes out
    once more; it is no longer running, so `Social` bumps `lobbyVersion` and the lists reload.
  - **Final round:** the server stores the round of every turn start (V13), so finished and aborted
    cards show "Round N" again; a game that never reached its first turn shows none.
  - **Two-human rule:** Ready is refused (409 "At least 2 human players needed – play against the AI
    offline") while fewer than 2 distinct humans hold or may take seats (HUMAN holders plus OPEN seats).
    The setup screen counts the same way, shows the hint and disables Ready; running games are not
    affected.
  - **Teams, giving up and games against the AI:** at the start the server stores each seat's team (its
    alliance, `SeatDto.team`) and marks the game `vsAi` when all humans share one team. A player leaves by
    "Give up" in the game menu under Multiplayer (`POST /games/{id}/resign`, `ResignDialog` in `OnlinePanels.kt` says what
    happens to the team first), by being abandoned (30 days with an open question, if the option is on), by a teammate's take-over,
    or by deleting the account; the AI then plays their nations for good. No game
    goes on with AI players only: once one team has players left it wins, once none is left the game
    ends without a winner. Games against the AI count in `ProfileDto.aiStats` ("Versus AI" on the
    profile) and not in the win rate ("Versus players"), so wins against the AI cannot be farmed.
  - **Rated games and Elo:** `CreateGameRequest` and `UpdateGameRequest` carry `rated`. The setup screen
    has a "Rated"/"Unrated" chip next to the pace; it needs no pace. Ready is refused (409)
    without human players on two sides or with a player on two sides. Rules in brief: start 1200, K 40
    for the first 20 rated games then 20, team average, pairwise matches divided by the number of
    opponent teams, resigned counts 0, no winner (draw) ½, floor 100; a game is not rated when aborted
    or when `round < 2` at the end; the creator cannot abort a rated running game from round 2 on
    (`POST /games/{id}/abort` answers 409, resign instead). The server computes it in the transaction that finishes the game
    (details in the server README, "Rated games"). Lists show "Rated · " before the status line
    (`GameRow`; `GameCard` colours by the plain status). The profile has a Rating tile first in "Versus
    players" ("provisional" under 20 rated games) and "+12"/"−8" after a recent game's result
    (`ratingChange`). The result dialog shows the change after each row's outcome, draws included (from
    `GET /games/{id}` on `GameEnded`). "Top players" in the Online account menu opens route
    `leaderboard` (`LeaderboardScreen`, `GET /leaderboard`: top 50 with at least 5 rated games).
  - **Profiles** (`ProfileScreen.kt`, route `profile/{username}`; `GET /users/{u}/profile`,
    `PUT /account/profile`): an icon, a status (trimmed, no control or format characters, at most 60
    code points) and stats from finished games (played, won, lost, draws, resigned, abandoned, win rate,
    most played map and nation) plus the 10 most recent games. Icons are ids from an allow-list:
    `app/src/main/assets/profile-icons.txt` is a copy of the server's file and must stay byte-identical
    (`cmp`), as with the privacy policy. Ids: `emblem:default` (the initial), `flag:<Nation>`,
    `unit:<unit>` (neutral) and `unit:<Nation>/<unit>`, the ten classic units of the eight nations the
    engine has unit images for; the editor groups them by nation under its flag and marks locked ones.
    `ProfileDto` also carries `achievements`, `winsByNation` and `maps`. Opened from the Online
    menu, friend cards, the setup seat picker and the chat long-press dialog.
  - **Achievements and unlockable icons:** the catalog (`Achievements.catalog`: 10 general badges and three per scenario of `Achievements.SCENARIOS`, 70 in all) and the icon
    tiers (`IconUnlocks`) live in `protocol/…/Achievements.kt`, shared by app and server. Tiers: the
    `unit:<Nation>/<unit>` icons of the 8 nations unlock for all nations at once by games played against
    other players, the profile's `stats.played` (armour, fighter, transport 1 game; bomber, destroyer,
    submarine 5; battleship, carrier 10; vs-AI games do not count); infantry, artillery,
    flags, neutral units and the emblem are free. The server awards badges at every finish and on the
    own profile load (catch-up; migration V19 caught up every existing player once); badges are permanent. Map badges (`map_win:<key>`, `map_wins10:<key>`, `map_master:<key>`) exist for 20 fixed scenarios, matched by the game XML's name normalised like the engine's `normalizeName` (`Scenario.key`); a win is a won, non-resigned seat (vs AI counts), counted once per game; Map Master needs a win with every nation of the scenario's fixed catalog list (`Scenario.nations`: the XML's non-optional players without `GameSetup`/`MinorClans`; a map author changing the nations means updating the list). `ProfileDto.maps` carries per played scenario the wins and the catalog nations won with. Migration V20 deleted the former Nation Master badges and caught up map badges without a game. Icons are not stored: they are derived from
    `ProfileDto.stats.played`, and `PUT /account/profile` refuses a locked icon other than the current
    one (grandfathering: an icon the user already has stays theirs). App: an "Achievements (n / 10)"
    section after the stats (`AchievementsSection`; a tap shows the date or the requirement in a
    snackbar), then a collapsed "Maps · n / 60" row (`MapsSection`): expanded, one card per scenario (preview, wins, the three badge tiles, the catalog nations' flags in colour when won with; a nation without an engine flag shows its name), played ones first, unplayed ones greyed "Not played yet" with all flags greyed. In the icon editor, locked icons are greyed with a lock mark, a tap shows "Locked: …", and a
    hint per nation names the next tier. The editor fails open: against an older server without
    `winsByNation` (null) nothing is marked locked. The result dialog shows "Achievement unlocked: …"
    and "New icon: …" lines from `GameInfoDto.unlocks` for that single game only (`units:<unit>` reads
    "New icon: armour of every nation"); ids the app does not know are skipped.
  - **Replay:** `GET /games/{id}/replay` returns a finished or aborted game's final save to participants
    and to whoever the game's visibility would have let see it. "Replay" on a profile's recent game opens
    a read-only `ReplaySession` in the history view. A daily job deletes final saves 365 days after the
    end; stats and game rows stay.
  - **AI queue and timeout:** every AI step takes one of `AI_MAX_PARALLEL` permits (default: CPU cores;
    below 1 refuses to start), and the AI move pause grows with the queue. An AI turn longer than
    `AI_TURN_TIMEOUT_S` (300 s) stops the game and resumes it from the last save with that nation as Fast
    AI until its next turn; a timed-out Fast AI aborts the game.
  - **Hard AI is serialised JVM-wide:** `ProAi` keeps one static battle calculator per JVM, so Hard AI
    steps of all games take one lock (released while a human is asked). The calculator is re-prepared
    with the game's data whenever the lock passes to another game. A Hard AI holding the lock longer than
    the timeout plus 60 s is logged and its game aborted; a thread that ignores the stop keeps the lock
    until a restart.
  - **Unload and reload:** at most `MAX_LOADED_GAMES` (40) engines; games idle `IDLE_UNLOAD_MIN` (30 min)
    are unloaded, keeping their save and the open question, and reload on hello (all whose question is
    unknown, at most 3 parked ones per hello),
    an answer, a take-over or abandonment (over the limit if it must) or a placeable query. Creating or starting a
    game with nothing to unload answers 503 "Server busy".
  - **Crash resume:** an unexpected game-thread crash resumes from the last save, up to 3 times in 10
    min, then aborts the game with the error.
  - **`GET /admin/status`** (open with `DEV_MODE`, else only with `X-Admin-Token`): loaded games, AI
    permits, queue, running and slowest AI turns, timeouts, heap and the Hard AI lock holder.
  - **Also:** `FriendsChanged` reloads the friends list on both devices; B1 (the reconnect chip drawn above the battle window), B3 (unread badge on the in-game chat), B2 (the
    host answers `ConfirmCasualties` itself), online wording of the quit dialog.
- Known gap: messages the engine addresses to some players (`reportMessageToPlayers`) reach every
  device, because `GameEventListener.message` has no recipients. The server (2b) decides recipients
  in its own display and may need a recipients field in the protocol.

## Edit mode

Edit mode lets a player correct a game by hand, like the desktop "Edit Mode" tools: add and
remove units, change a territory's owner, unit damage, PUs and other resources, technologies and
political relationships. It also lets the player move own units freely, without movement limits.

- The engine's edit delegate is unchanged. `EditHelper` (`app/.../game/`) turns every change into
  `EditDto`s and hands them to the session: a local game applies them with `Edits.apply`
  (`online/.../Edits.kt`), an online game sends them to the server, which applies them with the
  same function. The tool strip and dialogs live in `EditTools.kt`. A change takes the engine
  lock, so the dialogs run them off the main thread and show the engine's refusal text, if any.
- It is offered only at a phase-level human request (the map is free), and the engine switches it
  off for AI turns.
- In edit mode the engine's casualty questions kill nothing by default (desktop shows a free
  chooser), so ending combat move and the battle list first ask to turn edit mode off (a lone
  battle is fought without the list, `fightBattleIfOnlyOne`). Casualty questions still asked in
  edit mode (AA fire, a hotseat defender) accept any losses from none up to every listed unit.
  Without that guard a battle against an AI never ends: on maps with "Transport Casualties
  Restricted" the engine asks the AI for 0 casualties and stops at its 10,000 round error.
- If the game loop ends with an engine error, `LocalGameSession` reports it through
  `GameEventListener.message` ("Game stopped"), so the app shows a dialog instead of a game that
  looks frozen.
- Play by Forum: as on desktop, edits are written to the history as "EDIT: ..." and so to the
  posted turn summary; the turn review shows a note when the summary has such lines. Unlike
  desktop, `GameController.waitForEndTurn` turns edit mode off before the turn summary, so the
  next player does not open the posted save in edit mode. A watched save (`watching`) never shows
  edit mode.
- Relationship changes in the politics dialog are not checked against the map's rules (as on
  the desktop).
- Online games (#86, protocol v5): the player answers their open move or placement question with
  `Reply.EditMode` or `Reply.Edit` instead of a move (`EditRequest`, sent like an undo); the host
  (`RemoteHumanUi.phase`) applies it and asks the question again, so every device gets the result
  with the next save. Limits and rules:
  - Only while the player's own move or placement question is open; purchase, politics and the
    turn end carry no edits online.
  - The game must allow edit mode (`GameInfoDto.editAutoAccept`): by the lobby option "Edit mode without
    asking" (default off, never in a rated game), or because its players agreed to it (#118, protocol v7).
    They agree once per game with a stored request, like the offers to end a game (#105) and next to them:
    "Ask for edit mode" in the Multiplayer menu posts it at any time (`ServerApi.offerEdit`), the game's info
    carries it (`GameInfoDto.editOffer`, an `EndOfferDto` with `edit`), and the other players, also one the AI
    stands in for while away, get the same dialog, games list line and notification (tag `edit:<gameId>`) and
    answer with `ServerApi.answerEndOffer(edit = true)`. The game goes on meanwhile. Once all have accepted the
    game allows edit mode for good, also a rated one, and the menu shows "Edit mode" on the player's own move;
    one decline, a seat that changes hands or three days end the request. The agreement is told once: by a notice
    in the open game to every player, else to the asking player by a notification (`TurnCheckWorker.tellOffers`
    remembers the own request under `asked:<gameId>`, the open game brings that memory up to date; the server
    pushes only without a connection). A request that
    ended otherwise just disappears, like a declined offer to end the game. A player alone in the game gets it at
    once, except in a rated game. Before #118 the engine asked the other players like a political offer out of
    turn, once per phase, while the game waited: standing orders or a missed window declined it and an away
    player refused it. `HostLink.editConsent` only says whether the game allows it now; for an app older than
    v7, which still asks by switching edit mode on, the server stores the request and tells the player so.
  - The host switches edit mode off when the phase ends: battles in edit mode kill nothing, and
    the next player did not ask for it. The app therefore shows no edit-mode battle warnings online.
    A game the server resumes from a save taken in edit mode (restart, unload) goes on in it for
    the same player and phase, so the phones' copy stays right; when an AI plays that phase now
    (a seat changed hands) it starts with edit mode off. Edit mode found on in a phase nobody
    accepted it for is switched off before the question is asked.
  - Names and ids come from a device: `Edits` checks them, caps new units (1,000 a step, 20,000 on
    the map) and resources, refuses the engine's internal relations,
    and a refusal reaches the player as an engine error.
  - Spectators and replays have no edit tools.

## Known gaps

- Technology, repairs, scramble, kamikaze suicide attacks and the random start's "pick territory
  and units" question have dialogs (`RuleDialogs.kt`), but no allied help paying for tech rolls
  (`whoPaysHowMuch` is always empty) and no fuel check before scrambling; the engine rejects a
  scramble the player cannot fuel.
- The remaining `HumanPlayerUiAdapter` defaults: "select fixed dice" (edit mode) rolls randomly.
- Save games can be exchanged with the desktop client as long as both run the base tag above:
  the history is serialized as a change list (`History.writeReplace` to `SerializedHistory`), so
  no Swing classes end up in the file, and `LocalGameSmokeTest.desktopSaveLoadsAndPlaysOn` loads a
  save written by the desktop engine at that tag. A save from another desktop version may fail to
  load; it then fails as a whole with the normal error message.
- Maps that switch territory effect markers off in `map.properties` show their effects only in
  the zone panel, as the desktop client does.
- Online play:
  - an app built before map achievements cannot decode profiles carrying `maps` (strict JSON; protocol version
    unchanged; debug-only beta); `ProtocolJson` now ignores unknown fields, so later additions will not break;
  - backfilled badges (V19, V20) show the migration day as their earned date, not the day of the win;
  - achievements: only nations named exactly like the 8 image folders count for icons
    (a map that calls them e.g. "Germany" does not); map badges exist for 20 fixed scenarios only, matched by game name, so a renamed scenario (two names carry a version: "Middle Earth - Battle for Arda (v2)", "Total World War: December 1941 3.0") stops counting, and a map update that changes its players needs the nation list updated; the profile shows engine flags only (other maps' nations by name); games from before teams were stored
    never give "Brothers in Arms"; badges are permanent (never taken back); a badge whose award
    failed at the finish is caught up on the next own profile load but then shows no result line;
  - finished and aborted games are listed but cannot be opened from the Online list (their replay
    opens from a player's profile); a replay of a map not installed on the device shows an error and
    offers no download;
  - a turn push for a watchable public game goes to every connection; the app updates a card in
    place, but a game not in its lists waits for the next reload;
  - a hello loads at most 3 unloaded games with a parked question; the user's other games answer from
    their parked question and load when it is answered;
  - a stuck Hard AI thread that ignores the stop keeps the JVM-wide Hard AI lock until a restart, so
    every Hard AI waits (visible as `aiHardLock` in `/admin/status`);
  - "resigned after an AI takeover" counts as resigned in the stats, even when that nation won;
  - rated games: a player whose opponents all deleted their accounts is not rated for that game
    (fewer than two teams with players); there are no seasons and no rating decay, and ratings are
    never recomputed (no undo of a game);
  - the app has no Abort button, although the server has `POST /games/{id}/abort` for the
    game's creator;
  - push works only with Google Play services and a Firebase project (`app/google-services.json`);
    without them the "your turn" notification polls every 15 minutes (`TurnCheckWorker`, WorkManager's
    minimum) and can come that late;
  - the "Your turn" push is sent only when the user has no connection at all (the app closes its
    sockets 5 s after it leaves the screen), and may repeat after a reload or restart in the same turn;
  - the in-app defender banner names no territory (push and mail do, see above); a kamikaze push with
    targets in several territories names none;
  - a server restart restarts open defender windows (the attacker is never stuck; a 12 h
    window may restart);
  - a restart drops the pending decision-mail timers, and a refused re-ask skips the mail;
  - a push through a real Firebase project is not tested yet (builds with a made-up `google-services.json` pass);
  - spectators lag a little more after an AI takeover or a server restart (the held events are
    lost, see the server README), and the delay counts saves, not turns;
  - battles were not part of the two-player test run;
  - public lobby games are open to every account: the spec wants a verified e-mail or Google
    sign-in first; mail delivery and confirmed addresses exist now, the rule is not enforced;
  - the privacy policy is bundled as a copy that must be kept
    equal to the server's `PRIVACY.md` by hand;
  - chat shows the newest 50 messages of a channel's history (no paging back) plus what arrives
    live; Presence is only sent on changes, so the online dots come from the last friends list
    plus the changes since;
  - the chat sheet in the game needs Back twice on the emulator (the first press reached nothing
    visible in the test run).
- A relief layer whose tiles are byte-identical copies of the base tiles (argomidweight) is not
  drawn (`ImageCache.reliefCopiesBase`, a few diagonal tiles compared): drawn above the owner
  colours as desktop does, the opaque copy would paint every territory white.
- A map with `map.mapBlends=true` gets its relief drawn with `map.mapBlendAlpha` and the
  `map.mapBlendMode` that Android's `BlendMode` knows (OVERLAY, MULTIPLY, SCREEN, ...; others draw
  with plain alpha) above the owner colours (`MapView`, `reliefPaint`). Desktop blends only when
  "Show Map Blends" is on, and mixes relief and base tile, so Broken Earth's opaque relief hides
  the owner colours there.
- A victory asks "Continue game?" as on desktop (`GameEventListener.continueAfterVictory`, from
  `MobileLaunchAction.promptGameStop`); stopping leaves the game thread parked as the engine does
  and only shows the Menu button (`gameEnded`).
- Unit texts from a map's `tooltips.properties` (`Dialogs.kt`, `mapUnitText`) are shown as plain
  text without HTML or images. Unlike desktop, a replacing `tooltip.unit.<type>` text does not
  hide the abilities read from the rules: both are shown, each under a heading naming its source.
- Map notifications and other engine messages (`GameController.message`, `MessageDialog`) show as
  plain text with the map's `doc/images` pictures of their `<img>` tags above it, not in line;
  web images are left out. As on desktop, a message for certain nations only shows when a person
  on this device plays one of them.
- Play by Forum covers forums.triplea-game.org and www.axisandallies.org/forums (no other NodeBB
  forum). www.axisandallies.org's Cloudflare bot protection challenges every request without the
  `nbb_human=1` cookie of its nodebb-plugin-proof-of-life (403, `Cf-Mitigated: challenge`), so
  `NodeBbClient` sends that cookie with every request, as its admin suggested; a challenge still
  shows as `NodeBbClient.BlockedException`. Its login uses `express.sid` below `/forums`. It runs an
  older NodeBB that names "last answered first" `newest_to_oldest`, not `recently_replied`
  (`Forum.recentlyRepliedSort`; an unknown sort lists the oldest topics first). Shows a post's
  pictures below its text rather than in line, notifies a "your turn" from the same guess as the
  games list (someone else posted last), and does not know which nations a player owns (desktop
  does not either).

## Licenses

TripleA Mobile is free software under the GNU General Public License v3.0 (see `LICENSE`); the complete corresponding source
of the app is this repository. It is based on the [TripleA](https://github.com/triplea-game/triplea) game engine, Copyright ©
the TripleA developers, licensed under the GPL-3.0. The engine sources in `engine/` were modified for Android as described
under "Engine" above; the unit images, flags and sounds in `app/src/main/assets` also come from the TripleA project.

Third party libraries (Android Jetpack, Kotlin, Guava, Gson, Apache Commons, Woodstox, SnakeYAML Engine, SLF4J, Lombok,
Jakarta XML Binding, JSR-305, JetBrains annotations, desugar_jdk_libs) are used under their permissive licenses.

Maps are made by the TripleA community and live in their own repositories under
[triplea-maps](https://github.com/triplea-maps); each map belongs to its authors and carries its own terms. The bundled
`minimap` comes from the TripleA repository (GPL-3.0); the bundled `world_war_ii_classic` comes from its triplea-maps
repository, which states no license, and is included in the same way the desktop client distributes it.
