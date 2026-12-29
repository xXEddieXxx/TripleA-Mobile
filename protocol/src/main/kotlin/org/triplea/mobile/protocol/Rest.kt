package org.triplea.mobile.protocol

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

// REST bodies between the app and the game server (accounts, maps, games, saves).

/** v3: [email] is optional; when given, the server mails a confirmation code to it (see [EmailConfirmRequest]). */
@Serializable
data class RegisterRequest(val username: String, val password: String, val ageConfirmed: Boolean = false, val email: String? = null)

@Serializable
data class LoginRequest(val username: String, val password: String)

@Serializable
data class RefreshRequest(val refreshToken: String)

/**
 * [mustRename] (v4): the moderators ordered a new name; the app asks for one (`PUT /account/username`) before anything
 * else. [mutedUntil] (v4): epoch ms until which the user may not chat, null when not muted.
 */
@Serializable
data class TokensDto(
    val accessToken: String,
    val refreshToken: String,
    val expiresInSeconds: Long,
    val username: String,
    val mustRename: Boolean = false,
    val mutedUntil: Long? = null,
)

/** v4, `PUT /account/username`: the new name of a user who must rename. */
@Serializable
data class RenameRequest(val username: String)

/** A game of an installed map; [nations] in the game's player order. */
@Serializable
data class MapGameDto(val mapName: String, val gameName: String, val nations: List<String>)

/**
 * [kind]: HUMAN, OPEN (a human seat nobody holds yet), EASY_AI, FAST_AI, HARD_AI or DOES_NOTHING;
 * [username] is set for HUMAN, and for an AI seat that plays for its player (their clock ran out).
 * [ready]: the holder pressed Ready (lobby games). [resigned]: the player left the game (gave up, missed too many
 * turns in a row or deleted the account); the AI keeps the seat for good.
 * [team] (v3, running and ended games): the nation's alliance at the start (its own name without one); seats of one
 * team win or lose together.
 */
@Serializable
data class SeatDto(
    val nation: String,
    val kind: String,
    val username: String? = null,
    val ready: Boolean = false,
    val resigned: Boolean = false,
    val team: String? = null,
    /** v4 (lobby games): the creator gave this seat to [username], who has not pressed Ready since. */
    val invited: Boolean = false,
)

/**
 * The pace the creator intends, shown in the lobby. It has no technical effect: no clock runs and nothing
 * expires. [type]: live, hours or daily (null [TimeControlDto] in a request: no preference). The server still
 * accepts and stores the old types blitz, rapid and correspondence from older apps; they act the same.
 * [baseMs] and [incrementMs] are informational (0 for the new types). [baseMs] is always encoded: older apps
 * required it and fail to read a game list without it.
 */
@Serializable
data class TimeControlDto(val type: String, @OptIn(ExperimentalSerializationApi::class) @EncodeDefault val baseMs: Long = 0, val incrementMs: Long = 0)

/**
 * HUMAN seats with a username are invitations (filled, not ready), OPEN seats wait for someone to join.
 * [visibility]: public (everyone's lobby), friends (the creator's friends), link (only with the invite code) or
 * v4 password (everyone's lobby, but joining and watching need [password] first: POST /games/{id}/unlock).
 * [timeControl]: the intended pace only, null for no preference; it has no technical effect. With
 * [allowSpectators] users who can see the game may watch it while it runs, with a delay.
 * [abandonAfterDays]: 30 (default) resigns a player whose oldest open question has waited that long; 0 never.
 * [aiTakesOver] and [resignAfterMissedTurns] are deprecated: they stay for compatibility and have no effect.
 * v3: [rated] games change the players' Elo ratings when they finish and, at Ready, need human players on
 * two teams (else 409); they no longer need a [timeControl].
 */
