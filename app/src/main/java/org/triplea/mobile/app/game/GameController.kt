package org.triplea.mobile.app.game

import android.net.ConnectivityManager
import android.util.Log
import games.strategy.engine.GameOverException
import games.strategy.engine.data.GameData
import games.strategy.engine.data.GamePlayer
import games.strategy.engine.data.MoveDescription
import games.strategy.engine.data.ProductionRule
import games.strategy.engine.data.RepairRule
import games.strategy.engine.data.Resource
import games.strategy.engine.data.Territory
import games.strategy.engine.data.Unit
import games.strategy.triplea.Constants
import games.strategy.triplea.Properties
import games.strategy.triplea.attachments.PlayerAttachment
import games.strategy.triplea.attachments.TerritoryAttachment
import games.strategy.triplea.delegate.EditDelegate
import games.strategy.triplea.delegate.GameStepPropertiesHelper
import games.strategy.triplea.delegate.Matches
import games.strategy.triplea.delegate.TechTracker
import games.strategy.triplea.delegate.TechnologyDelegate
import games.strategy.triplea.delegate.battle.ScrambleLogic
import games.strategy.triplea.delegate.data.TechResults
import games.strategy.triplea.delegate.data.TechRoll
import org.triplea.util.Tuple
import games.strategy.triplea.attachments.PoliticalActionAttachment
import games.strategy.triplea.attachments.UserActionAttachment
import games.strategy.triplea.delegate.DiceRoll
import games.strategy.triplea.delegate.remote.IPoliticsDelegate
import games.strategy.triplea.delegate.remote.IEditDelegate
import games.strategy.triplea.delegate.remote.IUserActionDelegate
import games.strategy.triplea.delegate.Die
import games.strategy.triplea.delegate.battle.IBattle
import games.strategy.triplea.delegate.data.BattleListing
import games.strategy.triplea.delegate.data.CasualtyDetails
import games.strategy.triplea.delegate.data.CasualtyList
import games.strategy.triplea.delegate.data.FightBattleDetails
import games.strategy.triplea.ui.PlaceData
import java.nio.file.Path
import java.util.Optional
import java.util.UUID
import java.util.concurrent.CancellationException
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import org.triplea.mobile.app.AppServices
import org.triplea.mobile.app.online.OnlineSession
import org.triplea.mobile.app.online.Social
import org.triplea.mobile.online.client.GameConnection
import org.triplea.mobile.online.client.LOAD_FAILED
import org.triplea.mobile.online.client.ServerApi
import org.triplea.mobile.protocol.GameInfoDto
import kotlin.concurrent.thread
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import org.triplea.java.collections.IntegerMap
import org.triplea.mobile.GameEventListener
import org.triplea.mobile.HumanPlayerUiAdapter
import org.triplea.mobile.LocalGameSession
import org.triplea.mobile.online.UndoRequest
import org.triplea.mobile.MobileEngine
import org.triplea.mobile.PlayerKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.triplea.mobile.app.AppSettings
import org.triplea.mobile.app.Haptics
import org.triplea.mobile.app.sound.SoundPlayer
import org.triplea.sound.SoundPath
import games.strategy.engine.data.GameStep
import org.triplea.mobile.forum.Http
import org.triplea.mobile.forum.MartiDice
import org.triplea.mobile.forum.NodeBbClient
import org.triplea.mobile.forum.PbfPost
import org.triplea.mobile.forum.PbfProperties
import org.triplea.mobile.forum.PbfTurn
import org.triplea.mobile.app.forum.ForumSaves
import games.strategy.triplea.delegate.remote.IAbstractForumPosterDelegate
import games.strategy.triplea.ui.history.HistoryLog

/** Round, step and active player as shown in the top bar. */
data class GameStatus(
    val round: Int = 0,
    val stepName: String = "",
    val stepDisplayName: String = "",
    val playerName: String = "",
    val isHumanTurn: Boolean = false,
)

/** What the UI shows for the battle currently being fought. */
/** What each side lost in one round of a battle. */
data class RoundLosses(val round: Int, val attackerLost: List<Unit> = emptyList(), val defenderLost: List<Unit> = emptyList())

data class BattleState(
    val id: UUID,
    val title: String,
    val territory: String,
    val attacker: String,
    val defender: String,
    val type: IBattle.BattleType,
    val attackingUnits: List<Unit>,
    val defendingUnits: List<Unit>,
    val steps: List<String> = emptyList(),
    val currentStep: String = "",
    val log: List<String> = emptyList(),
    val lastDice: List<Int> = emptyList(),
    val lastDiceHitFlags: List<Boolean> = emptyList(),
    val lastDiceHits: Int = 0,
    /** The step the last dice belong to, e.g. "Germans fire". */
    val diceStep: String = "",
    /** Who rolled the last dice: the attacker's or the defender's name. */
    val lastDiceSide: String = "",
    /**
     * Each side's dice of the current round (by attacker or defender name), grouped by the strength they were rolled at:
     * (value, hit) pairs. Both stay until the next round, so the attacker's dice are still seen after the defender rolls.
     */
    val diceThisRound: Map<String, Map<Int, List<Pair<Int, Boolean>>>> = emptyMap(),
    /** Battle round, counted from the first step of the step list. */
    val round: Int = 1,
    val lastCasualties: List<Unit> = emptyList(),
    val lastCasualtyPlayer: String = "",
    /** Every unit lost so far, by round, so the window can show a tally under each side. */
    val lossesByRound: List<RoundLosses> = emptyList(),
    /**
     * Units chosen as casualties that are still on the front line: they fire back this round
     * and only leave when the engine removes them, so their dice are seen before they vanish.
     */
    val dying: List<Unit> = emptyList(),
    /** The sides that have rolled their dice in the current round; cleared when a new round starts. */
    val firedThisRound: Set<String> = emptySet(),
    val ended: Boolean = false,
    val endMessage: String = "",
) {
    /** Records [units] as lost by [player] in the current round; units already recorded are skipped. */
    fun withLosses(player: String, units: Collection<Unit>): BattleState {
        val known = lossesByRound.flatMap { it.attackerLost + it.defenderLost }.toHashSet()
        val fresh = units.filter { it !in known }
        if (fresh.isEmpty()) return this
        val attackerSide = player == attacker
        val current = lossesByRound.lastOrNull()?.takeIf { it.round == round } ?: RoundLosses(round)
        val updated = if (attackerSide) current.copy(attackerLost = current.attackerLost + fresh) else current.copy(defenderLost = current.defenderLost + fresh)
        val rest = if (lossesByRound.lastOrNull()?.round == round) lossesByRound.dropLast(1) else lossesByRound
        return copy(lossesByRound = rest + updated)
    }
}

