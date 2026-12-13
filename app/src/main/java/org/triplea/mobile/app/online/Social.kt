package org.triplea.mobile.app.online

import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.core.app.NotificationManagerCompat
import java.util.concurrent.ConcurrentHashMap
import kotlin.concurrent.thread
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.triplea.mobile.app.AppServices
import org.triplea.mobile.app.AppSettings
import org.triplea.mobile.app.game.GameController
import org.triplea.mobile.online.client.GameConnection
import org.triplea.mobile.online.client.ServerApi
import org.triplea.mobile.online.client.SocialConnection
import org.triplea.mobile.online.client.mergeChat
import org.triplea.mobile.online.client.withoutChat
import org.triplea.mobile.protocol.ChatDeleted
import org.triplea.mobile.protocol.ModerationNotice
import org.triplea.mobile.protocol.ChatError
import org.triplea.mobile.protocol.ChatMessage
import org.triplea.mobile.protocol.ChatSend
import org.triplea.mobile.protocol.Clock
import org.triplea.mobile.protocol.DefenderNotice
import org.triplea.mobile.protocol.DefenderNoticeClosed
import org.triplea.mobile.protocol.FriendDto
import org.triplea.mobile.protocol.FriendsChanged
import org.triplea.mobile.protocol.LobbyUpdate
import org.triplea.mobile.protocol.Presence
import org.triplea.mobile.protocol.ServerMessage

/**
 * The logged-in user's social state (online play): chat per channel, friends' presence
 * a counter that bumps on every lobby change, and the open defender notices (the banner above every screen).
 * Open while the Online screen or an online game is shown.
 */
object Social {
    @Volatile var api: ServerApi? = null
        private set
    @Volatile private var connection: SocialConnection? = null

    /** Chat per channel (`lobby`, `game:<id>`), sorted by id: the server may deliver ids out of order. */
    private val _chat = MutableStateFlow<Map<String, List<ChatMessage>>>(emptyMap())
    val chat = _chat.asStateFlow()

    /** Friends whose Presence said online / offline since the last friends list was loaded. */
    private val _presence = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    val presence = _presence.asStateFlow()

    /** Bumped on FriendsChanged and every Hello of the social socket (also after the background): the screens reload their lists. */
    private val _lobbyVersion = MutableStateFlow(0)
    val lobbyVersion = _lobbyVersion.asStateFlow()

    /** Every LobbyUpdate: the Online screen applies it to its lists in place ([LobbyLists]), no reload. */
    private val _gameUpdates = MutableSharedFlow<LobbyUpdate>(extraBufferCapacity = 64)
    val gameUpdates = _gameUpdates.asSharedFlow()

    /** The last refused send; channel "" when the socket stopped for good (shown in every chat). */
    private val _chatError = MutableStateFlow<ChatError?>(null)
    val chatError = _chatError.asStateFlow()

    /** Epoch ms until which this user is muted (login answer, a mute notice); the chat input checks it against the clock. */
    private val _mutedUntil = MutableStateFlow<Long?>(null)
    val mutedUntil = _mutedUntil.asStateFlow()

    /** The last warning or mute notice, shown once as a dialog until [dismissNotice]. */
    private val _moderation = MutableStateFlow<ModerationNotice?>(null)
    val moderation = _moderation.asStateFlow()

    /** Takes the mute end of the stored login (a refresh may have changed or lifted it while no socket was open). */
    fun syncMute() {
        _mutedUntil.value = AppSettings.tokens.tokens?.mutedUntil
    }

    fun dismissNotice() {
        _moderation.value = null
    }

    /** Users this user blocks; their messages are hidden at once (the server stops sending new ones). */
    private val _blocked = MutableStateFlow<Set<String>>(emptySet())
    val blocked = _blocked.asStateFlow()

    /** Unread private messages per `dm:` channel: the friends list's counts plus live messages since. */
    private val _unread = MutableStateFlow<Map<String, Int>>(emptyMap())
    val unread = _unread.asStateFlow()

    /** Each accepted friend's private chat channel, from the last friends list; null until one is loaded. */
    private val _channels = MutableStateFlow<Map<String, String>?>(null)
    val channels = _channels.asStateFlow()

    /** The friends online in the last friends list; [presence] has the changes since. */
    private val _onlineFriends = MutableStateFlow<Set<String>>(emptySet())
    val onlineFriends = _onlineFriends.asStateFlow()

    /**
     * Open defender notices by (game id, question id), from DefenderNotice until DefenderNoticeClosed; the banner above
     * every screen shows them. The server may send one twice; a close for an unknown one changes nothing.
     */
    private val _notices = MutableStateFlow<Map<Pair<String, Long>, DefenderNotice>>(emptyMap())
    val notices = _notices.asStateFlow()

    /**
     * Notices that already rang: a reconnect or a new [start] re-sends the open ones, which must not ring again.
     * Kept across [stop] too: the same user logging in again is not a new notice.
     * shortcut: a key whose close was missed while the socket was down stays until the process ends (a few longs per battle).
     */
    private val alerted: MutableSet<Pair<String, Long>> = ConcurrentHashMap.newKeySet()