@Serializable
data class CreateGameRequest(
    val mapName: String,
    val gameName: String,
    val seats: List<SeatDto>,
    val visibility: String = "link",
    val timeControl: TimeControlDto? = null,
    val aiTakesOver: Boolean = true,
    val resignAfterMissedTurns: Int = 3,
    val allowSpectators: Boolean = true,
    val rated: Boolean = false,
    val abandonAfterDays: Int = 30,
    /** v4: game options (the map's editable properties) that differ from the game's defaults, name to value. */
    val options: Map<String, String> = emptyMap(),
    /** v4: every player's out-of-turn casualty choices are answered at once by their standing order (cheapest first when the player has no order). */
    val autoCasualties: Boolean = true,
    /** v5: a player switches edit mode on ([Reply.EditMode]) without the other players being asked to accept. */
    val editAutoAccept: Boolean = false,
    /** v4: the password of a password game (4 to 64 characters); ignored for the other visibilities. */
    val password: String? = null,
    /** v4: the name the creator gives the game in the lobby (3 to 40 characters, trimmed); null shows [gameName]. */
    val title: String? = null,
)

/** POST /games/{id}/unlock (v4): [password] of a password game; right, the caller may join and watch it from now on (else 403). */
@Serializable
data class UnlockRequest(val password: String)

/** Deprecated: no effect any more (there are no clocks); kept for compatibility. */
@Serializable
data class VacationRequest(val days: Int)

/** POST /games/{id}/take-over: the caller takes over the seats of [username], who has waited 72 h or more. */
@Serializable
data class TakeOverRequest(val username: String)

/**
 * v6, POST /games/{id}/end-offer: the caller offers the other players to end the running game: as a [draw] (finished
 * without a winner) or, without it, cancelled (aborted, without a result). A game with no other player ends at once.
 */
@Serializable
data class EndOfferRequest(val draw: Boolean)

/** v6, POST /games/{id}/end-offer/answer: the caller accepts the open offer or declines it; the player who made it takes it back with false. */
@Serializable
data class EndOfferAnswer(val accept: Boolean)

/**
 * v6: the open offer to end a running game ([EndOfferRequest]): [by] made it, [accepted] said yes so far. It ends the
 * game once every other player still in it has accepted; one who declines, or [expiresAt] (epoch ms), ends the offer.
 *
 * v7, [edit]: the request to allow edit mode in the game instead ([GameInfoDto.editOffer]; [draw] says nothing then),
 * made with POST /games/{id}/edit-offer (no body) and answered with an [EndOfferAnswer] to
 * POST /games/{id}/edit-offer/answer. Paths of its own: a side that does not know it never takes it for an end of the game.
 */
@Serializable
data class EndOfferDto(val draw: Boolean, val by: String, val accepted: List<String> = emptyList(), val expiresAt: Long, val edit: Boolean = false)

/**
 * A player's standing orders in one game: the answers out of turn when they are not asked (null: the
 * engine default answer). [casualties]: cheapest_first (by production cost), weakest_first (the lowest attack
 * for the side that moves, else the lowest defence; ties by cost), aircraft_last or custom: by [casualtyOrder],
 * unit type names of which the first dies first (types it does not name die after them, cheapest first);
 * [scramble] and [retreat]: never; [offers] (political and user-action offers): decline or ask. never
 * and decline answer at once, also in hybrid mode; ask always asks, as in live mode. [defenderMode]:
 * live, hybrid or standing; only read here, PUT /games/{id}/defender-mode sets it.
 */
@Serializable
data class StandingOrdersDto(
    val casualties: String? = null,
    val scramble: String? = null,
    val offers: String? = null,
    val retreat: String? = null,
    val defenderMode: String = "hybrid",
    val casualtyOrder: List<String> = emptyList(),
)

/**
 * How out-of-turn questions reach the player in one game. [mode]: live (always asked, no clock), hybrid
 * (asked while they are online, within a 60 s window on their own clock; otherwise the standing order
 * answers) or standing (the standing order answers at once).
 */
@Serializable
data class DefenderModeRequest(val mode: String)

/**
 * GET /me/turns: an open question for one of the caller's seats, so the app can tell them it is their
 * turn without a connection. [questionId] changes with every question; [deadline] as in Question.
 */
@Serializable
data class TurnDto(val gameId: String, val questionId: Long, val nation: String, val deadline: Long? = null)

/** GET /me/turns (v3): the open questions for the caller's seats and the number of unread private messages. */
@Serializable
data class TurnsDto(val turns: List<TurnDto>, val unreadDirect: Int = 0)

