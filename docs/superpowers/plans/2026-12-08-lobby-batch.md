# Lobby batch Implementation Plan (#43–#52)

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development. Steps use checkbox (`- [ ]`) syntax.

**Goal:** Finish the owner's queued online-lobby issues in one batch before the next commit: #51, #49, #48, #52, #50, #45, #44, #43, #46, #47.

**Architecture:** Each task is one issue. Protocol changes are additive with defaults (protocol stays v4; `ignoreUnknownKeys` on both sides; add `@EncodeDefault` to any new non-null field an older app would require). Server tasks follow the existing service/route/test patterns; app tasks follow the existing Compose screens.

**Tech Stack:** App repo `C:\dev\triplea-game.github.io\triplea-mobile` (multiplayer-beta; Kotlin/Compose, protocol, online-client), server repo `C:\dev\triplea-game.github.io\triplea-mobile-server` (Kotlin, Ktor 3, Postgres/Flyway; next migration V27; tests `./gradlew -PmobileDir=../triplea-mobile :server:test`).

**Spec:** the GitHub issues #43–#52 (xXEddieXxx/TripleA-Mobile) and the owner's two feature requests quoted in #46 and #47 (chat, 2026-12-08). Decisions the owner left open are made below ("Calls"); the owner reviews them at the end.

## Global Constraints
- Nobody commits. Source edits with Edit/Write. One Gradle run at a time. App changes are built, installed (`adb install -r --user 0`) and seen on emulator-5554 (logged in as the owner "Eddie" on the LIVE server: never log out, clear data, resign, take over, or move in a real game; test games are created and deleted again).
- English UI texts; short; no new dependencies.
- Server first, then app, at deploy time: the app may rely on the new server.

## Calls (made by Claude, to be checked by the owner)
- #48 chat: messages grouped per sender with avatar + name + time, own messages right; date separators; empty state "No messages yet – say hi"; rounded input with send; "Rules" as an icon in the chat header; the chat takes the remaining height of the Lobby tab.
- #52: active = seen within the last 60 min; the list shows at most 50 players (newest first) plus the total; blocked users (both ways) and the caller are hidden; the privacy policy (app asset + server PRIVACY.md, identical) gets one sentence that other players can see you were active in the last hour.
- #43 rules: the host edits the game's editable properties (as the single player setup shows them); stored on the server as a JSON map name → value (validated against the game's editable properties: known name, right type, in range); applied before the engine starts; everyone else sees them read-only; changing them resets Ready like other options.
- #44: tapping the map preview opens the existing game details (notes, rules, units) of the single player setup, for the installed map; without the map it offers the download (#45).
- #45: in the setup, a missing map shows "Download map" with progress (MapDownloadManager); when it finishes the setup refreshes; Ready stays disabled until the map is there.
- #46: the creator's own seat is no longer auto-ready: when every other human seat is held and ready, the creator sees "Start game" (= their Ready, which starts). Push to the creator when someone joins and when someone becomes ready ("bob is ready in <game>"); push to every human player when the game starts. Pushes carry `gameId` and a `kind`; tapping opens that lobby or game. Lobby games without any change for 14 days are deleted by the hourly job. Creating stays: New game → pick map → setup with defaults (one tap more: none).
- #47: lobby option "Automatic casualties" (`autoCasualties`, default true): when on, every player's casualty choices that are not in their own turn are answered at once by the standing order (cheapest first); when off, they are asked (with a push). Push audit: every question to a human who has no open connection gets a push with its reason (casualties, retreat, scramble, bombard, kamikaze, rocket target, politics offer, other), one per game (same notification tag replaces older), none if answered meanwhile. Tapping opens the game; the open question shows.
- #50: game menu "Players" lists every nation with its player (name, online dot, AI, resigned, waiting since); the status line shows "Germans · mino".
- #49: the Multiplayer screen shows two plain entries: "Online" and "Play by Forum", one short subtitle each.
- #51: `FriendDto.icon` (nullable); the avatar draws the profile icon when present.

---

### Task 1: #51 friend icons
Protocol `FriendDto.icon: String? = null`; server Friends.list selects `u.icon` (test); app `Avatar` draws the icon (reuse the profile screen's icon drawing) in friends, requests and blocked lists. Device: friends list.

### Task 2: #49 Multiplayer screen
`MultiplayerScreen.kt`: two entries, minimal text. Device: screenshot.

### Task 3: #48 lobby chat redesign
`ChatPanel.kt` and the Lobby tab layout in `OnlineScreen.kt` per the call above; the in-game chat uses the same bubbles and must keep working. Device: lobby tab with a few messages (send 2 test lines in the lobby chat only if needed; they are visible to everyone — prefer a short "test" and mention it in the report).

### Task 4: #52 active players
Server `GET /players/active` → `{ total: Int, players: [ { username, icon, online, lastSeen } ] }` (new DTO, tests); app top-bar indicator (person + green dot + count) on the Online screen, refreshed with the lobby; tap opens a sheet with the list, "Add friend" and "Profile". Privacy sentence in both policy copies (ProfilesTest checks they are identical).

### Task 5: #50 players view
App only if `GameInfoDto` already has what is needed (seats with usernames, kinds, resigned, team; online state from Social presence; waitingSince). Game menu "Players" sheet; status line "Nation · player".

### Task 6: #45 map download in the lobby
App: setup's missing-map state gets "Download map" with progress; refresh on completion.

### Task 7: #44 map preview opens game details
App: tap on the map hero opens the single player game details for that game.

### Task 8: #43 game options in the lobby
Protocol: `CreateGameRequest.options: Map<String, String> = emptyMap()`, `UpdateGameRequest.options: Map<String, String>? = null`, `GameInfoDto.options: Map<String, String> = emptyMap()` (values as strings; the engine parses by property type). Server: V27 `alter table games add column options text` (JSON), validation against the installed game's editable properties, applied to GameData before the start; tests. App: "Rules" section in the setup (host editable, others read-only), reusing the single player property editor.

### Task 9: #46 asynchronous lobby
Server: creator not auto-ready; Start rule; pushes (join, ready, start) with kinds `lobby_join`, `lobby_ready`, `game_start`; stale lobby cleanup (14 days without change; `games.updated_at` or a new `lobby_changed_at` column in V27); tests. App: "Start game" for the creator; push kinds open the lobby/game (deep link through the existing notification intent); no other flow changes.

### Task 10: #47 automatic casualties and decision pushes
Protocol/server/app: lobby option `autoCasualties` (default true, `@EncodeDefault` not needed: Boolean with default is fine for old apps since they ignore it); server answers out-of-turn casualty questions by the standing order when on; push audit over every question type with reason texts; app shows the option and opens the game from these pushes. Tests per question type where feasible.