    /** Opens the social socket for [server]; a no-op when it is already open for it. While [paused], [resume] opens it. */
    @Synchronized
    fun start(server: ServerApi) {
        syncMute()
        if (api === server) return
        stop()
        api = server
        syncMute()
        if (!paused) connect(server)
    }

    private fun connect(server: ServerApi) {
        lateinit var opened: SocialConnection
        // messages still in flight from a replaced connection are dropped
        opened = SocialConnection(
            server,
            { if (connection === opened) received(it) },
            { reason -> stopped(opened, reason) },
            // the server re-sends the open ones after the Hello; one closed while the socket was down disappears.
            // LobbyUpdates sent before this Hello are lost (while the socket was down, or between a screen's first
            // load and the first Hello): the lists load once again, after every Hello
            {
                if (connection === opened) {
                    _notices.value = emptyMap()
                    _lobbyVersion.update { it + 1 }
                }
            },
        )
        connection = opened.also { it.open() }
    }

    // between background() + AWAY_DELAY_MS and foreground(): the social and the game socket are closed
    private var paused = false
    private val main by lazy { Handler(Looper.getMainLooper()) }
    private val away = Runnable { pause() }

    /**
     * The app is no longer seen (MainActivity stopped). Shortly after, both sockets close, so the server counts the player
     * offline: turns and battle decisions come by push, with the offline window. Short of Android's freezer (about 10 s),
     * which would hold the timer.
     * shortcut: the delay counts uptime, which stops while the phone sleeps; the server's ping timeout (about 45 s) then closes
     * the sockets instead. Upgrade to an alarm if players report the short online window after locking the phone.
     */
    fun background() {
        main.postDelayed(away, AWAY_DELAY_MS)
    }

    /** Seen again: the sockets reconnect; the server re-sends the open question, notices and clocks. */
    fun foreground() {
        main.removeCallbacks(away)
        resume()
    }

    @Synchronized
    private fun pause() {
        paused = true
        connection?.pause()
        // the server re-sends the open ones on reconnect; until then the banner shows none that may have closed meanwhile
        _notices.value = emptyMap()
        (GameController.session as? OnlineSession)?.connection?.pause()
    }

    /** A game started while the app is away pauses too; under the lock, so a [resume] in between cannot miss it. */
    @Synchronized
    fun pauseIfAway(game: GameConnection) {
        if (paused) game.pause()
    }

    @Synchronized
    private fun resume() {
        if (!paused) return
        paused = false
        (GameController.session as? OnlineSession)?.connection?.resume()
        val server = api ?: return
        // a start() while away has not opened one yet
        connection?.resume() ?: connect(server)
        // lobby changes and chat sent while away were missed: the reconnect's Hello reloads the lists, every chat
        // loaded since login loads its newest page here
        val channels = _chat.value.keys
        val started = generation
        if (channels.isNotEmpty()) thread(isDaemon = true, name = "chat-catch-up") {
            channels.forEach { channel ->
                runCatching { server.chat(channel) }.onSuccess { page ->
                    // a stop() (log out) meanwhile: the page belongs to the old session
                    synchronized(this) { if (generation == started) add(channel, page) }
                }
            }
        }
    }

    /** The socket gave up (login gone, app too old): forget it, so the next [start] opens a new one. */
    @Synchronized
    private fun stopped(gone: SocialConnection, reason: String) {
        if (connection !== gone) return
        connection = null
        api = null
        _notices.value = emptyMap()
        _chatError.value = ChatError("", "Chat disconnected: $reason")
    }

    /** The server of the open social socket; throws when there is none, so callers show an error instead of doing nothing. */
    fun requireApi(): ServerApi = api ?: error("Not connected to the server")

    /** Bumped by every [stop]: a blocking load that started before one must not write into the new session. */
    @Volatile private var generation = 0

    @Synchronized
    fun stop() {
        generation++
        connection?.close()
        connection = null
        api = null
        _chat.value = emptyMap()
        _presence.value = emptyMap()
        _blocked.value = emptySet()
        _chatError.value = null
        _mutedUntil.value = null
        _moderation.value = null
        _notices.value = emptyMap()
        _unread.value = emptyMap()
        _channels.value = null
        _onlineFriends.value = emptySet()
    }

    /** A moderation notice from the social socket or a game socket (the server sends one from while offline to the first). */
    fun onModerationNotice(message: ModerationNotice) {
        when (message.kind) {
            "report_closed" -> Handler(Looper.getMainLooper()).post {
                Toast.makeText(AppServices.appContext, "Thanks, we took action", Toast.LENGTH_LONG).show()
            }
            "warning", "mute" -> {
                if (message.kind == "mute") {
                    _mutedUntil.value = message.until
                    AppSettings.tokens.update { it.copy(mutedUntil = message.until) }
                }
                // a mute without an end is an unmute: the input lock goes, no dialog
                if (message.kind == "warning" || message.until != null) _moderation.value = message
            }
            // ban_ended: nothing to show, the next login works
        }
    }