/**
 * [status]: lobby, running, finished or aborted; [version] is the number of the latest save.
 * [inviteCode] is set for link games, and only for their seat holders. [creator] is the creator's
 * username (only they may delete a lobby game; everyone else leaves it). [timeControl]: null without clocks.
 * [mapReady] (v3) is false while the server downloads the game's map; Ready is refused until then.
 * [error] (v3) says why an aborted game was aborted, e.g. "Map could not be downloaded: …"; null otherwise.
 * [aiTakesOver], [resignAfterMissedTurns] and [allowSpectators] (v3) as in [CreateGameRequest]; the first two
 * are deprecated, without effect. [abandonAfterDays] as in [CreateGameRequest]. [waitingSince]: username → epoch ms
 * of their oldest open question in this game (only users with one); a teammate may take over after 72 h.
 * v3, running games only (null otherwise): [turn] is who is to move: the seat of the open question (e.g. a defender in a
 * battle), else the current step's player; [turnRemainingMs] and [turnDeadline] are always null now (no clocks run);
 * [turnSince] (epoch ms) when the current turn started.
 * [vsAi] (v3, running and ended games): every human started on one team, so they play together against the AI; such
 * games count in [ProfileDto.aiStats], not in the player-versus-player [ProfileDto.stats].
 * [rated] (v3) as in [CreateGameRequest]; [ratingChanges] (v3, finished rated games only): username → change of their
 * rating by this game.
 * [unlocks] (v3, finished games): username → what this game unlocked for them: the badge ids awarded at its finish
 * ([Achievements]), then the icon ids whose tier its win with a nation reached ([IconUnlocks]).
 */
@Serializable
data class GameInfoDto(
    val id: String,
    val mapName: String,
    val gameName: String,
    val status: String,
    val seats: List<SeatDto>,
    val version: Long,
    val round: Int,
    val step: String?,
    val currentPlayer: String?,
    val winners: List<String> = emptyList(),
    val visibility: String = "link",
    val inviteCode: String? = null,
    val creator: String = "",
    val timeControl: TimeControlDto? = null,
    val mapReady: Boolean = true,
    val error: String? = null,
    val aiTakesOver: Boolean = true,
    val resignAfterMissedTurns: Int = 3,
    val allowSpectators: Boolean = true,
    val turn: TurnInfoDto? = null,
    val turnRemainingMs: Long? = null,
    val turnDeadline: Long? = null,
    val turnSince: Long? = null,
    val vsAi: Boolean = false,
    val rated: Boolean = false,
    val ratingChanges: Map<String, Int> = emptyMap(),
    val unlocks: Map<String, List<String>> = emptyMap(),
    val abandonAfterDays: Int = 30,
    val waitingSince: Map<String, Long> = emptyMap(),
    /** The game options that differ from the game's defaults (see [CreateGameRequest.options]). */
    val options: Map<String, String> = emptyMap(),
    /** See [CreateGameRequest.autoCasualties]. */
    val autoCasualties: Boolean = true,
    /** See [CreateGameRequest.editAutoAccept]. v7: also once the players of the running game have agreed on edit mode ([editOffer]). */
    val editAutoAccept: Boolean = false,
    /** v4: the creator's name for the game ([CreateGameRequest.title]); null: none, show [gameName]. */
    val title: String? = null,
    /** v6: the open offer to end this running game by agreement; null: none. */
    val endOffer: EndOfferDto? = null,
    /** v7: the open request to allow edit mode in this running game ([EndOfferDto.edit]); null: none. All accepted: [editAutoAccept]. */
    val editOffer: EndOfferDto? = null,
)

/**
 * v3: the player to move in a running game: [nation], its player's [username] (null if none) and whether the [ai] plays it.
 * v4: [away] when that human has no connection open (the app is closed); later changes come as [Presence].
 */
@Serializable
data class TurnInfoDto(val nation: String, val username: String? = null, val ai: Boolean = false, val away: Boolean = false)

