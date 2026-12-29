package org.triplea.mobile.app.online

import android.content.Context
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.edit
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit
import org.slf4j.LoggerFactory
import org.triplea.mobile.app.AppSettings
import org.triplea.mobile.app.game.GameController
import org.triplea.mobile.app.push.PushPlatform
import org.triplea.mobile.protocol.GameInfoDto

/**
 * Polls GET /me/turns every 15 minutes (WorkManager's minimum, only on a network, only while logged in)
 * and shows one notification per game (a tap opens that game) whose waiting question is new since the last check (questions
 * are kept per game in prefs). The game open on the screen is skipped. Unread private messages give one
 * "New message from <name>" per friend whose unread count rose since the last check (every check saves the
 * counts; reading the chat in the app resets that friend's count to 0). An invitation to a lobby game is shown once,
 * and so is another player's offer to end a running game.
 */
class TurnCheckWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        if (AppSettings.tokens.tokens == null) return Result.success()
        // nothing is remembered while notifications are off, so the waiting games show once they are on
        if (!NotificationManagerCompat.from(applicationContext).areNotificationsEnabled()) return Result.success()
        val api = try {
            OnlineApi.forUrl(AppSettings.current.serverUrl)
        } catch (e: IllegalArgumentException) {
            return Result.success()
        }
        val prefs = applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        // before the network calls: a markRead during them must show as a change below, not be overwritten
        val notified = prefs.all
        val checked = try {
            api.turns()
        } catch (e: Exception) {
            // offline or logged out: the next period tries again
            log.info("Turn check failed: {}", e.message)
            return Result.success()
        }
        val turns = checked.turns
        // who the unread private messages are from; null when the list failed (the old counts are kept)
        val senders = if (checked.unreadDirect == 0) emptyList() else runCatching { api.friends().filter { it.unread > 0 } }.getOrNull()
        // a question not notified yet; the game on the screen right now needs none
        val playing = (GameController.session as? OnlineSession)?.gameId?.takeIf { Notifications.inForeground() }
        val fresh = turns.filter { notified[it.gameId] != it.questionId && it.gameId != playing }
        // a sender whose unread count rose since the last check; reading the chat in the app resets the saved count (markRead)
        // shortcut: a chat read on another device keeps the old count until a check sees 0, so a smaller burst before that is missed
        // only waiting games and unread senders are kept; per key, so a markRead during this check is not overwritten
        val kept = synchronized(LOCK) {
            // logged out or deleted during the calls: stop() already cleared the prefs, nothing to write or show
            if (AppSettings.tokens.tokens == null) return Result.success()
            val now = prefs.all
            val kept = senders?.filter { now[DM + it.username] == notified[DM + it.username] }.orEmpty()
            prefs.edit(commit = true) {
                val waiting = turns.map { it.gameId }.toSet()
                now.keys.filter { key -> key !in waiting && PREFIXES.none(key::startsWith) }.forEach { remove(it) }
                turns.forEach { putLong(it.gameId, it.questionId) }
                if (senders != null) {
                    val unread = senders.map { DM + it.username }.toSet()
                    now.keys.filter { it.startsWith(DM) && it !in unread }.forEach { remove(it) }
                    kept.forEach { putLong(DM + it.username, it.unread.toLong()) }
                }
            }
            kept
        }
        val freshSenders = kept.filter { it.unread.toLong() > (notified[DM + it.username] as? Long ?: 0L) }
        freshSenders.forEach {
            Notifications.show(applicationContext, Notifications.TURNS, DM + it.username, "New message from ${it.username}", "${it.unread} unread")
        }
        val games = runCatching { api.games() }.getOrNull()
        val me = AppSettings.tokens.tokens?.username.orEmpty()
        if (games != null) {
            val invited = games.filter { LobbyLists.invites(it, me) }
            // withdrawn or answered: the next invitation to that game counts as new again
            notified.keys.filter { it.startsWith(INVITE) }.map { it.removePrefix(INVITE) }.filter { id -> invited.none { it.id == id } }
                .forEach { newInvitation(applicationContext, it, invited = false) }
            invited.filter { newInvitation(applicationContext, it.id, invited = true) }.forEach {
                // with push this device rang already (the system shows those without telling the app): no second sound
                Notifications.invitation(applicationContext, it, me, silent = PushPlatform.currentToken(applicationContext) != null)
            }
            // an offer to end a game (#105) or to allow edit mode (#118) wants an answer whoever is to move; an answered or ended one is forgotten
            for (edit in listOf(false, true)) {
                val prefix = prefixOf(edit)
                notified.keys.filter { it.startsWith(prefix) }.map { it.removePrefix(prefix) }.filter { id -> games.none { it.id == id } }
                    .forEach { newEndOffer(applicationContext, it, null, edit) }
            }
            notified.keys.filter { it.startsWith(ASKED) && games.none { game -> ASKED + game.id == it } }.forEach { flagChanged(applicationContext, it, on = false) }
            // the game on the screen shows its dialog instead
            games.forEach { tellOffers(applicationContext, it, me, show = it.id != playing, silent = PushPlatform.currentToken(applicationContext) != null) }
        }
        val names = games.orEmpty().associate { it.id to it.gameName }
        fresh.forEach {
            Notifications.show(
                applicationContext,
                Notifications.TURNS,
                it.gameId,
                "Your turn: ${names[it.gameId] ?: "Online game"}",
                "${it.nation} is waiting for you",
                it.gameId,
            )
        }
        return Result.success()
    }

    companion object {
        private val log = LoggerFactory.getLogger(TurnCheckWorker::class.java)
        private const val WORK = "turn-check"
        private const val PREFS = "turn-check"
        /** Prefs key and notification tag prefix of a private-chat sender (game ids never start with it). */
        private const val DM = "dm:"
        /** Prefs key prefix of a lobby game whose invitation was shown. */
        private const val INVITE = "invite:"
        /** Prefs key and notification tag prefix of a game whose offer to end it was shown. */
        private const val END = "end:"
        /** The same for its request to allow edit mode. */
        private const val EDIT = "edit:"
        /** Prefs key prefix of a game in which the user's own request for edit mode is open. */
        private const val ASKED = "asked:"
        /** Every key that is not a game whose turn was told. */
        private val PREFIXES = listOf(DM, INVITE, END, EDIT, ASKED)
        /** Guards the check's read-compare-write of the prefs against markRead and stop. */
        private val LOCK = Any()

        /** While logged in: every 15 minutes on a network; keeps a schedule that already exists. */
        fun start(context: Context) {
            val request = PeriodicWorkRequestBuilder<TurnCheckWorker>(15, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP, request)
        }

        /** On logout: no more polling, and the next login notifies every waiting game again. */
        fun stop(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK)
            synchronized(LOCK) { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit(commit = true) { clear() } }
        }

        /** The user read [username]'s private chat: their next message counts as new again. */
        fun markRead(context: Context, username: String) {
            synchronized(LOCK) { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit(commit = true) { remove(DM + username) } }
        }

        /** Prefs key and notification tag prefix of a game's offer to end it, or with [edit] of its request for edit mode. */
        fun prefixOf(edit: Boolean) = if (edit) EDIT else END

        /**
         * Remembers the offer to end game [gameId] (with [edit]: to allow edit mode in it) the user has to answer, by its
         * expiry [expiresAt] (null: none); true if there is one and it was not known yet. One memory for the socket's notice
         * and this check: each offer is told once.
         */
        private fun newEndOffer(context: Context, gameId: String, expiresAt: Long?, edit: Boolean): Boolean = synchronized(LOCK) {
            val key = prefixOf(edit) + gameId
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val known = prefs.getLong(key, 0).takeIf { it != 0L }
            // logged out meanwhile: stop() cleared the prefs
            if (AppSettings.tokens.tokens == null || known == expiresAt) return false
            prefs.edit(commit = true) { if (expiresAt != null) putLong(key, expiresAt) else remove(key) }
            // answered, taken back or dropped: its notification has nothing left to open
            // shortcut: a push shown while the app was closed is not known here and stays until tapped; cancel on every null if that bothers
            if (expiresAt == null) Notifications.cancel(context, Notifications.BATTLE, key)
            expiresAt != null
        }

        /**
         * [game] as the server tells it now: each offer of another player that [me] has to answer is remembered
         * ([newEndOffer]) and, with [show], told once by a notification; a tap opens the game, where it is answered.
         * [me]'s own request for edit mode is remembered too, to tell once that all have accepted it: the server pushes
         * that only to a device without a connection.
         */
        fun tellOffers(context: Context, game: GameInfoDto, me: String, show: Boolean, silent: Boolean = false) {
            val name = game.title ?: game.gameName
            val toAnswer = LobbyLists.offersToAnswer(game, me)
            for (edit in listOf(false, true)) {
                val offer = toAnswer.find { it.edit == edit }
                if (newEndOffer(context, game.id, offer?.expiresAt, edit) && offer != null && show) {
                    Notifications.show(context, Notifications.BATTLE, prefixOf(edit) + game.id, LobbyLists.endOfferText(offer, me), "$name: tap to answer", game.id, silent)
                }
            }
            val asking = game.editOffer?.by == me
            if (flagChanged(context, ASKED + game.id, asking) && !asking && game.editAutoAccept && show) {
                Notifications.show(context, Notifications.BATTLE, EDIT + game.id, "Edit mode is allowed now", name, game.id, silent)
            }
        }

        /** Remembers whether the user is [invited] to lobby game [gameId]; true if they are and this was not known yet. */
        fun newInvitation(context: Context, gameId: String, invited: Boolean): Boolean = flagChanged(context, INVITE + gameId, invited) && invited

        /** Remembers flag [key] as [on]; true if that is new. */
        private fun flagChanged(context: Context, key: String, on: Boolean): Boolean = synchronized(LOCK) {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            // logged out meanwhile: stop() cleared the prefs
            if (AppSettings.tokens.tokens == null || prefs.contains(key) == on) return false
            prefs.edit(commit = true) { if (on) putBoolean(key, true) else remove(key) }
            true
        }

        /** Debug menu: one check now. */
        fun checkNow(context: Context) {
            WorkManager.getInstance(context).enqueue(OneTimeWorkRequestBuilder<TurnCheckWorker>().build())
        }
    }
}