    private fun received(message: ServerMessage) {
        when (message) {
            is ChatMessage -> {
                add(message.channel, listOf(message))
                if (message.channel.startsWith("dm:") && message.username != AppSettings.tokens.tokens?.username) {
                    _unread.update { it + (message.channel to (it[message.channel] ?: 0) + 1) }
                }
            }
            is ChatError -> _chatError.value = message
            is ChatDeleted -> _chat.update { withoutChat(it, message.id) }
            is ModerationNotice -> onModerationNotice(message)
            is Presence -> _presence.update { it + (message.username to message.online) }
            is LobbyUpdate -> {
                // the server pushes an invitation only to users without a connection: with one, this is the notice
                val me = AppSettings.tokens.tokens?.username.orEmpty()
                val context = AppServices.appContext
                val invited = !message.deleted && LobbyLists.invites(message.game, me)
                // not remembered while notifications are off, so the turn check shows it once they are on
                if ((!invited || NotificationManagerCompat.from(context).areNotificationsEnabled()) && TurnCheckWorker.newInvitation(context, message.game.id, invited)) {
                    Notifications.invitation(context, message.game, me)
                }
                // an offer to end a game is pushed only to players without a connection too: this is the notice, once per offer
                val offer = LobbyLists.endOfferToAnswer(message.game, me)
                // the game on the screen shows its dialog instead
                val open = Notifications.inForeground() && (GameController.session as? OnlineSession)?.gameId == message.game.id
                if (TurnCheckWorker.newEndOffer(context, message.game.id, offer?.expiresAt) && offer != null && !open) {
                    TurnCheckWorker.showEndOffer(context, message.game, offer, me)
                }
                // a full buffer (64 behind) drops one: reload then, rather than show a list that is wrong
                if (!_gameUpdates.tryEmit(message)) _lobbyVersion.update { it + 1 }
            }
            // the Online screen's reload takes the friends list too
            is FriendsChanged -> _lobbyVersion.update { it + 1 }
            is Clock -> Unit // older servers still send turn clocks; the app shows none
            is DefenderNotice -> {
                val key = message.gameId to message.questionId
                _notices.update { it + (key to message) }
                // once per question, also across reconnects; in the background the push does it
                if (alerted.add(key) && Notifications.inForeground()) Notifications.alert(AppServices.appContext)
            }
            is DefenderNoticeClosed -> {
                val key = message.gameId to message.questionId
                alerted.remove(key)
                _notices.update { it - key }
            }
            else -> {}
        }
    }

    fun add(channel: String, messages: List<ChatMessage>) =
        _chat.update { chats -> chats + (channel to mergeChat(chats[channel].orEmpty(), messages, MAX_MESSAGES)) }

    /** Blocking: loads the newest page of [channel]'s history. */
    fun loadHistory(channel: String) {
        val server = api ?: return
        add(channel, server.chat(channel))
    }

    /** Blocking: reloads the block list. */
    fun loadBlocks() {
        _blocked.value = (api ?: return).blocks().toSet()
    }

    /**
     * A fresh friends list: its channels and unread counts replace the live ones.
     * shortcut: a message landing between the server's count and this call is lost from the badge until the next reload.
     */
    fun friendsLoaded(friends: List<FriendDto>) {
        val accepted = friends.filter { it.channel != null }
        _channels.value = accepted.associate { it.username to it.channel!! }
        _unread.value = accepted.associate { it.channel!! to it.unread }
        _onlineFriends.value = accepted.filter { it.online }.mapTo(HashSet()) { it.username }
        // chat and seats show the same icon as the friends list
        UserIcons.put(friends.mapNotNull { friend -> friend.icon?.let { friend.username to it } }.toMap())
    }

    /**
     * Blocking: opens the socket for [server] and loads the friends list unless one is loaded (a direct route,
     * process death), or always with [refresh]. A [stop] during the fetch drops its answer.
     */
    fun loadFriends(server: ServerApi, refresh: Boolean = false) {
        start(server)
        val started = generation
        if (!refresh && _channels.value != null) return
        // changes missed while the socket was down: the fresh list knows better
        resetPresence()
        val friends = server.friends()
        synchronized(this) { if (generation == started) friendsLoaded(friends) }
    }

    /**
     * Blocking: [channel] is read up to its newest loaded message ([lastId]); its badge clears at once, and the
     * turn check counts that friend's next messages from zero.
     */
    fun markRead(channel: String, lastId: Long) {
        _unread.update { it - channel }
        (api ?: return).markRead(channel, lastId)
        // only once the server has it: otherwise the next check would count the still unread messages as new
        _channels.value?.entries?.firstOrNull { it.value == channel }?.let { TurnCheckWorker.markRead(AppServices.appContext, it.key) }
    }

    /** False when the socket is not connected. */
    fun send(channel: String, text: String): Boolean {
        if (_chatError.value?.channel == channel) _chatError.value = null
        return connection?.send(ChatSend(channel, text)) == true
    }

    /** Presence is only sent on changes: call before fetching the friends list, so a later Presence still wins. */
    fun resetPresence() {
        _presence.value = emptyMap()
    }

    private const val MAX_MESSAGES = 200
    private const val AWAY_DELAY_MS = 5_000L
}