/**
 * PATCH /games/{id} (v3, creator, lobby only): the options to change; null keeps one. [noTimeControl]
 * removes the clocks (then [timeControl] must be null). Every change resets everyone's Ready.
 * [timeControl] is the intended pace only (no technical effect); [abandonAfterDays] as in [CreateGameRequest]
 * (30 or 0). [aiTakesOver] and [resignAfterMissedTurns] are deprecated and have no effect.
 */
@Serializable
data class UpdateGameRequest(
    val visibility: String? = null,
    val timeControl: TimeControlDto? = null,
    val noTimeControl: Boolean = false,
    val aiTakesOver: Boolean? = null,
    val resignAfterMissedTurns: Int? = null,
    val allowSpectators: Boolean? = null,
    val rated: Boolean? = null,
    val abandonAfterDays: Int? = null,
    /** Replaces the game options as a whole (see [CreateGameRequest.options]); null keeps them. */
    val options: Map<String, String>? = null,
    val autoCasualties: Boolean? = null,
    val editAutoAccept: Boolean? = null,
    /** v4: a new password; needed when [visibility] becomes password, null keeps the current one. */
    val password: String? = null,
    /** v4: a new name for the lobby ([CreateGameRequest.title]); null keeps it, "" removes it. */
    val title: String? = null,
)

/**
 * PUT /games/{id}/seats/{nation} (v3, creator, lobby only): who plays that nation; [kind] as in [CreateGameRequest]
 * ([username] for HUMAN). The other seats stay; every Ready is reset.
 */
@Serializable
data class SeatUpdateRequest(val kind: String, val username: String? = null)

/** POST /chat/{channel}/read (v3): the caller has read [channel] up to message [lastReadId]. */
@Serializable
data class ChatReadRequest(val lastReadId: Long)

/** Takes OPEN seat [nation] of a lobby game; [inviteCode] is needed for link games. */
@Serializable
data class JoinRequest(val nation: String, val inviteCode: String? = null)

/** Gives up seat [nation] of a lobby game; it becomes OPEN. */
@Serializable
data class LeaveRequest(val nation: String)

/**
 * Sets Ready on all of the caller's seats in a lobby game; the game starts when every human is ready. v3: `ready: true`
 * gets 409 while fewer than 2 human players are planned (distinct seat holders plus OPEN seats).
 */
@Serializable
data class ReadyRequest(val ready: Boolean)

@Serializable
data class ErrorDto(val error: String)

/**
 * [status]: accepted, incoming (they asked) or outgoing (you asked); [online] only for accepted friends.
 * v3, for accepted friends only: [unread] private messages from them, [activity] ("playing <game> · round N"
 * while they are online with a running game, else null), [lastSeen] (epoch ms their last connection
 * closed; null if never) and [channel], the private chat with them (`dm:<smaller user id>:<larger user id>`).
 */
@Serializable
data class FriendDto(
    val username: String,
    val status: String,
    val online: Boolean,
    val unread: Int = 0,
    val activity: String? = null,
    val lastSeen: Long? = null,
    val channel: String? = null,
    /** Their profile icon id (any status); null from a server that does not send it. */
    val icon: String? = null,
)

/** A signed-in player seen in the last hour or online now (GET /players/active); no exact time is shared. */
@Serializable
data class ActivePlayerDto(
    val username: String,
    val icon: String? = null,
    val online: Boolean = false,
)

/** GET /players/active: [total] active players, [players] the first 50 (online first, then most recently seen). */
@Serializable
data class ActivePlayersDto(val total: Int, val players: List<ActivePlayerDto>)

@Serializable
data class FriendRequest(val username: String)

@Serializable
data class BlockRequest(val username: String)

/**
 * [reason] is optional text, 0 to 1000 characters; [chatMessageId] when a chat message is reported. v4: [category] is
 * `harassment`, `spam`, `name`, `cheating` or `other`; [target] is `message`, `name`, `status`, `game_name` or `game`;
 * [gameId] for a report about a game.
 */
@Serializable
data class ReportRequest(
    val username: String,
    val reason: String = "",
    val chatMessageId: Long? = null,
    val category: String = "other",
    val target: String = "message",
    val gameId: String? = null,
)

@Serializable
data class DeleteAccountRequest(val password: String)

/** v3, `GET /server/features`: [email] is false when the server cannot send mail (no confirmation, no password reset). */
@Serializable
data class FeaturesDto(val email: Boolean)