/**
 * The game as it stands, to post to its thread at any time: the nation on turn, round and turn so
 * far; with a [question] (and its [screenshot]) when the opponent is asked to decide something.
 */
data class ManualForumPost(
    val player: String,
    val round: Int,
    val summary: String,
    val thread: NodeBbClient.GameThread,
    val question: String = "",
    val screenshot: Path? = null,
) {
    companion object {
        /** Desktop's title for it, which the forum games list reads as a turn too. */
        const val STEP_TITLE = "Manual Gamesave Post"
    }
}

/** Non-blocking notifications for the user (errors, messages from the engine). */
data class UiMessage(val title: String, val text: String, val isError: Boolean = false, val images: List<Path> = emptyList())

/** How a game ended: the server's or engine's sentence, the winning nations (empty for none), an abort, or a replay's end. */
data class GameResult(val message: String, val winners: List<String>, val aborted: Boolean, val replay: Boolean = false)

/**
 * Owns the running game and bridges the engine's blocking questions to the Compose UI. The engine
 * calls the [HumanPlayerUiAdapter] methods on its own thread; each one publishes a [UiRequest] and
 * waits until the UI answers it.
 */
object GameController : HumanPlayerUiAdapter(), GameEventListener {
    private const val TAG = "GameController"

    @Volatile
    var session: GameSession? = null
        private set

    val gameData: GameData? get() = session?.gameData

    /**
     * A game on this device that starting another one would end for good: never without asking. Not so a replay, a finished
     * game, an online game (the server has it) and a forum save only looked at.
     */
    val localGameRunning: Boolean get() = session is LocalSession && !watching && _gameOver.value == null

    private val _pending = MutableStateFlow<UiRequest<*>?>(null)
    val pending = _pending.asStateFlow()

    private val _status = MutableStateFlow(GameStatus())
    val status = _status.asStateFlow()

    private val _battle = MutableStateFlow<BattleState?>(null)
    val battle = _battle.asStateFlow()

    private val _messages = MutableSharedFlow<UiMessage>(extraBufferCapacity = 64)
    val messages = _messages.asSharedFlow()

    private val _dataVersion = MutableStateFlow(0)
    val dataVersion = _dataVersion.asStateFlow()

    private val _gameOver = MutableStateFlow<GameResult?>(null)
    val gameOver = _gameOver.asStateFlow()

    /** A move an AI nation just made, for the map to follow. */
    class AiMove(val player: String, val units: List<Unit>, val route: List<String>)

    private val _aiMoves = MutableSharedFlow<AiMove>(extraBufferCapacity = 64)
    val aiMoves = _aiMoves.asSharedFlow()

    override fun unitsMoved(player: GamePlayer, units: Collection<Unit>, route: List<Territory>) {
        if (isHuman(player) || route.size < 2) return
        _aiMoves.tryEmit(AiMove(player.name, units.toList(), route.map { it.name }))
    }

    private val humanPlayers = mutableSetOf<String>()

    /** Whether the nation is played by a person on this device. */
    fun isHumanPlayer(name: String): Boolean = humanPlayers.contains(name)

    /** The nations played on this device: empty for a spectator and a replay. */
    val humanNations: Set<String> get() = humanPlayers.toSet()

    /** Parses and starts a new game. Call from a background thread. */
    /** The game XML the running game was started from; null when it was loaded from a save. */
    @Volatile
    var gameXmlPath: Path? = null
        private set

    fun startNewGame(gameXml: Path, kinds: Map<String, PlayerKind>): GameSession {
        gameXmlPath = gameXml
        val data = MobileEngine.parseGame(gameXml).orElseThrow {
            IllegalStateException("Could not parse game: $gameXml")
        }
        return startSession(data, kinds)
    }

    /** Loads a save game and continues it. Call from a background thread. */
    fun loadGame(saveFile: Path, kinds: Map<String, PlayerKind>): GameSession {
        val data = MobileEngine.loadSaveGame(saveFile).orElseThrow {
            IllegalStateException("Could not load save game: $saveFile")
        }
        return startSession(data, kinds, fromSave = true)
    }

    /** Whether the running session was started from a save game rather than a fresh game. */
    @Volatile
    var startedFromSave: Boolean = false
        private set

    /** The forum thread of a play-by-forum game, null for a local game. */
    @Volatile
    var forumThread: NodeBbClient.GameThread? = null
        private set

    /** The nations played since the forum game was opened; the posted summary covers them all. */
    private val forumNations = LinkedHashSet<GamePlayer>()

    /** A save shown without playing it: the game loop never runs, nothing is rolled or posted. */
    @Volatile
    var watching: Boolean = false
        private set

    /**
     * Stops the running game and clears the per-game state; every start path calls it first. [forumThread]
     * is the forum game's thread, [watching] a save shown without playing it.
     */
    private fun resetForNewGame(
        fromSave: Boolean,
        humans: Collection<String>,
        forumThread: NodeBbClient.GameThread? = null,
        watching: Boolean = false,
    ) {
        quit()
        this.watching = watching
        startedFromSave = fromSave
        humanPlayers.clear()
        humanPlayers += humans
        this.forumThread = forumThread
        forumNations.clear()
        _gameOver.value = null
        _battle.value = null
        _status.value = GameStatus()
        lastPhaseSoundPlayer = null
    }

    /** Opens a save to look at (map, history) without playing any nation. Call from a background thread. */
    fun watchSave(data: GameData, forumThread: NodeBbClient.GameThread?): LocalGameSession {
        resetForNewGame(fromSave = true, humans = emptyList(), forumThread = forumThread, watching = true)
        // nobody plays: the loop is not started, so no nation is ever asked or run
        val newSession = LocalGameSession.create(data, data.playerList.players.associate { it.name to PlayerKind.AI_NONE }, this, this)
        newSession.addChangeListener { _dataVersion.value = _dataVersion.value + 1 }
        session = LocalSession(newSession)
        updateStatus(data)
        return newSession
    }