/** v3, `GET /account`: the caller's account; [email] is the confirmed address, null if none; [notifyByEmail]: open battle decisions are mailed. */
@Serializable
data class AccountDto(val username: String, val email: String? = null, val notifyByEmail: Boolean = false)

/** v3, `PUT /me/devices`: registers or refreshes this device's push [token] for the caller; `DELETE /me/devices/{token}` removes it. */
@Serializable
data class DeviceRequest(val token: String, val platform: String = "android")

/** v3, `PUT /account/notifications`: battle decisions by e-mail; true needs a confirmed address (400 otherwise). */
@Serializable
data class NotificationsRequest(val notifyByEmail: Boolean)

/**
 * v3, `POST /account/email`: mails a 6-digit code to [email]; the address is stored once the code is confirmed.
 * [password] is the account's current one (403 if wrong): a stolen token alone cannot redirect the reset mails.
 */
@Serializable
data class EmailRequest(val email: String, val password: String)

/** v3, `POST /account/email/confirm`. */
@Serializable
data class EmailConfirmRequest(val code: String)

/** v3, `POST /auth/forgot`: [login] is a username or a confirmed e-mail address. */
@Serializable
data class ForgotPasswordRequest(val login: String)

/** v3, `POST /auth/reset`: the code from the forgot-password mail; answered with new tokens. */
@Serializable
data class ResetPasswordRequest(val login: String, val code: String, val newPassword: String)

/** v3, `POST /account/password`: answered with new tokens; every older token of the account is revoked. */
@Serializable
data class ChangePasswordRequest(val oldPassword: String, val newPassword: String)

/**
 * v3, `GET /users/{username}/profile`: [icon] is an id of the icon allow-list (`profile-icons.txt`, e.g.
 * `flag:Germans`, `unit:fighter`, default `emblem:default`); [status] 0 to 60 characters. [recentGames]: at most 10
 * ended games, newest first, only those the caller may replay. [stats]: games against other players only;
 * [aiStats]: games where all humans played together against the AI ([GameInfoDto.vsAi]), kept apart so wins against
 * the AI do not raise the win rate. [rating] (v3): the Elo rating (1200 at the start); [ratedGames]: finished rated
 * games (provisional while fewer than 20). [achievements] (v3): the badges earned, oldest first; [winsByNation]: wins with
 * each of [Achievements.NATIONS] (all eight, zeros included), which unlock the nation's unit icons ([IconUnlocks]); null
 * from an older server (the app then treats every icon as unlocked). [maps] (v3): one entry per scenario of
 * [Achievements.SCENARIOS] on which the user finished a game (absent: not played).
 */
@Serializable
data class ProfileDto(
    val username: String,
    val icon: String,
    val status: String,
    val stats: StatsDto,
    val recentGames: List<RecentGameDto> = emptyList(),
    val aiStats: StatsDto = StatsDto(),
    val rating: Int = 1200,
    val ratedGames: Int = 0,
    val achievements: List<AchievementDto> = emptyList(),
    val winsByNation: Map<String, Int>? = null,
    val maps: List<MapProgressDto> = emptyList(),
)

/** v3: a badge of [Achievements.catalog] a user earned, and when ([unlockedAt], epoch ms). */
@Serializable
data class AchievementDto(val id: String, val unlockedAt: Long)

/**
 * v3: a user's progress on scenario [key] ([Scenario.key]): [wins] games won there and the nations of [Scenario.nations]
 * they won with ([wonWith], sorted). The scenario's full nation list comes from the catalog.
 */
@Serializable
data class MapProgressDto(val key: String, val wins: Int, val wonWith: List<String>)

/**
 * v3: counted over the games the user held a seat in that ended after they started: [played] = [won] + [lost] +
 * [resigned] + [abandoned] (aborted after the start) + [draws] (finished without a winner). A resignation counts as
 * resigned even if the user's side won later. [winRate] is won / (won + lost + resigned), 0 without any.
 * [mostPlayedMap] and [mostPlayedNation]: null without games.
 */
@Serializable
data class StatsDto(
    val played: Int = 0,
    val won: Int = 0,
    val lost: Int = 0,
    val resigned: Int = 0,
    val abandoned: Int = 0,
    val winRate: Double = 0.0,
    val mostPlayedMap: String? = null,
    val mostPlayedNation: String? = null,
    val draws: Int = 0,
)

/**
 * v3: an ended game of a profile. [nations]: the ones the user played; [result]: won, lost, resigned, abandoned or draw;
 * [endedAt] epoch ms; [replay]: its final save is still kept (`GET /games/{id}/replay`, 365 days after the end);
 * [vsAi]: a game against the AI ([GameInfoDto.vsAi]). [ratingChange]: the change of the user's rating by this game,
 * null for an unrated one.
 */
@Serializable
data class RecentGameDto(
    val id: String,
    val mapName: String,
    val gameName: String,
    val nations: List<String>,
    val result: String,
    val endedAt: Long,
    val replay: Boolean,
    val vsAi: Boolean = false,
    val ratingChange: Int? = null,
)

/** v3, `PUT /account/profile`: null keeps a field. [icon] must be on the allow-list (else 400); [status] is trimmed, 0 to 60 characters, no control characters. */
@Serializable
data class ProfileUpdateRequest(val icon: String? = null, val status: String? = null)

/** v3, `GET /leaderboard`: the 50 highest ratings of players with at least 5 rated games, highest first. */
@Serializable
data class LeaderboardDto(val entries: List<LeaderboardEntryDto>)

/** One player of [LeaderboardDto]; [icon] as in [ProfileDto]. */
@Serializable
data class LeaderboardEntryDto(val username: String, val icon: String, val rating: Int, val ratedGames: Int)

/** v4, `/mod/api/reports`: a report with its [evidence] (chat lines around it), [gameEvidence] and the earlier sanctions of the reported user. [reported] is null when the account is gone. */
@Serializable
data class ModReportDto(
    val id: Long,
    val category: String,
    val target: String,
    val reporter: String? = null,
    val reported: String? = null,
    val reason: String = "",
    val status: String,
    val createdAt: Long,
    val evidence: List<EvidenceLineDto> = emptyList(),
    val gameEvidence: GameEvidenceDto? = null,
    val reportedSanctions: List<ModActionDto> = emptyList(),
)

/** v4: one chat line of [ModReportDto.evidence]; [reported] marks the message that was reported. */
@Serializable
data class EvidenceLineDto(val id: Long, val username: String, val text: String, val sentAt: Long, val reported: Boolean = false)

/** v4: the game behind a report: the players of each seat and the recent [events]. */
@Serializable
data class GameEvidenceDto(val seats: List<String> = emptyList(), val events: List<String> = emptyList())

/**
 * v4: an action of [moderator] against [target] (null when the account is gone). [action] is `warn`, `mute`, `unmute`, `ban`,
 * `unban`, `delete_message`, `reset_name`, `clear_status` or `clear_game_name` (also the vocabulary of [ModActionRequest.action]).
 */
@Serializable
data class ModActionDto(
    val id: Long,
    val moderator: String? = null,
    val target: String? = null,
    val action: String,
    val rule: Int? = null,
    val note: String? = null,
    val until: Long? = null,
    val createdAt: Long,
)

/** v4, `POST /mod/api/...`: a moderator's action ([action] as in [ModActionDto]); [minutes] for timed sanctions, the ids tie it to a report, chat message or game. */
@Serializable
data class ModActionRequest(
    val action: String,
    val rule: Int? = null,
    val note: String? = null,
    val minutes: Long? = null,
    val reportId: Long? = null,
    val chatMessageId: Long? = null,
    val gameId: String? = null,
)

/** v4, `/mod/api` role change: [role] is `player`, `moderator` or `owner`. */
@Serializable
data class RoleRequest(val role: String)

/** v4, `/mod/api/players`: a user as the moderators see them. */
@Serializable
data class ModPlayerDto(
    val username: String,
    val role: String,
    val mutedUntil: Long? = null,
    val bannedUntil: Long? = null,
    val banned: Boolean = false,
    val reports: Int = 0,
    val sanctions: List<ModActionDto> = emptyList(),
)