    fun startSession(
        data: GameData,
        kinds: Map<String, PlayerKind>,
        fromSave: Boolean = false,
        forumThread: NodeBbClient.GameThread? = null,
    ): GameSession {
        resetForNewGame(fromSave, kinds.filterValues { it == PlayerKind.HUMAN }.keys, forumThread)
        if (forumThread != null) {
            // desktop's names and types, so a desktop opponent posts to the same thread
            data.properties.set(PbfProperties.FORUM_NAME, forumThread.forum().posterName)
            data.properties.set(PbfProperties.TOPIC_ID, forumThread.topicId())
        }
        val newSession = LocalGameSession.create(data, kinds, this, this)
        val email1 = data.properties.get(PbfProperties.DICE_EMAIL_1, "")
        if (forumThread != null && email1.isNotBlank()) {
            val email2 = data.properties.get(PbfProperties.DICE_EMAIL_2, "")
            newSession.serverGame.setRandomSource(MartiDice(Http.real(true), email1, email2) { ask(DiceFailedRequest(it ?: "")) })
        }
        newSession.addChangeListener { _dataVersion.value = _dataVersion.value + 1 }
        val wrapped = LocalSession(newSession)
        session = wrapped
        updateStatus(data)
        newSession.start()
        startWatchdog()
        SoundPlayer.play(SoundPath.CLIP_GAME_START, null, newSession.resourceLoader)
        return wrapped
    }

    /**
     * Shows [data], the final save of a finished online game, read-only: the game screen opens its history
     * replay from the start. Call from a background thread; throws when the map is not installed.
     */
    fun startReplay(data: GameData) {
        // as a save with no human here: the screen's auto replay then starts at the first event
        resetForNewGame(true, emptyList())
        val replay = ReplaySession(data)
        session = replay
        updateStatus(data)
        _gameOver.value = GameResult("Replay of a finished game", emptyList(), aborted = false, replay = true)
        _dataVersion.value = _dataVersion.value + 1
    }

    /** Why the online game is not connected right now (shown as a banner); null when connected or local. */
    private val _onlineState = MutableStateFlow<String?>(null)
    val onlineState = _onlineState.asStateFlow()

    /**
     * Joins the server's game [game] as the seats of user [me]. Call from a background thread: it
     * waits until the first copy of the game is loaded and throws when that fails. With [spectate] the
     * game is watched read-only: the server sends no questions, so [pending] stays empty.
     */
    fun startOnline(api: ServerApi, game: GameInfoDto, me: String, spectate: Boolean = false): OnlineSession {
        resetForNewGame(false, game.seats.filter { it.username == me }.map { it.nation })
        val firstCopy = CompletableFuture<GameData>()
        lateinit var online: OnlineSession
        online = OnlineSession(api, game.id, this, this, object : GameConnection.Listener {
            override fun copyChanged(data: GameData, version: Long) {
                if (session !== online) return
                _dataVersion.value = _dataVersion.value + 1
                updateStatus(data)
                firstCopy.complete(data)
            }

            // may come with nothing pending and more than once per drop: then a no-op. Until the next
            // CONNECTED no question is shown, so only a question of the dropped socket can be cancelled
            override fun questionCancelled() {
                synchronized(pendingLock) {
                    if (session !== online) return
                    questionsPaused = true
                    _pending.value?.cancel()
                }
            }

            // the server answered it (standing order or clock): close the dialog, unlike a drop the next question follows
            override fun questionExpired() {
                synchronized(pendingLock) {
                    if (session === online) _pending.value?.cancel()
                }
            }

            override fun connectionState(state: GameConnection.State, detail: String?) {
                if (session !== online) {
                    // replaced by a newer start (its quit closed this connection): end this start now
                    firstCopy.completeExceptionally(IllegalStateException("replaced by a newer start"))
                    return
                }
                if (state == GameConnection.State.CONNECTED) questionsPaused = false
                // the technical reason (a socket error with the server's address) is for the log, not for the player
                if (detail != null) Log.i(TAG, "Online game $state: $detail")
                val trouble = when {
                    state != GameConnection.State.RECONNECTING -> null
                    AppServices.appContext.getSystemService(ConnectivityManager::class.java).activeNetwork == null -> "No network"
                    detail?.startsWith(LOAD_FAILED) == true -> detail.replaceFirstChar(Char::uppercase)
                    // not "server not reachable": it may have answered, e.g. that it is restarting
                    else -> "No connection to the server"
                }
                val text = when (state) {
                    GameConnection.State.CONNECTED -> null
                    GameConnection.State.CONNECTING -> "Connecting..."
                    GameConnection.State.RECONNECTING -> if (firstCopy.isDone) "$trouble, reconnecting..." else trouble
                    GameConnection.State.UPDATE_REQUIRED -> "Please update the app"
                    GameConnection.State.CLOSED -> "Disconnected" + (detail?.let { ": $it" } ?: "")
                }
                _onlineState.value = text
                // before the first copy any trouble ends the start: the online screen shows it, no endless spinner
                if (text != null && state != GameConnection.State.CONNECTING) firstCopy.completeExceptionally(IllegalStateException(text))
            }
        }, spectating = spectate)
        session = online
        online.connection.open()
        // the app left the screen while this start ran: it connects on return (Social.foreground), within the wait below
        Social.pauseIfAway(online.connection)
        try {
            firstCopy.get(START_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            online.mapData // fails here when the map is not installed
        } catch (e: Exception) {
            // a start replaced by a newer one (double tap) must not stop the game that replaced it
            if (session === online) quit() else online.stop()
            val cause = (e as? ExecutionException)?.cause ?: e
            throw IllegalStateException(if (e is TimeoutException) "The server did not send the game" else cause.message ?: cause.javaClass.simpleName, cause)
        }
        return online
    }

    private const val START_TIMEOUT_SECONDS = 60L

    /** Online: set from a connection drop until the next CONNECTED; questions of the dropped socket are refused meanwhile. */
    @Volatile
    private var questionsPaused = false
    private val pendingLock = Any()

    fun quit() {
        _onlineState.value = null
        questionsPaused = false
        watchdogJob?.cancel()
        _aiThinkingSeconds.value = 0
        gameXmlPath = null
        // no session, nothing watched: the screens read this field between a quit and the next start
        watching = false
        SoundPlayer.stopAll()
        val current = session ?: return
        session = null
        // before the cancel: what the game loop throws from here on is the quit, not an engine error
        // (only a local game has a game loop on this device)
        (current as? LocalSession)?.local?.markStopping()
        _pending.value?.cancel()
        _pending.value = null
        // online close() does not block and must bump the generation before a new session starts:
        // a runner mid-download of the old game would otherwise reach the new session
        if (current is OnlineSession) {
            runCatching { current.stop() }
            return
        }
        // stopping waits for the game thread; that must never happen on the UI thread
        thread(name = "game-stop", isDaemon = true) { runCatching { current.stop() } }
    }

    fun saveGame(file: Path) {
        val current = session ?: return
        current.saveGame(file)
        writeStatusInfo(file)
    }

    /** A small sidecar so the load screen can show round, nation and game without opening the save. */
    private fun writeStatusInfo(file: Path) {
        val current = session ?: return
        runCatching {
            val status = _status.value
            val info = listOf(
                "round=${status.round}",
                "player=${status.playerName}",
                "step=${status.stepDisplayName}",
                "game=${current.gameData.gameName}",
                "map=${current.gameData.mapName}",
            ).joinToString(System.lineSeparator())
            java.nio.file.Files.write(infoFileFor(file), info.toByteArray(Charsets.UTF_8))
        }
    }

    /** The load screen's sidecar for a save not written here (a forum download), read from its game data. */
    fun writeSaveInfo(save: Path, data: GameData) {
        runCatching {
            val info = data.acquireReadLock().use {
                val step = data.sequence.step
                listOf(
                    "round=${data.sequence.round}",
                    "player=${step?.playerId?.name.orEmpty()}",
                    "step=${step?.displayName ?: step?.name.orEmpty()}",
                    "game=${data.gameName}",
                    "map=${data.mapName}",
                ).joinToString(System.lineSeparator())
            }
            java.nio.file.Files.write(infoFileFor(save), info.toByteArray(Charsets.UTF_8))
        }
    }

    /** The sidecar next to a save: "name.tsvg" -> "name.tsvg.info". */
    fun infoFileFor(save: Path): Path = save.resolveSibling(save.fileName.toString() + ".info")

    fun isHuman(player: GamePlayer?): Boolean = player != null && humanPlayers.contains(player.name)

    private fun updateStatus(data: GameData) {
        val step = data.sequence.step
        _status.value = GameStatus(
            round = data.sequence.round,
            stepName = step.name ?: "",
            stepDisplayName = step.displayName ?: step.name ?: "",
            playerName = step.playerId?.name ?: "",
            isHumanTurn = isHuman(step.playerId),
        )
    }

    private fun <T> ask(request: UiRequest<T>): T {
        if (session?.isGameOver != false) {
            throw GameOverException("game is over")
        }
        synchronized(pendingLock) {
            if (questionsPaused) throw GameOverException("connection dropped")
            _pending.value = request
        }
        try {
            return request.result.get()
        } catch (e: ExecutionException) {
            // online undo: the UI fails the pending move/placement with UndoRequest for the client to send
            (e.cause as? UndoRequest)?.let { throw it }
            throw GameOverException("game stopped while waiting for user input", e)
        } catch (e: CancellationException) {
            throw GameOverException("game stopped while waiting for user input", e)
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            throw GameOverException("game thread interrupted", e)
        } finally {
            _pending.compareAndSet(request, null)
        }
    }

    // ---- HumanPlayerUi -------------------------------------------------------------------------

    override fun playSound(clipName: String, player: GamePlayer?) {
        val loader = session?.resourceLoader ?: return
        SoundPlayer.play(clipName, player?.name, loader)
    }

    private var lastPhaseSoundPlayer: String? = null

    /** The client side sounds the desktop plays at the start of a human phase. */
    private fun playPhaseSound(player: GamePlayer, stepName: String) {
        val loader = session?.resourceLoader ?: return
        if (lastPhaseSoundPlayer != player.name) {
            lastPhaseSoundPlayer = player.name
            SoundPlayer.play(SoundPath.CLIP_REQUIRED_YOUR_TURN_SERIES, player.name, loader)
        }
        val clip = when {
            GameStep.isPurchaseOrBidStepName(stepName) -> SoundPath.CLIP_PHASE_PURCHASE
            GameStep.isMoveStepName(stepName) ->
                if (stepName.contains("NonCombat", ignoreCase = true)) SoundPath.CLIP_PHASE_MOVE_NONCOMBAT else SoundPath.CLIP_PHASE_MOVE_COMBAT
            GameStep.isBattleStepName(stepName) -> SoundPath.CLIP_PHASE_BATTLE
            GameStep.isPlaceStepName(stepName) -> SoundPath.CLIP_PHASE_PLACEMENT
            GameStep.isPoliticsStepName(stepName) -> SoundPath.CLIP_PHASE_POLITICS
            GameStep.isUserActionsStepName(stepName) -> SoundPath.CLIP_PHASE_USER_ACTIONS
            GameStep.isTechStepName(stepName) -> SoundPath.CLIP_PHASE_TECHNOLOGY
            GameStep.isEndTurnStepName(stepName) -> SoundPath.CLIP_PHASE_END_TURN
            else -> null
        }
        if (clip != null) SoundPlayer.play(clip, player.name, loader)
    }

    override fun startPhase(player: GamePlayer, stepName: String) {
        playPhaseSound(player, stepName)
        gameData?.let { updateStatus(it) }
    }

    override fun getPurchase(
        player: GamePlayer,
        bid: Boolean,
        keepCurrentPurchase: Boolean,
    ): Optional<IntegerMap<ProductionRule>> = ask(PurchaseRequest(player, bid))

    override fun getMove(
        player: GamePlayer,
        nonCombat: Boolean,
        stepName: String,
    ): Optional<MoveDescription> = ask(MoveRequest(player, nonCombat, stepName))

    override fun chooseBattle(
        player: GamePlayer,
        battles: BattleListing,
    ): Optional<FightBattleDetails> = ask(BattleRequest(player, battles))

    override fun getPlacement(player: GamePlayer, bid: Boolean): Optional<PlaceData> =
        ask(PlaceRequest(player, bid))

    override fun waitForEndTurn(player: GamePlayer) {
        val thread = forumThread
        val data = gameData
        if (thread != null && data != null) {
            // as desktop: no post for a step marked so, nor again for a turn already posted
            val posted = (data.sequence.step.delegate as? IAbstractForumPosterDelegate)?.hasPostedTurnSummary == true
            if (!posted && !GameStepPropertiesHelper.isSkipPosting(data)) {
                // edit mode would travel in the save to the next player (desktop leaves it on): off
                // before the summary, so "Turning off Edit Mode" is part of the posted turn
                if (EditDelegate.getEditMode(data.properties)) {
                    // a forum game is always a local one
                    (session as? LocalSession)?.local?.getRemoteDelegate("edit", IEditDelegate::class.java)?.setEditMode(false)
                }
                // only nations played here: a loaded save starts at the opponent's posted end turn
                forumNations += player
                val (round, summary, nextAlly) = data.acquireReadLock().use {
                    Triple(
                        data.sequence.round,
                        HistoryLog().apply { printFullTurn(data, false, forumNations) }.toString(),
                        PbfTurn.nextAlly(data, player, data.sequence.stepIndex).map { it.name }.orElse(null),
                    )
                }
                ask(ForumTurnRequest(player, round, summary, thread, forumNations.map { it.name }, nextAlly))
                return
            }
        }
        ask(EndTurnRequest(player))
    }

    /**
     * Marks the turn posted and saves it under desktop's name, as desktop does before it posts, so
     * whoever loads the save goes on at once. Call from a background thread.
     */
    fun saveForumTurn(request: ForumTurnRequest): Path {
        checkNotNull(gameData) { "No game running" }
        val file = forumTurnFile(request)
        markPosted(true)
        try {
            saveFresh(file)
        } catch (e: Exception) {
            markPosted(false)
            throw e
        }
        ForumSaves.record(file, request.thread)
        // a forum game keeps only its newest save; this turn replaces the older ones
        ForumSaves.keepOnly(file, keepUnsent = false)
        return file
    }

    /**
     * Gives up sending for now: the turn's save is written again unmarked, so opening it later
     * (load screen) shows the review again. Throws when it cannot be saved: the file still says posted
     * then, and leaving the game would lose the turn. Call from a background thread.
     */
    fun unsendForumTurn(request: ForumTurnRequest) {
        val file = forumTurnFile(request)
        markPosted(false)
        saveFresh(file)
        ForumSaves.recordUnsent(file, request.thread)
    }

    /**
     * The post desktop's "Post PBEM/PBF Gamesave" makes: the nation whose step it is (or the
     * null player between turns), the round and the whole turn so far. Null outside a played forum game.
     */
    fun manualForumPost(): ManualForumPost? {
        val thread = forumThread ?: return null
        val data = gameData ?: return null
        if (watching) return null
        return data.acquireReadLock().use {
            val player = data.sequence.step?.playerId ?: data.playerList.nullPlayer
            val summary = HistoryLog().apply { printFullTurn(data, true, GameStepPropertiesHelper.getTurnSummaryPlayers(data)) }.toString()
            ManualForumPost(player.name, data.sequence.round, summary, thread)
        }
    }

    /** Saves the game as it stands under desktop's name, unmarked: the turn goes on. Call from a background thread. */
    fun saveManualForumPost(post: ManualForumPost): Path {
        val file = MobileEngine.getSaveGamesFolder().resolve(PbfPost.saveName(post.thread.topicId(), post.round, post.player))
        saveFresh(file)
        ForumSaves.record(file, post.thread)
        ForumSaves.keepOnly(file, keepUnsent = false)
        return file
    }

    /**
     * Saves to the file or throws: the engine only logs a save it could not make (the game busy for
     * 12 s), and an older file of the name would then be posted as if it were this one. The older file
     * stays until the new one is complete.
     */
    private fun saveFresh(file: Path) {
        val fresh = file.resolveSibling("${file.fileName}.new")
        java.nio.file.Files.deleteIfExists(fresh)
        session?.saveGame(fresh)
        check(java.nio.file.Files.exists(fresh)) { "The game could not be saved just now; try again." }
        java.nio.file.Files.move(fresh, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING)
        writeStatusInfo(file)
    }

    private fun forumTurnFile(request: ForumTurnRequest): Path = MobileEngine.getSaveGamesFolder()
        .resolve(PbfPost.saveName(request.thread.topicId(), request.round, request.player.name))

    private fun markPosted(posted: Boolean) {
        (gameData?.sequence?.step?.delegate as? IAbstractForumPosterDelegate)?.setHasPostedTurnSummary(posted)
    }

    override fun notifyError(error: String) {
        Log.w(TAG, "Engine error: $error")
        _messages.tryEmit(UiMessage("Error", error, isError = true))
    }

    override fun notifyMessage(message: String, title: String) = message(title, message)

    override fun confirm(title: String, question: String): Boolean =
        ask(ConfirmRequest(title, question))

    override fun confirmInBattle(territory: Territory, title: String, question: String): Boolean =
        ask(ConfirmRequest(title, question, territory = territory.name))

    override fun selectUnitsInBattle(
        territory: Territory,
        candidates: Collection<Unit>,
        title: String,
        message: String,
        max: Int,
    ): Collection<Unit> {
        if (candidates.isEmpty()) return emptyList()
        return ask(SelectUnitsRequest(candidates.toList(), title, message, max, territory = territory.name))
    }

    override fun selectCasualties(
        selectFrom: Collection<Unit>,
        dependents: Map<Unit, Collection<Unit>>,
        count: Int,
        message: String,
        dice: DiceRoll?,
        hit: GamePlayer,
        defaultCasualties: CasualtyList,
        battleId: UUID,
        allowMultipleHitsPerUnit: Boolean,
    ): CasualtyDetails {
        if (count <= 0 || selectFrom.isEmpty() || AppSettings.current.autoDefaultCasualties) {
            return CasualtyDetails(defaultCasualties, true)
        }
        return ask(
            CasualtyRequest(
                battleId,
                selectFrom.toList(),
                count,
                message,
                dice,
                hit,
                defaultCasualties,
                allowMultipleHitsPerUnit,
                EditDelegate.getEditMode(hit.data.properties),
            )
        )
    }

    override fun selectTerritory(
        candidates: Collection<Territory>,
        title: String,
        message: String,
        noneAllowed: Boolean,
    ): Territory? {
        if (candidates.isEmpty()) return null
        return ask(SelectTerritoryRequest(candidates.toList(), title, message, noneAllowed)).orElse(null)
    }

    override fun selectUnits(
        candidates: Collection<Unit>,
        title: String,
        message: String,
        max: Int,
    ): Collection<Unit> {
        if (candidates.isEmpty()) return emptyList()
        return ask(SelectUnitsRequest(candidates.toList(), title, message, max))
    }

    override fun retreatQuery(
        battleId: UUID,
        submerge: Boolean,
        battleTerritory: Territory,
        possibleTerritories: Collection<Territory>,
        message: String,
    ): Optional<Territory> {
        if (possibleTerritories.isEmpty()) return Optional.empty()
        return ask(RetreatRequest(battleId, battleTerritory, possibleTerritories.toList(), message, submerge))
    }

    override fun getPoliticalActionChoice(
        player: GamePlayer,
        firstRun: Boolean,
        delegate: IPoliticsDelegate,
    ): PoliticalActionAttachment? {
        val actions = runCatching { delegate.validActions.toList() }.getOrDefault(emptyList())
        if (actions.isEmpty()) return null
        return ask(PoliticsRequest(player, actions, firstRun)).orElse(null)
    }

    override fun getUserActionChoice(
        player: GamePlayer,
        firstRun: Boolean,
        delegate: IUserActionDelegate,
    ): UserActionAttachment? {
        val actions = runCatching { delegate.validActions.toList() }.getOrDefault(emptyList())
        if (actions.isEmpty()) return null
        return ask(UserActionRequest(player, actions, firstRun)).orElse(null)
    }

    // ---- the optional rules: technology, repairs, scramble, kamikaze, random start ------------

    override fun getTechRolls(player: GamePlayer): Optional<TechRoll> {
        val data = player.data
        val props = data.properties
        // the same conditions under which the desktop client offers the tech roll
        if (!Properties.getTechDevelopment(props)) return Optional.empty()
        if (!TerritoryAttachment.doWeHaveEnoughCapitalsToProduce(player, data.map)) return Optional.empty()
        if (TechnologyDelegate.getAvailableTechs(player, data.technologyFrontier).isEmpty()) return Optional.empty()
        val pus = player.resources.getQuantity(Constants.PUS)
        val cost = runCatching { TechTracker.getTechCost(player) }.getOrDefault(5).coerceAtLeast(1)
        val tokens = if (Properties.getWW2V3TechModel(props)) player.resources.getQuantity(Constants.TECH_TOKENS) else 0
        if (pus < cost && tokens <= 0) return Optional.empty()
        return ask(TechRequest(player))
    }

    override fun notifyTechResults(results: TechResults) {
        if (results.isError) {
            notifyError(results.errorString)
            return
        }
        val rolls = results.rolls ?: IntArray(0)
        val text = StringBuilder()
        if (rolls.isNotEmpty()) {
            // engine dice are 0 based
            text.append("Rolled ").append(rolls.joinToString(", ") { (it + 1).toString() })
            text.append(": ").append(results.hits).append(if (results.hits == 1) " hit." else " hits.")
        }
        val advances = results.advances.orEmpty()
        text.append(if (advances.isEmpty()) "\nNo new technology this turn." else "\nDiscovered: " + advances.joinToString(", ") + ".")
        _messages.tryEmit(UiMessage("Technology", text.toString().trim()))
    }

    override fun getRepair(
        player: GamePlayer,
        bid: Boolean,
        allowedPlayersToRepair: Collection<GamePlayer>,
    ): Optional<Map<Unit, IntegerMap<RepairRule>>> {
        val data = player.data
        val rules = player.repairFrontier?.rules?.toList().orEmpty()
        if (rules.isEmpty()) return Optional.empty()
        val owners = HashSet(allowedPlayersToRepair).also { it.add(player) }
        var damaged = Matches.unitIsOwnedByAnyOf(owners).and(Matches.unitHasTakenSomeBombingUnitDamage())
        if (GameStepPropertiesHelper.isOnlyRepairIfDisabled(data)) damaged = damaged.and(Matches.unitIsDisabled())
        val items = ArrayList<RepairItem>()
        for (territory in data.map.territories) {
            for (unit in territory.units) {
                if (!damaged.test(unit)) continue
                val rule = rules.firstOrNull { it.results.getInt(unit.type) > 0 } ?: continue
                items += RepairItem(unit, territory.name, rule, unit.unitDamage, rule.results.getInt(unit.type))
            }
        }
        if (items.isEmpty()) return Optional.empty()
        return ask(RepairRequest(player, items))
    }

    override fun scrambleUnitsQuery(
        player: GamePlayer,
        scrambleTo: Territory,
        possibleScramblers: Map<Territory, Tuple<Collection<Unit>, Collection<Unit>>>,
    ): Map<Territory, Collection<Unit>> {
        val options = possibleScramblers.entries.mapNotNull { (from, bases) ->
            val units = bases.second.toList()
            if (units.isEmpty()) return@mapNotNull null
            val max = runCatching { ScrambleLogic.getMaxScrambleCount(bases.first) }.getOrDefault(Int.MAX_VALUE)
            ScrambleOption(from, units, max.coerceIn(0, units.size))
        }.filter { it.max > 0 }.sortedBy { it.from.name }
        if (options.isEmpty()) return emptyMap()
        return ask(ScrambleRequest(player, scrambleTo, options))
    }

    override fun selectKamikazeSuicideAttacks(
        player: GamePlayer,
        possibleUnitsToAttack: Map<Territory, Collection<Unit>>,
        attackResourceToken: Resource,
        maxNumberOfAttacksAllowed: Int,
    ): Map<Territory, IntegerMap<Unit>> {
        val targets = possibleUnitsToAttack.entries
            .filter { it.value.isNotEmpty() }
            .sortedBy { it.key.name }
            .associate { it.key to it.value.toList() }
        if (targets.isEmpty() || maxNumberOfAttacksAllowed <= 0) return emptyMap()
        val attackValue = runCatching { PlayerAttachment.get(player)?.suicideAttackResources?.getInt(attackResourceToken) }.getOrNull() ?: 0
        return ask(KamikazeRequest(player, targets, attackResourceToken, attackValue, maxNumberOfAttacksAllowed))
    }

    override fun pickTerritoryAndUnits(
        player: GamePlayer,
        territoryChoices: List<Territory>,
        unitChoices: List<Unit>,
        unitsPerPick: Int,
    ): Tuple<Territory, Set<Unit>> {
        if (territoryChoices.isEmpty()) return super.pickTerritoryAndUnits(player, territoryChoices, unitChoices, unitsPerPick)
        return ask(PickTerritoryAndUnitsRequest(player, territoryChoices.toList(), unitChoices.toList(), unitsPerPick))
    }

    override fun confirmCasualties(battleId: UUID, message: String) {
        if (!AppSettings.current.pauseAfterCasualties) return
        val text = stripHtml(message).replace("Press space to continue", "").trim()
        ask(CasualtyNoticeRequest(battleId, text))
    }

    /** Slows a visible battle down so each step and dice roll can be seen. Runs on the game thread. */
    private fun battlePause() {
        val millis = AppSettings.current.battleStepPauseMillis
        val battle = _battle.value ?: return
        if (battle.ended) return
        // only battles a human takes part in are slowed down; AI-only battles must not stall AI turns
        if (!humanPlayers.contains(battle.attacker) && !humanPlayers.contains(battle.defender)) return
        if (millis > 0) {
            runCatching { Thread.sleep(millis.toLong()) }
        }
    }

    // ---- watchdog: seconds the current AI turn has been running, and a stack dump when it drags on
    private val _aiThinkingSeconds = MutableStateFlow(0)
    val aiThinkingSeconds = _aiThinkingSeconds.asStateFlow()
    private var watchdogJob: Job? = null
    private val watchdogScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private fun startWatchdog() {
        watchdogJob?.cancel()
        watchdogJob = watchdogScope.launch {
            var aiSince = 0L
            var lastDump = 0L
            var aiPlayer = ""
            while (true) {
                delay(1000)
                val current = session ?: break
                val aiTurn = !_status.value.isHumanTurn && _status.value.playerName.isNotBlank() && _pending.value == null
                if (!aiTurn) {
                    aiSince = 0L
                    aiPlayer = ""
                    _aiThinkingSeconds.value = 0
                    continue
                }
                val now = System.currentTimeMillis()
                // the clock is per nation: a new AI nation starts at zero
                if (aiSince == 0L || aiPlayer != _status.value.playerName) {
                    aiSince = now
                    aiPlayer = _status.value.playerName
                    lastDump = 0L
                }
                _aiThinkingSeconds.value = ((now - aiSince) / 1000).toInt()
                // every 30 s of one AI turn: where is the engine? (visible with adb logcat -s GameWatchdog)
                if (now - aiSince >= 30_000 && now - lastDump >= 30_000) {
                    lastDump = now
                    val thread = (current as? LocalSession)?.local?.gameThread
                    val trace = thread?.stackTrace?.take(25)?.joinToString("\n    at ") ?: "no game thread"
                    Log.w("GameWatchdog", "AI turn of ${_status.value.playerName} running ${_aiThinkingSeconds.value}s, step ${_status.value.stepName}; thread ${thread?.state}:\n    at $trace")
                }
            }
        }
    }

    // ---- GameEventListener ---------------------------------------------------------------------

    override fun message(title: String, message: String) {
        val text = stripHtml(message)
        val images = mapImages(message)
        // a message of only web or missing pictures would open an empty dialog
        if (text.isBlank() && images.isEmpty() && imgSrc.containsMatchIn(message)) return
        _messages.tryEmit(UiMessage(stripHtml(title), text, images = images))
    }

    /** Like desktop TripleADisplay: only for a nation a person plays on this device, and for none of [butNotThesePlayers]. */
    override fun messageToPlayers(
        playersToSendTo: Collection<GamePlayer>?,
        butNotThesePlayers: Collection<GamePlayer>?,
        title: String,
        message: String,
    ) {
        if (butNotThesePlayers.orEmpty().any(::isHuman) || playersToSendTo.orEmpty().none(::isHuman)) return
        message(title, message)
    }

    private val imgSrc = Regex("""<img[^>]*src\s*=\s*(?:"([^"]+)"|'([^']+)')""", RegexOption.IGNORE_CASE)

    /** The map pictures of a message's `<img>` tags, found in the map's doc/images like desktop LocalizeHtml; web links are left out. */
    private fun mapImages(html: String): List<Path> {
        val loader = session?.resourceLoader ?: return emptyList()
        return imgSrc.findAll(html)
            .map { it.groupValues[1].ifEmpty { it.groupValues[2] } }
            // web/data links (any scheme) and nothing outside the map folder
            .filterNot { ':' in it || it.startsWith("/") || it.split('/', '\\').contains("..") }
            .mapNotNull { loader.optionalResource("doc/images/$it").orElse(null) }
            .toList()
    }

    override fun gameEnded(message: String) = gameOver(GameResult(message, emptyList(), aborted = false))

    override fun gameEnded(message: String, winners: List<String>) = gameOver(GameResult(message, winners, aborted = false))

    override fun gameAborted(message: String) = gameOver(GameResult(message, emptyList(), aborted = true))

    private fun gameOver(result: GameResult) {
        // the server re-sends GameEnded on every reconnect of an ended game
        if (_gameOver.value != null) return
        // an open question was already cancelled by GameConnection: this runs on its question runner
        (session as? OnlineSession)?.gameEnded()
        // local games get the sound from the engine's EndRoundDelegate; online ends by resignation have none
        if (!result.aborted && session is OnlineSession) {
            session?.resourceLoader?.let { SoundPlayer.play(SoundPath.CLIP_GAME_WON, null, it) }
        }
        // the result dialog (GameScreen) shows it; the Continue question below already showed a local game's
        // victory text and the engine played its sound
        _gameOver.value = result
    }

    override fun continueAfterVictory(status: String, title: String): Boolean =
        ask(ConfirmRequest("Continue game? ($title)", stripHtml(status) + "\n\nDo you want to continue?"))

    override fun gameStepChanged(stepName: String, displayName: String, player: GamePlayer?, round: Int) {
        val previous = _status.value
        // a finished battle stays with its result until "Continue", as the desktop's "Press Space to Close", when a
        // player of this device fought in it; one only watched (AI or another device) must not linger as the game moves on
        _battle.value?.takeIf { it.ended && it.attacker !in humanPlayers && it.defender !in humanPlayers }?.let { _battle.value = null }
        if (AppSettings.current.vibrateOnTurn && isHuman(player) && !previous.isHumanTurn && previous.playerName.isNotBlank()) {
            Haptics.yourTurn()
        }
        _status.value = GameStatus(
            round = round,
            stepName = stepName,
            stepDisplayName = displayName,
            playerName = player?.name ?: "",
            isHumanTurn = isHuman(player),
        )
    }

    override fun battleStarted(
        battleId: UUID,
        location: Territory,
        battleTitle: String,
        attackingUnits: Collection<Unit>,
        defendingUnits: Collection<Unit>,
        attacker: GamePlayer,
        defender: GamePlayer,
        battleType: IBattle.BattleType,
    ) {
        if (!AppSettings.current.showAiBattles && !isHuman(attacker) && !isHuman(defender)) {
            // keep AI battles off screen; clear an older window so its log does not collect these dice
            _battle.value = null
            return
        }
        if (AppSettings.current.vibrateOnBattle && !_status.value.isHumanTurn && (isHuman(attacker) || isHuman(defender))) {
            Haptics.battle()
        }
        _battle.value = BattleState(
            id = battleId,
            title = battleTitle,
            territory = location.name,
            attacker = attacker.name,
            defender = defender.name,
            type = battleType,
            attackingUnits = attackingUnits.toList(),
            defendingUnits = defendingUnits.toList(),
        )
    }

    private fun updateBattle(battleId: UUID, update: (BattleState) -> BattleState) {
        val current = _battle.value ?: return
        if (current.id != battleId) return
        _battle.value = update(current)
    }

    override fun battleSteps(battleId: UUID, steps: List<String>) {
        updateBattle(battleId) {
            // the engine sends the step list again when a new round begins (it never announces
            // single steps of a normal battle); once both sides have fired, that is the next round
            val newRound = it.attacker in it.firedThisRound && it.defender in it.firedThisRound
            val gone = if (newRound) it.dying.toSet() else emptySet()
            it.copy(
                steps = steps,
                round = if (newRound) it.round + 1 else it.round,
                firedThisRound = if (newRound) emptySet() else it.firedThisRound,
                diceThisRound = if (newRound) emptyMap() else it.diceThisRound,
                attackingUnits = it.attackingUnits - gone,
                defendingUnits = it.defendingUnits - gone,
                dying = it.dying - gone,
            )
        }
    }

    override fun battleStep(battleId: UUID, step: String) {
        updateBattle(battleId) {
            // back at the first step of the list: a new battle round begins
            val newRound = it.steps.isNotEmpty() && step == it.steps.first() && it.currentStep.isNotBlank() && it.currentStep != step
            val gone = if (newRound) it.dying.toSet() else emptySet()
            it.copy(
                currentStep = step,
                round = if (newRound) it.round + 1 else it.round,
                firedThisRound = if (newRound) emptySet() else it.firedThisRound,
                diceThisRound = if (newRound) emptyMap() else it.diceThisRound,
                attackingUnits = it.attackingUnits - gone,
                defendingUnits = it.defendingUnits - gone,
                dying = it.dying - gone,
            )
        }
        battlePause()
    }

    override fun battleEnded(battleId: UUID, message: String) {
        updateBattle(battleId) {
            val gone = it.dying.toSet()
            it.copy(
                ended = true,
                endMessage = message,
                log = it.log + message,
                attackingUnits = it.attackingUnits - gone,
                defendingUnits = it.defendingUnits - gone,
                dying = emptyList(),
            )
        }
    }

    override fun diceRolled(dice: DiceRoll, stepName: String) {
        val current = _battle.value ?: return
        val values = (0 until dice.size()).map { dice.getDie(it).value + 1 }
        val hitFlags = (0 until dice.size()).map { dice.getDie(it).type == Die.DieType.HIT }
        val hits = dice.hits
        // the engine keeps the dice per strength ("rolled at"), which places them at the units on screen;
        // any strength, as maps with more than 12 dice sides roll at higher ones
        val byStrength = (0 until dice.size()).map { dice.getDie(it) }.filter { it.rolledAt >= 0 }
            .groupBy({ it.rolledAt }, { (it.value + 1) to (it.type == Die.DieType.HIT) })
        val side = when {
            stepName.startsWith(current.attacker) -> current.attacker
            stepName.startsWith(current.defender) -> current.defender
            else -> ""
        }
        _battle.value = current.copy(
            lastDice = values,
            lastDiceHitFlags = hitFlags,
            lastDiceHits = hits,
            diceStep = stepName,
            lastDiceSide = side,
            // a side may roll twice in a round (AA or first strike, then the rest): its dice add up
            diceThisRound = if (side.isBlank()) current.diceThisRound else {
                val earlier = current.diceThisRound[side].orEmpty()
                current.diceThisRound + (side to (earlier.keys + byStrength.keys).associateWith { earlier[it].orEmpty() + byStrength[it].orEmpty() })
            },
            firedThisRound = if (side.isNotBlank()) current.firedThisRound + side else current.firedThisRound,
            log = current.log + "$stepName: rolled ${values.joinToString(" ")} ($hits hits)",
        )
        battlePause()
    }

    override fun casualties(
        battleId: UUID,
        step: String,
        dice: DiceRoll?,
        player: GamePlayer,
        killed: Collection<Unit>,
        damaged: Collection<Unit>,
        dependents: Map<Unit, Collection<Unit>>,
    ) {
        updateBattle(battleId) {
            val text = buildString {
                append(player.name).append(": ")
                if (killed.isEmpty() && damaged.isEmpty()) {
                    append("no casualties")
                } else {
                    if (killed.isNotEmpty()) append("lost ").append(summarize(killed))
                    if (damaged.isNotEmpty()) {
                        if (killed.isNotEmpty()) append(", ")
                        append("damaged ").append(summarize(damaged))
                    }
                }
            }
            // the casualties of both sides stay on the line, marked, for the rest of the round; the
            // engine removes them all at the round's end (deadUnitNotification), the marks go with them
            it.withLosses(player.name, killed).copy(
                dying = it.dying + killed,
                log = it.log + text,
                lastCasualties = killed.toList() + damaged.toList(),
                lastCasualtyPlayer = player.name,
            )
        }
    }

    override fun unitsDied(
        battleId: UUID,
        player: GamePlayer,
        dead: Collection<Unit>,
        dependents: Map<Unit, Collection<Unit>>,
    ) {
        updateBattle(battleId) {
            it.withLosses(player.name, dead).copy(
                attackingUnits = it.attackingUnits - dead.toSet(),
                defendingUnits = it.defendingUnits - dead.toSet(),
                dying = it.dying - dead.toSet(),
                log = if (dead.isEmpty()) it.log else it.log + "${player.name} lost ${summarize(dead)}",
            )
        }
    }

    override fun unitsRetreated(battleId: UUID, retreating: Collection<Unit>) {
        updateBattle(battleId) {
            it.copy(
                attackingUnits = it.attackingUnits - retreating.toSet(),
                defendingUnits = it.defendingUnits - retreating.toSet(),
                log = it.log + "retreated ${summarize(retreating)}",
            )
        }
    }

    override fun retreat(shortMessage: String, message: String, step: String, player: GamePlayer) {
        // the desktop client shows this in its battle panel; here it goes into the battle log,
        // the front line already shows the units leaving. No pop-up.
        val current = _battle.value
        val text = stripHtml(shortMessage).ifBlank { stripHtml(message) }
        if (current != null && !current.ended) {
            updateBattle(current.id) { it.copy(log = it.log + text) }
        }
    }

    fun dismissBattle() {
        _battle.value = null
    }

    /** Engine messages are often HTML snippets meant for Swing labels. */
    fun stripHtml(text: String): String =
        text.replace(Regex("(?i)<br\\s*/?>"), "\n")
            .replace(Regex("(?i)</?p>"), "\n")
            .replace(Regex("<[^>]+>"), "")
            .replace("&nbsp;", " ")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&amp;", "&")
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()

    private fun summarize(units: Collection<Unit>): String =
        units.groupBy { it.type.name }.entries.joinToString(", ") { (type, list) -> "${list.size} $type" }
}
