package org.triplea.mobile.app.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.view.RoundedCorner
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.Bedtime as BedtimeOutlined
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.onConsumedWindowInsetsChanged
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.zIndex
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.em
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.triplea.map.game.notes.GameNotes
import androidx.compose.ui.unit.dp
import games.strategy.engine.data.GamePlayer
import games.strategy.engine.data.GameStep
import games.strategy.triplea.delegate.Matches
import games.strategy.triplea.delegate.NoPuEndTurnDelegate
import games.strategy.engine.data.ProductionRule
import games.strategy.engine.data.Territory
import games.strategy.triplea.attachments.TerritoryAttachment
import games.strategy.triplea.Properties
import games.strategy.engine.data.Unit
import games.strategy.triplea.ui.PlaceData
import java.util.Optional
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.triplea.mobile.HistoryView
import org.triplea.mobile.MobileEngine
import org.triplea.mobile.app.AppSettings
import org.triplea.mobile.app.online.LobbyLists
import org.triplea.mobile.app.online.OnlineSession
import org.triplea.mobile.app.online.Social
import org.triplea.mobile.app.online.TurnCheckWorker
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import org.triplea.mobile.app.OrientationMode
import org.triplea.mobile.app.game.BattleRequest
import org.triplea.mobile.app.game.resourceSummary
import org.triplea.mobile.app.game.DiceFailedRequest
import androidx.compose.ui.platform.LocalContext
import org.triplea.mobile.app.game.ForumTurnRequest
import org.triplea.mobile.app.forum.DiceFailedDialog
import org.triplea.mobile.app.forum.ForumSavePostDialog
import org.triplea.mobile.app.forum.captureScreen
import androidx.compose.runtime.CompositionLocalProvider
import org.triplea.mobile.app.forum.ForumTurnSheet
import org.triplea.mobile.app.game.ManualForumPost
import org.triplea.mobile.forum.NodeBbClient.GameThread
import org.triplea.mobile.app.game.BattleState
import org.triplea.mobile.app.game.BattleStrength
import org.triplea.mobile.app.game.BattleStrengths
import org.triplea.mobile.app.game.CasualtyNoticeRequest
import org.triplea.mobile.app.game.CasualtyRequest
import org.triplea.mobile.app.game.ConfirmRequest
import org.triplea.mobile.app.game.EditHelper
import org.triplea.mobile.app.game.EndTurnRequest
import org.triplea.mobile.app.game.GameController
import org.triplea.mobile.app.game.GameResult
import org.triplea.mobile.app.game.GameSession
import org.triplea.mobile.app.game.LocalSession
import org.triplea.mobile.app.game.HistoryBlock
import org.triplea.mobile.app.game.HistoryEvent
import org.triplea.mobile.app.game.MadeMove
import org.triplea.mobile.app.game.MapSnapshot
import org.triplea.mobile.app.game.MoveHelper
import org.triplea.mobile.app.game.MovePlan
import org.triplea.mobile.app.game.MoveRequest
import org.triplea.mobile.app.game.PlaceRequest
import org.triplea.mobile.app.game.PoliticsRequest
import org.triplea.mobile.app.game.UserActionRequest
import org.triplea.mobile.app.game.PurchaseRequest
import org.triplea.mobile.app.game.RetreatRequest
import org.triplea.mobile.app.game.ReplaySession
import org.triplea.mobile.app.game.SelectTerritoryRequest
import org.triplea.mobile.app.game.SelectUnitsRequest
import org.triplea.mobile.app.game.TechRequest
import org.triplea.mobile.app.game.RepairRequest
import org.triplea.mobile.app.game.ScrambleRequest
import org.triplea.mobile.app.game.KamikazeRequest
import org.triplea.mobile.app.game.PickTerritoryAndUnitsRequest
import org.triplea.mobile.app.game.TerritorySnapshot
import org.triplea.mobile.app.game.UiMessage
import org.triplea.mobile.app.game.UiRequest
import org.triplea.mobile.app.game.UnitStack
import org.triplea.mobile.app.render.ImageCache

private val SIDE_PANEL_WIDTH = 260.dp

/** An online step of the player without a question for this long says "Waiting for the server…". */
private const val SERVER_QUIET_MS = 3_000L

/**
 * The game screen. The map fills the screen; everything else floats on top of it: a status line at
 * the top left, the phase actions at the bottom right, the territory status line at the bottom, the
 * battle window while a battle is fought. An optional details panel (right in landscape, below in
 * portrait) can be toggled by the user.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(onQuit: () -> kotlin.Unit, onOpenForum: (GameThread) -> kotlin.Unit) {
    // an online game that still loads is none yet: it replaces the session while this screen leaves for it (a tapped
    // notification of another game, #109), and has no map to draw before its first copy
    val session: GameSession = GameController.session?.takeIf { it !is OnlineSession || it.loaded } ?: run {
        LaunchedEffect(Unit) { onQuit() }
        return
    }
    val scope = rememberCoroutineScope()
    // a finished game is closed too: the server counts the player of an online game as online while it stays open
    val leaveFinished = { GameController.quit(); onQuit() }
    val status by GameController.status.collectAsState()
    val pending by GameController.pending.collectAsState()
    val battle by GameController.battle.collectAsState()
    val gameOver by GameController.gameOver.collectAsState()
    val onlineState by GameController.onlineState.collectAsState()
    val images = remember(session) { ImageCache(session.resourceLoader) }
    DisposableEffect(session) { onDispose { images.close() } }
    val mapState = remember(session) {
        val dims = session.mapData.mapDimensions
        MapViewState(dims.width, dims.height, wrapX = session.mapData.scrollWrapX())
    }
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val settings by AppSettings.state.collectAsState()
    mapState.maxScale = settings.mapMaxZoom
    val configuration = LocalConfiguration.current

    // keep the display awake while playing, if wanted
    val view = LocalView.current
    DisposableEffect(settings.keepScreenOn) {
        view.keepScreenOn = settings.keepScreenOn
        onDispose { view.keepScreenOn = false }
    }

    // orientation lock for the game screen only
    DisposableEffect(settings.orientation) {
        val activity = findActivity(view.context)
        activity?.requestedOrientation = when (settings.orientation) {
            OrientationMode.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            OrientationMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            OrientationMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
        }
        onDispose { activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
    }

    // immersive mode like a video player: system bars hidden, a swipe from the edge shows them briefly
    DisposableEffect(settings.fullscreenGame) {
        val window = findActivity(view.context)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        if (controller != null) {
            if (settings.fullscreenGame) {
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose { controller?.show(WindowInsetsCompat.Type.systemBars()) }
    }

    var snapshot by remember(session) { mutableStateOf<MapSnapshot?>(null) }
    LaunchedEffect(session) {
        GameController.dataVersion.collectLatest { version ->
            delay(60)
            snapshot = withContext(Dispatchers.Default) { MapSnapshot.build(session, version) }
        }
    }
    /**
     * History mode, as on the desktop: a clone of the game data wound back to the shown event, and
     * the map built from it. The clone is dropped when the replay closes and made again on demand,
     * so an event newer than the clone is found by cloning anew (`gotoNode` says when it is missing).
     */
    var historyView by remember(session) { mutableStateOf<HistoryView?>(null) }
    var historySnapshot by remember(session) { mutableStateOf<MapSnapshot?>(null) }
    var historyBusy by remember(session) { mutableStateOf(false) }
    var historyJob by remember(session) { mutableStateOf<Job?>(null) }
    val historyMutex = remember(session) { Mutex() }
    /** What the map and the panels show: the past while replaying, else the live game. */
    val shown = historySnapshot ?: snapshot

    val snackbarHostState = remember { SnackbarHostState() }
    var messageDialog by remember { mutableStateOf<UiMessage?>(null) }
    LaunchedEffect(session) {
        GameController.messages.collect { message ->
            if (message.isError) {
                snackbarHostState.currentSnackbarData?.dismiss()
                launch { showBriefly(snackbarHostState, message.text) }
            } else {
                messageDialog = message
            }
        }
    }

    // interaction state
    var selectedTerritory by remember(session) { mutableStateOf<String?>(null) }
    var moveFrom by remember(session) { mutableStateOf<Territory?>(null) }
    var moveUnits by remember(session) { mutableStateOf<List<Unit>>(emptyList()) }
    var movePlan by remember(session) { mutableStateOf<MovePlan?>(null) }
    var unitPicker by remember(session) { mutableStateOf<UnitPickerSpec?>(null) }
    var showMenu by remember { mutableStateOf(false) }
    // the menu shows its "Multiplayer" entries instead
    var multiplayerMenu by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var manualPost by remember { mutableStateOf<ManualForumPost?>(null) }
    /** The question just posted to the opponent: offers to stop here until they answer. */
    var askedThread by remember { mutableStateOf<GameThread?>(null) }
    val askContext = LocalContext.current
    // a forum game waiting for an answer: the question can go to the opponent, with a screenshot and the save
    val canAsk = GameController.forumThread != null && !GameController.watching && pending != null &&
        pending !is ForumTurnRequest && pending !is DiceFailedRequest
    // kept between frames (a battle redraws this screen every frame): a new one would redraw every dialog that reads it
    val askOpponent: ((String) -> kotlin.Unit)? = remember(canAsk) {
        if (canAsk) {
            { question: String ->
                scope.launch {
                    val screenshot = captureScreen(askContext)
                    manualPost = withContext(Dispatchers.Default) { GameController.manualForumPost() }
                        ?.copy(question = question, screenshot = screenshot)
                }
            }
        } else {
            null
        }
    }
    var showQuitDialog by remember { mutableStateOf(false) }
    // the phone's back button: same question as "Quit to menu"; pages on top have their own handler
    BackHandler(enabled = !showQuitDialog) { showQuitDialog = true }
    var kamikazeConfirm by remember { mutableStateOf<MovePlan?>(null) }
    var showDetails by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showCalc by remember { mutableStateOf(false) }
    // the selected territory's terrain effects, large
    var showEffects by remember(selectedTerritory) { mutableStateOf(false) }
    var showChat by remember { mutableStateOf(false) }
    var showOrders by remember { mutableStateOf(false) }
    var showGameSettings by remember { mutableStateOf(false) }
    var showResign by remember { mutableStateOf(false) }
    /** The own offer to end the online game that waits for its confirmation: true a draw, false cancelling it. */
    var endOffer by remember { mutableStateOf<Boolean?>(null) }
    /** The own request for edit mode in the online game (#118) waits for its confirmation. */
    var askEdit by remember { mutableStateOf(false) }
    /**
     * Another player's offer (false: to end the game, true: to allow edit mode): its dialog was opened from the menu, or
     * closed without an answer (the offer's kind and expiry).
     */
    var shownOffer by remember { mutableStateOf<Boolean?>(null) }
    var offersPutOff by remember(session) { mutableStateOf(emptySet<Pair<Boolean, Long>>()) }
    var reportGame by remember { mutableStateOf(false) }
    var reportedPlayer by remember { mutableStateOf<String?>(null) }
    val me = AppSettings.tokens.tokens?.username.orEmpty()
    // a spectator has no seat: no orders, take-over or offers; the game's info is the lobby's view of it (who plays what)
    val spectating = (session as? OnlineSession)?.spectating == true
    var infoReload by remember { mutableIntStateOf(0) }
    val gameInfo = (session as? OnlineSession)?.let { rememberGameInfo(it, infoReload) }
    val onlineInfo = gameInfo.takeUnless { spectating }
    val turnSuffix = playerSuffix(gameInfo, status.playerName)
    var showPlayers by remember { mutableStateOf(false) }
    // the other humans of the game, whom a game report can name
    val opponents = onlineInfo?.seats?.mapNotNull { it.username?.takeIf { u -> u != me } }?.distinct().orEmpty()
    // a resignation is for good: the AI plays my seats now
    val resigned = onlineInfo?.seats?.any { it.username == me && it.resigned } == true
    // teammates whose oldest open question waits 72 h or more: the server lets me take over for them (it checks again)
    // (as the server: all of their live human seats must be on my teams)
    val myTeams = onlineInfo?.seats?.filter { it.username == me && it.kind == "HUMAN" && !it.resigned }?.mapNotNull { it.team }?.toSet().orEmpty()
    val takeOverNames = onlineInfo?.let { info ->
        val now = System.currentTimeMillis()
        info.seats.filter { it.username != null && it.username != me && it.kind == "HUMAN" && !it.resigned }.groupBy { it.username!! }
            .filter { (_, seats) -> seats.all { it.team != null && it.team in myTeams } }.keys
            .filter { !resigned && now - (info.waitingSince[it] ?: now) >= TAKE_OVER_AFTER_MS }
    }.orEmpty()
    var takeOverName by remember { mutableStateOf<String?>(null) }
    /** Height of the connection chip at the top of the map; the battle window starts below it. */
    var topOverlayHeight by remember { mutableStateOf(0.dp) }
    /** The calculator waits for a tap on the map that chooses its territory. */
    var calcPicking by remember { mutableStateOf(false) }
    /** The calculator is put away to look at the map; its setup waits in [calcState]. */
    var calcViewing by remember { mutableStateOf(false) }
    /** The calculator's own territory: tapping around the map while looking does not change it. */
    var calcTerritory by remember(session) { mutableStateOf<String?>(null) }
    val calcState = remember(session) { BattleCalcState() }
    // edit mode needs an engine that takes edits: this device's (local and forum games) or the server's; never a replay or a spectator
    val online = session is OnlineSession
    val editSession = session.takeIf { it is LocalSession || (online && !spectating) }
    // edit mode lives in the game data (saved with the game, switched off by the engine for AI turns)
    // collected here, not as state: only a change of the flag recomposes the screen
    // the step or player changing also re-reads it: the engine switches the flag off for AI turns without a data change
    val editMode by produceState(false, session) {
        if (editSession == null) return@produceState
        merge(
            GameController.dataVersion.map { },
            GameController.status.map { it.stepName to it.playerName }.distinctUntilChanged().map { },
        ).collect {
            // watching a forum save plays nobody: no edit mode there, even if the save has it on
            value = !GameController.watching &&
                withContext(Dispatchers.Default) { runCatching { EditHelper.isEditMode(editSession) }.getOrDefault(false) }
        }
    }
    var replayIndex by remember(session) { mutableStateOf<Int?>(null) }
    val inHistory = replayIndex != null
    /**
     * The map is free for edits: not while a battle or another question waits or in the history. Without a question
     * the engine on this device is between two of them; online somebody else is asked.
     */
    val editTools = editMode && !inHistory && (if (pending == null) !online else EditHelper.editAllowed(session, pending))
    /** The territory tool waiting for taps on the map. */
    var editTool by remember(session) { mutableStateOf<EditTool?>(null) }
    /** The territory the active tool's dialog is open for. */
    var editTerritory by remember(session) { mutableStateOf<Territory?>(null) }
    /** The player tool (PUs, techs, politics) whose dialog is open, with the player it opens on. */
    var editPlayerTool by remember(session) { mutableStateOf<Pair<EditTool, GamePlayer>?>(null) }
    val techEnabled by produceState(false, session) {
        if (editSession == null) return@produceState
        value = withContext(Dispatchers.Default) { runCatching { EditHelper.techEnabled(editSession) }.getOrDefault(false) }
    }
    val editToolsNow by rememberUpdatedState(editTools)
    LaunchedEffect(editTools) {
        if (!editTools) {
            editTool = null
            editTerritory = null
            editPlayerTool = null
        }
    }
    // the attacker picked in the calculator holds for the turn; the next nation's turn starts with that nation
    var calcAttacker by remember(session, status.playerName) { mutableStateOf<String?>(null) }
    var gameNotes by remember { mutableStateOf<String?>(null) }
    var notesBaseUrl by remember { mutableStateOf<String?>(null) }
    /** The tab the game info page opens on; null for its default. */
    var gameInfoTab by remember { mutableStateOf<String?>(null) }
    var showMoves by remember { mutableStateOf(false) }
    /** Every question of the engine can be put away to look at the map while it stays open. */
    val dialogHiddenState = remember(pending) { mutableStateOf(pending is PurchaseRequest) }
    var dialogHidden by dialogHiddenState
    // a question put away shows the map with its "Answer" button: the pages lying over the map go too
    // (the calculator keeps its setup). Not the purchase, which starts put away.
    LaunchedEffect(dialogHidden) {
        if (dialogHidden && pending != null && pending !is PurchaseRequest) {
            // also a calculator waiting for its territory: the next tap is a look, not that choice
            if (showCalc || calcPicking) {
                showCalc = false
                calcPicking = false
                calcViewing = true
            }
            gameNotes = null
            showSettings = false
            showGameSettings = false
            showPlayers = false
            showOrders = false
            showChat = false
        }
    }
    val purchaseCounts = remember(pending) { mutableStateMapOf<ProductionRule, Int>() }
    /** Route of a move from the undo list shown on the map until the next tap. */
    var previewRoute by remember(session) { mutableStateOf<List<String>>(emptyList()) }
    /** The AI move the map is following right now (only while the AI pauses between moves). */
    var aiMove by remember(session) { mutableStateOf<GameController.AiMove?>(null) }
    /** A replay of the history on the map: the items in play order and the one shown right now. */
    var replayList by remember(session) { mutableStateOf<List<ReplayItem>>(emptyList()) }
    LaunchedEffect(session) {
        GameController.aiMoves.collectLatest { move ->
            // with the pause at 0 the AI plays at full speed and the map stays where it is
            val pause = AppSettings.current.aiMovePauseMillis
            if (pause <= 0 || replayIndex != null) return@collectLatest // the past map keeps its own route
            val byName = snapshot?.byName ?: return@collectLatest
            val points = move.route.mapNotNull { byName[it] }.map { Offset(it.centerX.toFloat(), it.centerY.toFloat()) }
            if (points.size < 2) return@collectLatest
            previewRoute = move.route
            aiMove = move
            mapState.focusOn(points)
            // keep the route visible for the pause the AI takes after the move, then clear it
            delay(pause.toLong() + 300)
            if (previewRoute == move.route) previewRoute = emptyList()
            aiMove = null
        }
    }
    var lastAutosaveRound by remember(session) { mutableIntStateOf(0) }
    var hiddenBattleId by remember(session) { mutableStateOf<UUID?>(null) }
    var phaseEndConfirm by remember(session) { mutableStateOf<PhaseEndConfirm?>(null) }
    /** Ending combat move in edit mode: the end of the phase, waiting behind the edit-mode battle warning. */
    var editModeEndMove by remember(session) { mutableStateOf<PhaseEndConfirm?>(null) }

    // a short banner whenever the phase or the player changes, so transitions are noticeable
    var banner by remember(session) { mutableStateOf<PhaseBanner?>(null) }
    var bannerVisible by remember(session) { mutableStateOf(false) }
    LaunchedEffect(status.stepName, status.playerName) {
        if (status.stepDisplayName.isBlank() || !settings.showPhaseBanner) return@LaunchedEffect
        val politicsStep = GameStep.isPoliticsStepName(status.stepName) || GameStep.isUserActionsStepName(status.stepName)
        if (politicsStep && snapshot?.hasPolitics == false) return@LaunchedEffect
        banner = PhaseBanner(status.playerName, status.stepDisplayName, status.round, status.isHumanTurn)
        bannerVisible = true
        delay(2600)
        bannerVisible = false
    }

    // reset move state whenever the pending request changes
    LaunchedEffect(pending) {
        moveFrom = null
        moveUnits = emptyList()
        movePlan = null
        unitPicker = null
        // its check would answer the old request, which is a no-op once that was cancelled (online: connection drop)
        phaseEndConfirm = null
    }

    // autosave once per round, at the first question of a human turn (the game thread is blocked then)
    LaunchedEffect(pending) {
        // the server keeps an online game; its copy must not overwrite the local autosave
        if (session is OnlineSession) return@LaunchedEffect
        val request = pending
        val firstHumanQuestion = request is PurchaseRequest || request is MoveRequest || request is PlaceRequest
        if (!settings.autosaveEachRound || !firstHumanQuestion || status.round <= lastAutosaveRound) return@LaunchedEffect
        lastAutosaveRound = status.round
        withContext(Dispatchers.IO) {
            runCatching { GameController.saveGame(MobileEngine.getSaveGamesFolder().resolve("autosave.tsvg")) }
        }
    }

    // a new battle: show its window and bring the territory into view
    val currentBattle = battle
    LaunchedEffect(currentBattle?.id) {
        val b = currentBattle ?: return@LaunchedEffect
        val center = snapshot?.byName?.get(b.territory) ?: return@LaunchedEffect
        mapState.centerOn(center.centerX.toFloat(), center.centerY.toFloat())
    }
    val casualtyNotice = pending as? CasualtyNoticeRequest
    /** A loss choice for the battle on screen is made inside the battle window, not in a dialog. */
    val casualtyRequest = (pending as? CasualtyRequest)?.takeIf { it.battleId == currentBattle?.id }
    /** Retreat, bombardment, raid and target questions about the battle on screen: asked in its footer. */
    val battleQuestion: UiRequest<*>? = when (val r = pending) {
        is RetreatRequest -> r.takeIf { currentBattle != null && it.battleId == currentBattle.id }
        is ConfirmRequest -> r.takeIf { currentBattle != null && it.territory != null && it.territory == currentBattle.territory }
        is SelectUnitsRequest -> r.takeIf { currentBattle != null && it.territory != null && it.territory == currentBattle.territory }
        else -> null
    }
    val battleStrengths by produceState<BattleStrengths?>(
        initialValue = null,
        currentBattle?.id, currentBattle?.attackingUnits, currentBattle?.defendingUnits,
    ) {
        val b = currentBattle
        value = if (b == null) null else withContext(Dispatchers.Default) {
            BattleStrength.compute(session, b.attackingUnits, b.defendingUnits, b.territory)
        }
    }
    // a waiting casualty report always brings the window back, otherwise the game would hang hidden
    val battleVisible = currentBattle != null && (currentBattle.id != hiddenBattleId || casualtyNotice != null || casualtyRequest != null || battleQuestion != null)
    /** The same for callbacks, which may outlive the composition they were made in. */
    val battleOnScreen by rememberUpdatedState(battleVisible)

    // one message at a time: a new one replaces the old instead of queueing up for minutes
    val toastJob = remember { mutableStateOf<Job?>(null) }
    fun toast(text: String) {
        toastJob.value?.cancel()
        snackbarHostState.currentSnackbarData?.dismiss()
        toastJob.value = scope.launch { showBriefly(snackbarHostState, text) }
    }

    // the players agreed on edit mode while this screen is open: said to all of them (the server's push tells only the
    // asking player, and only without a connection). null: not known yet, a game that allowed it from the start says nothing
    var editAllowed by remember(session) { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(onlineInfo?.editAutoAccept) {
        val now = onlineInfo?.editAutoAccept ?: return@LaunchedEffect
        if (now && editAllowed == false) toast("Edit mode is allowed now")
        editAllowed = now
    }
    // what this screen shows needs no notification later, also when the socket's update of the game was missed
    LaunchedEffect(onlineInfo) {
        val info = onlineInfo ?: return@LaunchedEffect
        withContext(Dispatchers.IO) { TurnCheckWorker.tellOffers(askContext, info, me, show = false) }
    }

    fun clearSelection() {
        moveFrom = null
        moveUnits = emptyList()
        movePlan = null
    }

    // the unit scroller (a setting): arrows to the units that can still move, as on the desktop
    /** Units the scroller passes over until they move or are woken, while this game screen is open (not saved). */
    // ids, not Units: an online session loads a new copy (new Unit objects) with every save
    var sleepingUnits by remember(session) { mutableStateOf<Set<UUID>>(emptySet()) }

    /** The stop the scroller showed or moved from last, by territory and unit type; a new phase starts over. */
    var scrollerKey by remember(session) { mutableStateOf<Pair<String, String>?>(null) }
    /** After a move from the scroller's stop: what stayed behind there comes next. */
    var scrollerResume by remember(session) { mutableStateOf(false) }
    LaunchedEffect(status.stepName, status.playerName) {
        scrollerKey = null
        scrollerResume = false
    }
    val showScroller = settings.showUnitScroller && pending is MoveRequest && !inHistory

    /**
     * Selects the next (or previous) units that can still move and brings them into view. It goes on
     * from the units selected now, else from the stop shown or moved from last; that stop itself
     * comes first after a move (units stayed behind). Nothing happens when no unit is left.
     */
    fun scrollUnits(forward: Boolean) {
        val request = pending as? MoveRequest ?: return
        // read when pressed, on the main thread like the stack taps: the game thread waits for the move.
        // ponytail: a full map scan per press, move it to Dispatchers.Default if huge maps stutter
        val (stops, order) = runCatching {
            session.gameData.acquireReadLock().use {
                MoveHelper.scrollerStops(session, request.player, request.nonCombat) to
                    session.gameData.map.territories.withIndex().associate { it.value.name to it.index }
            }
        }.onFailure { android.util.Log.w("GameScreen", "unit scroller", it) }.getOrNull() ?: return
        val step = if (forward) 1 else -1
        val selected = moveUnits.firstOrNull()?.let { (moveFrom?.name ?: "") to it.type.name }
        val key = selected ?: scrollerKey
        val found = stops.indexOfFirst { (territory, units) -> (territory.name to units.first().type.name) == key }
        val start = when {
            found >= 0 -> if (scrollerResume && selected == null && forward) found else found + step
            key == null -> if (forward) 0 else -1
            else -> {
                // the stop is gone (moved, asleep): go on from its territory in map order
                val at = order[key.first] ?: 0
                if (forward) stops.indexOfFirst { (order[it.first.name] ?: 0) >= at }.takeIf { it >= 0 } ?: 0
                else stops.indexOfLast { (order[it.first.name] ?: 0) <= at }
            }
        }
        val (index, units) = stops.indices.asSequence().map { (start + it * step).mod(stops.size) }.firstNotNullOfOrNull { i ->
            stops[i].second.filter { it.id !in sleepingUnits }.takeIf { it.isNotEmpty() }?.let { i to it }
        } ?: return
        val territory = stops[index].first
        scrollerKey = territory.name to units.first().type.name
        scrollerResume = false
        previewRoute = emptyList()
        movePlan = null
        moveFrom = territory
        moveUnits = units
        selectedTerritory = territory.name
        snapshot?.byName?.get(territory.name)?.let { mapState.centerOn(it.centerX.toFloat(), it.centerY.toFloat()) }
    }

    /** Puts the selected units to sleep, or wakes them when they already sleep; the selection stays. */
    fun toggleSleep() {
        val units = moveUnits.mapTo(HashSet()) { it.id }
        sleepingUnits = if (units.all { it in sleepingUnits }) sleepingUnits - units else sleepingUnits + units
    }

    /** Wakes the sleepers of the nation moving now; in a hot-seat game the others keep theirs. */
    fun wakeAllUnits() {
        val player = (pending as? MoveRequest)?.player ?: return
        val asleep = sleepingUnits
        scope.launch {
            // the read lock waits for the game thread: never on the main thread
            val own = withContext(Dispatchers.Default) {
                val data = session.gameData
                data.acquireReadLock().use { asleep.filterTo(HashSet()) { data.units[it]?.owner == player } }
            }
            sleepingUnits = sleepingUnits - own
        }
    }

    fun planMove(request: MoveRequest, from: Territory, to: Territory, units: List<Unit>, transports: List<Unit>? = null) {
        scope.launch {
            val result = withContext(Dispatchers.Default) {
                MoveHelper.plan(session, request.player, request.nonCombat, from, to, units, transports)
            }
            result.onSuccess { plan ->
                if (transports == null && plan.transportChoices.size > 1) {
                    // several transports with room: the player picks the ones to load, like on the desktop
                    unitPicker = UnitPickerSpec(
                        title = "Load onto",
                        message = "",
                        units = plan.transportChoices,
                        max = plan.transportChoices.size,
                        initialSelection = plan.defaultTransports.groupBy { unitGroupKey(it) }.mapValues { it.value.size },
                        onConfirm = { chosen ->
                            unitPicker = null
                            if (chosen.isEmpty()) movePlan = plan else planMove(request, from, to, units, chosen)
                        },
                        onCancel = { unitPicker = null; movePlan = plan },
                    )
                } else {
                    movePlan = plan
                }
            }.onFailure {
                movePlan = null
                toast(it.message ?: "Cannot move there")
            }
        }
    }

    /** One tap on a unit icon: takes one more unit of that stack along, wraps around to none. */
    fun tapStack(request: MoveRequest, territory: Territory, stack: UnitStack) {
        selectedTerritory = territory.name
        val movable = MoveHelper.movableUnits(session, request.player, territory, request.nonCombat).toHashSet()
        val inStack = MoveHelper.mostMovementFirst(session, stack.units.filter { it in movable })
        if (inStack.isEmpty()) {
            // enemy or allied units: nothing to say, the territory is simply selected
            if (stack.ownerName == request.player.name) {
                val combatOnly = !request.nonCombat && stack.units.any { Matches.unitCanNotMoveDuringCombatMove().test(it) }
                toast("${stack.typeName} in ${territory.name} " + if (combatOnly) "cannot move in combat move" else "cannot move any more")
            }
            return
        }
        movePlan = null
        if (moveFrom != territory) {
            moveFrom = territory
            moveUnits = listOf(inStack.first())
            return
        }
        val chosen = moveUnits.toHashSet()
        val next = inStack.firstOrNull { it !in chosen }
        if (next != null) {
            moveUnits = moveUnits + next
        } else {
            // every unit of this stack is selected: tapping again deselects the stack
            val stackSet = inStack.toHashSet()
            moveUnits = moveUnits.filter { it !in stackSet }
            if (moveUnits.isEmpty()) moveFrom = null
        }
    }

    /** The unit chooser for a territory (double tap / long press). */
    fun openUnitMenu(territory: Territory) {
        val name = territory.name
        when (val request = pending) {
            is MoveRequest -> {
                val units = MoveHelper.mostMovementFirst(session, MoveHelper.movableUnits(session, request.player, territory, request.nonCombat))
                if (units.isEmpty()) {
                    selectedTerritory = name
                    toast("No units of ${request.player.name} that can still move in $name")
                    return
                }
                val preselected = if (moveFrom == territory) moveUnits.toHashSet() else units.toHashSet()
                val movesLeft = MoveHelper.movesLeftLabels(session, units)
                unitPicker = UnitPickerSpec(
                    title = name,
                    message = "",
                    units = units,
                    max = units.size,
                    initialSelection = units.filter { it in preselected }
                        .groupBy { unitGroupKey(it, movesLeft[it].orEmpty()) }
                        .mapValues { it.value.size },
                    movesLeft = movesLeft,
                    onConfirm = { chosen ->
                        unitPicker = null
                        movePlan = null
                        moveFrom = territory
                        moveUnits = chosen
                        selectedTerritory = name
                    },
                    onCancel = { unitPicker = null },
                )
            }
            is PlaceRequest -> {
                selectedTerritory = name
                scope.launch {
                    // online this waits for the server: IO, never the main thread
                    val result = withContext(Dispatchers.IO) {
                        MoveHelper.placeableUnits(session, request.player, territory)
                    }
                    result.onFailure { toast(it.message ?: "Cannot place here") }
                    result.onSuccess { placeable ->
                        if (placeable.isError) {
                            toast(placeable.errorMessage ?: "Cannot place here")
                        } else if (placeable.units.isEmpty()) {
                            toast("Nothing can be placed in $name")
                        } else {
                            fun isConstruction(unit: Unit) = runCatching { unit.type.unitAttachment.isConstruction }.getOrDefault(false)
                            val regular = placeable.units.count { !isConstruction(it) }
                            val constructions = placeable.units.size - regular
                            // the engine's limit (factory production) applies to regular units only
                            val max = if (placeable.maxUnits < 0) regular else minOf(placeable.maxUnits, regular)
                            unitPicker = UnitPickerSpec(
                                title = name,
                                message = when {
                                    placeable.maxUnits < 0 -> "No production limit here: an original factory of its first owner may place any number of units (engine rule)."
                                    constructions > 0 -> "Production allows $max unit(s) here; the $constructions construction(s) do not count."
                                    else -> "Production allows $max unit(s) here."
                                },
                                units = placeable.units.toList(),
                                max = max,
                                countsTowardMax = { !isConstruction(it) },
                                onConfirm = { chosen ->
                                    unitPicker = null
                                    request.complete(Optional.of(PlaceData(chosen, territory)))
                                },
                                onCancel = { unitPicker = null },
                            )
                        }
                    }
                }
            }
            // a territory question put away to look at the map: a tap only looks, the dialog answers
            else -> selectedTerritory = name
        }
    }

    /**
     * A map can draw a territory's units away from it, in an inset box (Moscow on Oil and Snow, at
     * the map's top edge): the units the player can move are then not in the part that was tapped,
     * so they seem gone and cannot be picked there (#9).
     */
    fun unitsDrawnElsewhere(request: MoveRequest, territory: Territory, tap: MapTap): Boolean {
        val stacks = snapshot?.byName?.get(territory.name)?.stacks.orEmpty()
        if (stacks.isEmpty()) return false
        val tapped = session.mapData.getPolygons(territory.name).orEmpty()
            .firstOrNull { it.contains(tap.x.toDouble(), tap.y.toDouble()) } ?: return false
        val movable = MoveHelper.movableUnits(session, request.player, territory, request.nonCombat).toHashSet()
        val own = stacks.filter { s -> s.units.any { it in movable } }
        // the icon's middle counts: its corner is often just outside a small territory's outline
        val half = session.mapData.defaultUnitWidth * session.mapData.defaultUnitScale / 2.0
        // a tap on one of those icons itself still picks a unit from it
        return own.isNotEmpty() && tap.stack !in own && own.none { tapped.contains(it.x + half, it.y + half) }
    }

    fun onTap(tap: MapTap) {
        // callbacks read the state itself: a plain val of the composition would be a stale capture
        if (replayIndex != null) {
            // the past map only answers with what stood there then; the chip's close returns to the game
            tap.territory?.let { selectedTerritory = it }
            return
        }
        previewRoute = emptyList()
        val name = tap.territory ?: return
        val territory = MoveHelper.territory(session, name) ?: return
        if (calcPicking) {
            // the tap chooses the calculator's territory and brings the calculator back
            selectedTerritory = name
            calcTerritory = name
            calcState.fresh()
            calcPicking = false
            showCalc = true
            return
        }
        if (editTool != null && editToolsNow) {
            // a territory tool is active: the tap opens its dialog instead of selecting or moving
            selectedTerritory = name
            editTerritory = territory
            return
        }
        when (val request = pending) {
            is MoveRequest -> {
                val from = moveFrom
                if (from != null && moveUnits.isNotEmpty() && territory != from) {
                    // units are selected: every other territory is a destination, even when the
                    // finger lands on the enemy units standing there
                    selectedTerritory = name
                    planMove(request, from, territory, moveUnits)
                    return
                }
                // before the stack: in a small territory the finger lands on the other side's units
                if ((moveUnits.isEmpty() || territory == from) && unitsDrawnElsewhere(request, territory, tap)) {
                    selectedTerritory = name
                    openUnitMenu(territory)
                    return
                }
                val stack = tap.stack
                if (stack != null && stack.territoryName == name) {
                    tapStack(request, territory, stack)
                    return
                }
                selectedTerritory = name
                if (territory == from) movePlan = null
            }
            is PlaceRequest -> openUnitMenu(territory)
            else -> selectedTerritory = name
        }
    }

    fun onDoubleTap(tap: MapTap) {
        if (replayIndex != null) return // the unit menu works on the live game
        if (editTool != null && editToolsNow) return onTap(tap)
        val name = tap.territory ?: return
        val territory = MoveHelper.territory(session, name) ?: return
        openUnitMenu(territory)
    }

    /** Centers the map on the current nation's capital (first owned one, else its original one). */
    /**
     * Shows one history item: the map as it was at that moment (the clone wound to the event), its
     * route, and the map brought to it. Without the memory for a clone the live map stays, with the
     * route on it.
     */
    fun showReplay(items: List<ReplayItem>, index: Int) {
        if (index !in items.indices) return
        if (battleOnScreen) {
            // the battle window sits on the live map and may wait for an answer
            toast("Finish or hide the battle first")
            return
        }
        if (replayIndex == null) clearSelection()
        replayList = items
        replayIndex = index
        val item = items[index]
        previewRoute = item.route
        snapshot?.byName?.let { byName ->
            val points = item.route.mapNotNull { byName[it] }.map { Offset(it.centerX.toFloat(), it.centerY.toFloat()) }
            when {
                points.size >= 2 -> mapState.focusOn(points)
                points.size == 1 -> mapState.centerOn(points[0].x, points[0].y)
            }
        }
        historyJob?.cancel()
        historyJob = scope.launch {
            historyBusy = true
            try {
                // one at a time: the clone is wound and read on Dispatchers.Default, and an older step
                // that was cancelled while running must not overwrite a newer one
                val current = historyView
                val past = historyMutex.withLock {
                    withContext(Dispatchers.Default) {
                        runCatching {
                            // an event the clone does not know happened after it was made: clone anew.
                            // ponytail: a clone taken between an event's node and its change shows that one
                            // event without the change; re-clone when the live history grew if it ever shows
                            val clone = current?.takeIf { it.gotoNode(*item.event.path) }
                                ?: HistoryView.of(session.gameData).also { check(it.gotoNode(*item.event.path)) { "event not in the history" } }
                            clone to MapSnapshot.build(session, 0, clone.gameData)
                        }.onFailure { android.util.Log.w("GameScreen", "history view", it) }.getOrNull()
                    }
                }
                // not reached when the replay was closed meanwhile: withContext then throws, and the clone is dropped
                if (past == null) {
                    historySnapshot = null // the live map, not the moment of the step before
                    toast("The map of that moment could not be shown")
                } else {
                    historyView = past.first
                    historySnapshot = past.second
                }
            } finally {
                if (isActive) historyBusy = false // a cancelled step leaves the indicator to its successor
            }
        }
    }

    fun closeReplay() {
        replayIndex = null
        previewRoute = emptyList()
        historyJob?.cancel()
        historySnapshot = null
        historyView = null // freed; the next replay clones the game anew
    }
    BackHandler(enabled = inHistory) { closeReplay() }
    // a battle opens its window on the live map: leave the past, as the desktop returns to the
    // current game when it needs the player
    LaunchedEffect(battleVisible) { if (battleVisible && inHistory) closeReplay() }

    /** A tap on an event in the history tab: show it, with the rest of the history around it. */
    fun showHistoryEvent(event: HistoryEvent) {
        val items = replayItems(snapshot?.history ?: emptyList())
        val index = items.indexOfFirst { it.event === event }
        if (index < 0) toast("Nothing to show on the map for this event") else showReplay(items, index)
    }

    /** Replays everything that happened after the last turn of a human player on this device. */
    fun replayLastTurns(quiet: Boolean = false) {
        val items = replayItems(snapshot?.history ?: emptyList())
        val start = replayStartAfterHumanTurn(items, GameController::isHumanPlayer)
        if (start < 0) {
            if (!quiet) toast("Nothing happened since your last turn")
        } else showReplay(items, start)
    }

    // a loaded save starts with the replay of the other players' turns, if the setting is on; a finished
    // online game's replay always does, from its first event
    var autoReplayDone by remember(session) { mutableStateOf(false) }
    LaunchedEffect(session, snapshot == null) {
        val wanted = session is ReplaySession || (GameController.startedFromSave && settings.replayOnLoad)
        if (autoReplayDone || snapshot == null || !wanted) return@LaunchedEffect
        autoReplayDone = true
        delay(600) // let the map settle at its start position first
        replayLastTurns(quiet = true)
    }

    fun jumpToCapital() {
        val name = status.playerName
        val target = runCatching {
            session.gameData.acquireReadLock().use {
                val player = session.gameData.playerList.getPlayerId(name) ?: return@use null
                TerritoryAttachment.getFirstOwnedCapitalOrFirstUnownedCapital(player, session.gameData.map).orElse(null)?.name
            }
        }.getOrNull() ?: return
        val center = snapshot?.byName?.get(target) ?: return
        selectedTerritory = target
        mapState.centerOn(center.centerX.toFloat(), center.centerY.toFloat())
    }

    fun performMove(plan: MovePlan) {
        // moved units wake up, and the scroller goes on from here; plan.units is the plan's own list,
        // not game data, so reading it after complete() is safe
        val moved = plan.description.units.toList()
        val request = pending as? MoveRequest
        if (request != null) {
            request.complete(Optional.of(plan.description))
            sleepingUnits = sleepingUnits - moved.mapTo(HashSet()) { it.id }
            moved.firstOrNull()?.let { scrollerKey = plan.from.name to it.type.name }
            scrollerResume = true
        }
        clearSelection()
    }

    fun confirmMove(plan: MovePlan) {
        if (plan.lostAir.isNotEmpty()) {
            // the rules allow the move, but the planes will not come back: ask first
            kamikazeConfirm = plan
        } else {
            performMove(plan)
        }
    }


    val madeMoves: List<MadeMove> = remember(snapshot, pending) {
        when (pending) {
            is MoveRequest -> MoveHelper.movesMade(session)
            is PlaceRequest -> MoveHelper.placementsMade(session)
            else -> emptyList()
        }
    }

    fun undoMove(move: MadeMove) {
        previewRoute = emptyList()
        scope.launch {
            val error = withContext(Dispatchers.Default) {
                when (pending) {
                    is MoveRequest -> MoveHelper.undoMoveAt(session, move.index)
                    is PlaceRequest -> MoveHelper.undoPlacementAt(session, move.index)
                    else -> null
                }
            }
            if (error != null) toast(error)
        }
    }

    fun undoAllMoves() {
        previewRoute = emptyList()
        scope.launch {
            withContext(Dispatchers.Default) {
                // newest first, so dependencies are released before the moves they depend on
                var remaining = if (pending is MoveRequest) MoveHelper.movesMade(session) else MoveHelper.placementsMade(session)
                var guard = 0
                while (remaining.isNotEmpty() && guard++ < 200) {
                    val target = remaining.lastOrNull { it.canUndo } ?: break
                    val error = if (pending is MoveRequest) MoveHelper.undoMoveAt(session, target.index) else MoveHelper.undoPlacementAt(session, target.index)
                    if (error != null) break
                    remaining = if (pending is MoveRequest) MoveHelper.movesMade(session) else MoveHelper.placementsMade(session)
                }
            }
        }
    }

    // derived rendering data
    val highlighted = when (val request = pending) {
        is SelectTerritoryRequest -> request.candidates.map { it.name }.toSet()
        is RetreatRequest -> request.possibleTerritories.map { it.name }.toSet()
        is PickTerritoryAndUnitsRequest -> request.territories.map { it.name }.toSet()
        is ScrambleRequest -> (request.options.map { it.from.name } + request.scrambleTo.name).toSet()
        is KamikazeRequest -> request.targets.keys.map { it.name }.toSet()
        is RepairRequest -> request.items.map { it.territory }.toSet()
        else -> replayIndex?.let { replayList.getOrNull(it)?.route?.toSet() } ?: emptySet()
    }
    val selectedUnitSet = remember(moveUnits) { moveUnits.toHashSet() }
    val routePoints: List<Offset> = remember(movePlan, previewRoute, snapshot) {
        val byName = snapshot?.byName ?: return@remember emptyList()
        val names = movePlan?.description?.route?.allTerritories?.map { it.name } ?: previewRoute
        names.mapNotNull { name -> byName[name]?.let { Offset(it.centerX.toFloat(), it.centerY.toFloat()) } }
    }
    val battleSites = buildSet {
        shown?.battleSites?.let { addAll(it) }
        currentBattle?.takeIf { !it.ended }?.let { add(it.territory) }
    }
    val battlePulse = if (battleSites.isEmpty()) 0f else {
        val transition = rememberInfiniteTransition(label = "battle")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(700, easing = LinearEasing), RepeatMode.Reverse),
            label = "battlePulse",
        ).value
    }
    val resourceLine = remember(status.playerName, snapshot) {
        runCatching {
            session.gameData.acquireReadLock().use {
                session.gameData.playerList.getPlayerId(status.playerName)?.let { resourceSummary(it, session.gameData) }
            }
        }.getOrNull().orEmpty()
    }
    val selectedSnapshot = selectedTerritory?.let { shown?.byName?.get(it) }
    val territoryInfo = selectedSnapshot?.let { territory ->
        buildString {
            append(territory.name)
            if (!territory.isWater) {
                append("  ·  ").append(territory.ownerName)
                append("  ·  ").append(territory.production).append(" PUs")
                if (territory.isVictoryCity) append("  ·  ★ victory city")
            }
        }
    }
    // the steps of the current nation's turn, for the indicator at the top
    // one entry per kind of phase (purchase, combat move, battle, ...): maps often split a phase
    // into several engine steps, which would show as too many dots
    // The strip shows only the main phases (purchase, combat move, non-combat move, place, end
    // turn). Optional phases (tech, politics, user actions, battles, bids) are folded into the
    // main phase before them, and show as a small extra marker while they run.
    val playerSteps: List<Pair<String, String>> = remember(status.playerName, session) {
        runCatching {
            session.gameData.sequence
                .filter { it.playerId?.name == status.playerName }
                .map { (it.name ?: "") to (it.displayName ?: "") }
        }.getOrDefault(emptyList())
    }
    val turnSteps: List<Pair<String, String>> = remember(playerSteps) {
        val byKind = LinkedHashMap<String, Pair<String, String>>()
        playerSteps.forEach { (name, display) ->
            val kind = stepKind(name) ?: return@forEach
            if (kind in MAIN_PHASES && !name.contains("bid", ignoreCase = true)) byKind.putIfAbsent(kind, name to display)
        }
        byKind.values.toList()
    }
    // some maps open a nation's turn with its end-turn step, to collect the income before the first real turn
    // (Feudal Japan Warlords, the minor nations of Total World War): "End turn" would read as skipping the turn (#102)
    val openingEndTurn: String? = remember(status.playerName, status.stepName, session) {
        runCatching {
            val first = session.gameData.sequence.firstOrNull { it.playerId?.name == status.playerName }
            when {
                first == null || first.name != status.stepName || !GameStep.isEndTurnStepName(first.name) -> null
                first.delegate is NoPuEndTurnDelegate -> "Continue"
                else -> "Collect income"
            }
        }.getOrNull()
    }
    val currentKind = stepKind(status.stepName)
    val currentTurnStep = remember(turnSteps, playerSteps, status.stepName) {
        val kind = currentKind
        if (kind in MAIN_PHASES && !status.stepName.contains("bid", ignoreCase = true)) {
            turnSteps.firstOrNull { stepKind(it.first) == kind }?.first ?: ""
        } else {
            // optional or bid step: the closest main phase before it in this nation's sequence,
            // or the first main phase when the turn starts with an optional one
            val index = playerSteps.indexOfFirst { it.first == status.stepName }
            val before = playerSteps.take(if (index >= 0) index else 0).lastOrNull { stepKind(it.first) in MAIN_PHASES && !it.first.contains("bid", true) }
            val mainKind = before?.let { stepKind(it.first) } ?: turnSteps.firstOrNull()?.let { stepKind(it.first) }
            turnSteps.firstOrNull { stepKind(it.first) == mainKind }?.first ?: ""
        }
    }
    val optionalPhase = if (currentKind != null && (currentKind !in MAIN_PHASES || status.stepName.contains("bid", true))) status.stepDisplayName else ""
    val aiSeconds by GameController.aiThinkingSeconds.collectAsState()
    val playerColor = remember(status.playerName, session) {
        runCatching { Color(session.mapData.getPlayerColor(status.playerName).rgb) }.getOrNull()
    }

    /** Opens the game info page (notes, units, diplomacy, tech), on [tab] when given. */
    fun openGameInfo(tab: String? = null) {
        scope.launch {
            val notes = withContext(Dispatchers.IO) {
                runCatching {
                    val xml = GameController.gameXmlPath
                        ?: MobileEngine.listInstalledGames().firstOrNull { it.gameName == session.gameData.gameName }?.xmlPath
                    xml?.let { GameNotes.loadGameNotes(it) }
                }.getOrNull()
            }
            // the desktop resolves notes <img> against <content root>/doc/images, the root being the polygons folder
            notesBaseUrl = withContext(Dispatchers.IO) {
                session.resourceLoader.optionalResource("polygons.txt")
                    .map { it.parent.resolve("doc").resolve("images").toUri().toString().trimEnd('/') + "/" }.orElse(null)
            }
            gameInfoTab = tab
            gameNotes = notes.orEmpty()
        }
    }

    // spectators are in the game's chat while they watch (#111)
    val chatChannel = (session as? OnlineSession)?.let { "game:" + it.gameId }
    val chatUnread = chatChannel?.let { rememberUnread(it, me, showChat) } ?: 0
    // a spectator is in the chat only while the game connection is open: what was written during a drop is fetched
    // once it is back. The server may still be registering the new Watch ("No such chat" until then), hence the retries
    if (spectating && chatChannel != null) LaunchedEffect(onlineState == null) {
        repeat(3) {
            if (onlineState != null || withContext(Dispatchers.IO) { runCatching { Social.loadHistory(chatChannel) } }.isSuccess) return@LaunchedEffect
            delay(1_000)
        }
    }

    fun switchEditMode(on: Boolean, then: () -> kotlin.Unit = {}) {
        val target = editSession ?: return
        scope.launch {
            val error = withContext(Dispatchers.Default) { target.setEditMode(on) }
            // online the server switches it: the next save shows it
            if (error != null) toast(error) else if (!online) then()
        }
    }

    /** Takes back the own offer to end the online game, or with [edit] the own request for edit mode. */
    fun takeBackOffer(game: OnlineSession, edit: Boolean) {
        scope.launch {
            withContext(Dispatchers.IO) { runCatching { game.api.answerEndOffer(game.gameId, false, edit) } }
                .onSuccess {
                    infoReload++
                    toast(if (edit) "Request taken back" else "Offer taken back")
                }.onFailure { toast(it.message ?: it.javaClass.simpleName) }
        }
    }

    /** The active tool again puts it away; a player tool opens its dialog and does not stay active. */
    fun selectEditTool(tool: EditTool) {
        when {
            tool == editTool -> editTool = null
            tool.needsTerritory -> editTool = tool
            else -> scope.launch {
                val name = status.playerName
                val player = withContext(Dispatchers.Default) {
                    runCatching { session.gameData.acquireReadLock().use { session.gameData.playerList.getPlayerId(name) } }.getOrNull()
                }
                // edit mode may have ended during the lookup; no stale dialog over a battle question
                if (!editToolsNow) return@launch
                if (player == null) toast("No player to edit for $name") else editPlayerTool = tool to player
            }
        }
    }

    val menu: @Composable () -> kotlin.Unit = {
        if (chatChannel != null) {
            IconButton(onClick = { showChat = true }) {
                BadgedBox(badge = { if (chatUnread > 0) Badge { Text("$chatUnread") } }) {
                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = if (chatUnread > 0) "chat, $chatUnread unread" else "chat")
                }
            }
        }
        Box {
            IconButton(onClick = { multiplayerMenu = false; showMenu = true }) { Icon(Icons.Filled.MoreVert, contentDescription = "menu") }
            // what concerns the other players, online or in a forum game
            val multiplayer: List<Pair<String, () -> kotlin.Unit>> = buildList {
                if (session is OnlineSession) add("Players" to { if (gameInfo != null) showPlayers = true else toast("Loading players…") })
                if (session is OnlineSession) add("Game settings" to { if (gameInfo != null) showGameSettings = true else toast("Loading the game…") })
                // only where the open question can carry the switch to the server: the player's own move or placement
                if (online && editSession != null && EditHelper.editAllowed(session, pending) && (editMode || gameInfo?.editAutoAccept != false)) {
                    // not known yet whether the game allows it: the switch would become a request on the server
                    add((if (editMode) "End edit mode" else "Edit mode") to { if (editMode || gameInfo != null) switchEditMode(!editMode) else toast("Loading the game…") })
                }
                // a game that does not allow it yet: its players agree once, with a request that waits for them (#118)
                if (session is OnlineSession && onlineInfo != null && !onlineInfo.editAutoAccept && !resigned) {
                    val request = onlineInfo.editOffer
                    when {
                        request == null -> add("Ask for edit mode" to { askEdit = true })
                        request.by == me -> add("Take back edit mode request" to { takeBackOffer(session, edit = true) })
                        else -> add(LobbyLists.endOfferText(request, me) to { shownOffer = true })
                    }
                }
                if (session is OnlineSession && !spectating) {
                    add("Standing orders" to { showOrders = true })
                    takeOverNames.forEach { name -> add("Take over $name" to { takeOverName = name }) }
                    if (opponents.isNotEmpty()) add("Report game" to { reportGame = true })
                }
                GameController.forumThread?.let { thread ->
                    add("Forum thread" to { onOpenForum(thread) })
                    if (!GameController.watching) add("Post save to forum" to {
                        scope.launch { manualPost = withContext(Dispatchers.Default) { GameController.manualForumPost() } }
                    })
                }
            }
            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                @Composable
                fun Entry(label: String, action: () -> kotlin.Unit) = DropdownMenuItem(text = { Text(label) }, onClick = { showMenu = false; action() })
                if (multiplayerMenu) {
                    DropdownMenuItem(
                        text = { Text("Multiplayer", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "back to the menu") },
                        onClick = { multiplayerMenu = false },
                    )
                    multiplayer.forEach { (label, action) -> Entry(label, action) }
                    // needs the seats and teams: the dialog tells what giving up does to the team
                    if (session is OnlineSession && !spectating && onlineInfo != null && !resigned) {
                        HorizontalDivider(Modifier.padding(vertical = 8.dp))
                        // ending the game together (#105): a game has one open offer at a time
                        val offer = onlineInfo.endOffer
                        when {
                            offer == null -> {
                                Entry("Offer a draw") { endOffer = true }
                                Entry("Ask to cancel the game") { endOffer = false }
                            }
                            offer.by == me -> Entry("Take back your offer") { takeBackOffer(session, edit = false) }
                            else -> Entry(LobbyLists.endOfferText(offer, me)) { shownOffer = false }
                        }
                        DropdownMenuItem(
                            text = { Text("Give up", color = MaterialTheme.colorScheme.error) },
                            onClick = { showMenu = false; showResign = true },
                        )
                    }
                    return@DropdownMenu
                }
                // the one used most comes first, far from the ones that end the game
                // a fresh start: the units are read as they stand now (only a look at the map keeps the setup)
                Entry("Battle calculator") { calcViewing = false; calcTerritory = selectedTerritory; calcState.fresh(); showCalc = true }
                Entry("Game info") { openGameInfo() }
                Entry(if (showDetails) "Hide details panel" else "Show details panel") { showDetails = !showDetails }
                Entry("Save game") { showSaveDialog = true }
                // offered while the map is free in a human's own phase; while on, always, so it can be switched off;
                // online it stands under "Multiplayer": the other players have a say
                if (!online && editSession != null && (EditHelper.editAllowed(session, pending) || editMode)) {
                    DropdownMenuItem(
                        text = { Text("Edit mode") },
                        trailingIcon = if (editMode) { { Icon(Icons.Filled.Check, contentDescription = "on") } } else null,
                        onClick = { showMenu = false; switchEditMode(!editMode) },
                    )
                }
                Entry("Settings") { showSettings = true }
                // a single entry (a spectator's, a watched forum game's) needs no menu of its own
                if (multiplayer.size == 1) multiplayer.forEach { (label, action) -> Entry(label, action) }
                else if (multiplayer.isNotEmpty()) DropdownMenuItem(
                    text = { Text("Multiplayer") },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // a teammate waits to be taken over: not hidden one level down
                            if (takeOverNames.isNotEmpty()) Badge { Text("${takeOverNames.size}") }
                            Icon(Icons.Filled.ChevronRight, contentDescription = null)
                        }
                    },
                    onClick = { multiplayerMenu = true },
                )
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                Entry("Quit to menu") { showQuitDialog = true }
            }
        }
    }

    // keep floating elements away from rounded display corners, camera cutouts and visible system bars: hidden bars
    // (fullscreen) count zero, but they are visible with fullscreen off or when another screen showed them again
    // (a game opened from "Decide now" or the end screen), and then the header must not sit under the clock
    val cornerInset = roundedCornerInset()
    // minus what a parent consumed: the defender banner above the app takes the status bar
    var consumedInsets by remember { mutableStateOf(WindowInsets(0)) }
    val barsAndCutout = WindowInsets.systemBars.union(WindowInsets.displayCutout).exclude(consumedInsets)
    val edgeInsets = barsAndCutout.asPaddingValues()
    val layoutDirection = LocalLayoutDirection.current
    val edgeStart = maxOf(edgeInsets.calculateStartPadding(layoutDirection), cornerInset, 8.dp)
    val edgeEnd = maxOf(edgeInsets.calculateEndPadding(layoutDirection), cornerInset, 8.dp)
    val edgeTop = maxOf(edgeInsets.calculateTopPadding(), 6.dp)
    val edgeBottom = maxOf(edgeInsets.calculateBottomPadding(), 6.dp)

    /** Flag of the owner, name and value of the tapped territory; top right in landscape, bottom left in portrait. */
    /** [fixed]: one size for every territory, a long name shrinks to fit the box (portrait). */
    val territoryChip: @Composable (Modifier, Boolean) -> kotlin.Unit = { chipModifier, fixed ->
        selectedSnapshot?.let { t ->
            val ownerFlag = remember(t.ownerName, images) {
                if (t.isWater) null else images.getNow("flags/${t.ownerName}.png", listOf("flags/${t.ownerName}.png", "flags/${t.ownerName}_small.png"))
            }
            // a tap shows what the terrain does, with its image large, and everything the territory gives
            val details = t.effects.isNotEmpty() || t.otherYield.isNotEmpty()
            OverlayChip(if (details) chipModifier.clickable(onClickLabel = "show the terrain effects and resources") { showEffects = true } else chipModifier) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = if (fixed) Modifier.fillMaxWidth() else Modifier) {
                    if (ownerFlag != null) {
                        Image(ownerFlag.asImageBitmap(), contentDescription = t.ownerName, modifier = Modifier.height(20.dp).widthIn(max = 34.dp))
                        Spacer(Modifier.width(8.dp))
                    }
                    // the line height follows the shrunk font, else two lines never fit the fixed box
                    val nameStyle = MaterialTheme.typography.titleSmall.let { if (fixed) it.copy(lineHeight = 1.15.em) else it }
                    Text(
                        t.name,
                        style = nameStyle,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        autoSize = if (fixed) TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = nameStyle.fontSize) else null,
                        modifier = Modifier.weight(1f, fill = fixed),
                    )
                    // icons as they are; one info icon for all effects that have none or only a strip of text
                    val icons = t.effects.map { it to rememberEffectImage(it, images)?.takeUnless(::isStrip) }
                    icons.forEach { (effect, icon) ->
                        if (icon != null) {
                            Spacer(Modifier.width(6.dp))
                            Image(icon.asImageBitmap(), contentDescription = effect.name, modifier = Modifier.size(18.dp))
                        }
                    }
                    // ... and for what the territory gives besides PUs (mana, construct, ...): the chip has no room for it
                    val more = icons.filter { it.second == null }.map { it.first.name } + listOfNotNull(t.otherYield.ifEmpty { null })
                    if (more.isNotEmpty()) {
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Filled.Info, contentDescription = more.joinToString(), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    }
                    if (!t.isWater) {
                        Spacer(Modifier.width(10.dp))
                        Surface(color = Color(0xFF2B2B2B), shape = MaterialTheme.shapes.small) {
                            Text(
                                (if (t.isVictoryCity) "★ " else "") + "${t.production} PU",
                                color = Color(0xFFFFE178),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    /** The awake units that can still move, shown beside the arrows in landscape (portrait has no room). */
    val unitsLeft by produceState<Int?>(null, showScroller && landscape, pending, snapshot, sleepingUnits) {
        val request = pending as? MoveRequest
        value = if (!showScroller || !landscape || request == null) null else withContext(Dispatchers.Default) {
            runCatching {
                MoveHelper.scrollerStops(session, request.player, request.nonCombat).sumOf { (_, units) -> units.count { it.id !in sleepingUnits } }
            }.getOrNull()
        }
    }

    /** Bottom left, where the thumb is; portrait gives it a line of its own above the phase buttons. */
    val unitScroller: @Composable () -> kotlin.Unit = {
        UnitScrollerBar(
            left = unitsLeft,
            sleeping = moveUnits.isNotEmpty() && moveUnits.all { it.id in sleepingUnits },
            onPrevious = { scrollUnits(forward = false) },
            onNext = { scrollUnits(forward = true) },
            onSleep = ::toggleSleep,
            onWakeAll = ::wakeAllUnits,
        )
    }

    val mapArea: @Composable (Modifier) -> kotlin.Unit = { areaModifier ->
        Box(if (editMode) areaModifier.border(3.dp, MaterialTheme.colorScheme.error) else areaModifier) {
            MapView(
                snapshot = shown,
                mapData = session.mapData,
                images = images,
                state = mapState,
                selectedTerritory = selectedTerritory,
                originTerritory = moveFrom?.name,
                destinationTerritory = movePlan?.to?.name,
                highlighted = highlighted,
                selectedUnits = selectedUnitSet,
                route = routePoints,
                routeSteps = movePlan?.description?.route?.numberOfSteps() ?: (previewRoute.size - 1).coerceAtLeast(0),
                battleSites = battleSites,
                battlePulse = battlePulse,
                showTerritoryNames = settings.showTerritoryNames,
                showTerritoryValues = settings.showTerritoryValues,
                unitScale = settings.unitScale,
                counterScale = settings.counterScale,
                showRelief = settings.showRelief,
                qualityFactor = settings.mapQuality.extraSample,
                onTap = ::onTap,
                onDoubleTap = ::onDoubleTap,
                onLongPress = ::onDoubleTap,
                modifier = Modifier.fillMaxSize().onConsumedWindowInsetsChanged { consumedInsets = it },
            )

            // top left: round / player / step (landscape only, portrait has the app bar) and the hint
            // top of the map: the turn progress strip alone at the top center, the nation below it on
            // the left, menu and the tapped territory on the right with room to breathe
            if (calcPicking) {
                // while the calculator waits for a territory: a hint with a way out
                OverlayChip(Modifier.align(Alignment.TopCenter).padding(top = edgeTop + if (landscape) 30.dp else 48.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Tap a territory for the calculator", style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.width(6.dp))
                        IconButton(onClick = { calcPicking = false; showCalc = true }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Filled.Close, contentDescription = "cancel", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            // at the bottom, where a player's phase panel would be: battle panels cover the top
            if (session is OnlineSession && spectating) {
                val copyVersion by GameController.dataVersion.collectAsState()
                // read with dataVersion, which bumps on every new copy
                key(copyVersion) {
                    val save = session.connection.version
                    StatusPill(
                        "Watching · $save",
                        Icons.Filled.Visibility,
                        Modifier.align(Alignment.BottomCenter).padding(bottom = 48.dp)
                            .clearAndSetSemantics { contentDescription = "Watching, save $save, a few saves behind" },
                    )
                }
            }
            if (turnSteps.isNotEmpty()) {
                TurnStepStrip(
                    steps = turnSteps,
                    currentStep = currentTurnStep,
                    optional = optionalPhase,
                    suffix = when {
                        GameController.watching -> "watching"
                        !status.isHumanTurn && aiSeconds >= 5 -> "${aiSeconds}s"
                        else -> ""
                    },
                    // portrait has the app bar above the map; landscape reaches the top edge
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = if (landscape) edgeTop else 0.dp),
                )
            }
            if (landscape) {
                OverlayChip(Modifier.align(Alignment.TopStart).padding(start = edgeStart, top = edgeTop)) {
                    PlayerHeader(
                        status = status,
                        gameName = session.gameData.gameName,
                        resourceLine = resourceLine,
                        images = images,
                        playerColor = playerColor,
                        separator = " · ",
                        compact = true,
                        onFlagTap = ::jumpToCapital,
                        playerSuffix = turnSuffix,
                    )
                }
            }
            if (landscape) {
                // nation (left), turn strip (middle), tapped territory and menu (right): one row
                Row(
                    Modifier.align(Alignment.TopEnd).padding(top = edgeTop, end = edgeEnd),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (editMode) {
                        EditModeChip(onClose = { switchEditMode(false) }, modifier = Modifier)
                        Spacer(Modifier.width(4.dp))
                    }
                    Box(Modifier.widthIn(max = 240.dp)) { territoryChip(Modifier, false) }
                    Spacer(Modifier.width(4.dp))
                    menu()
                }
            }
            // the phase banner is further down, so it covers the online clock bar too
            if (editTools) {
                editTool?.let { tool ->
                    // where the calculator's hint sits: below the turn strip
                    OverlayChip(Modifier.align(Alignment.TopCenter).padding(top = edgeTop + if (landscape) 30.dp else 48.dp)) {
                        Text("${tool.label}: tap a territory", style = MaterialTheme.typography.labelLarge)
                    }
                }
                EditToolStrip(
                    active = editTool,
                    showTechs = techEnabled,
                    onSelect = ::selectEditTool,
                    // between the top row (menu, chips) and the phase buttons at the bottom
                    modifier = Modifier.align(Alignment.CenterEnd).padding(end = edgeEnd, top = edgeTop + 48.dp, bottom = edgeBottom + 64.dp),
                )
            }

            // turn progress: one symbol per step of this nation's turn, the current one lit
            // the battle window
            if (currentBattle != null && battleVisible) {
                // the window may use the space between the turn strip and the action buttons at
                // the bottom, never more: on small screens its middle part scrolls instead. The
                // action row only holds buttons in the move, place, purchase, politics, user action
                // and end turn phases.
                val actionsBelow = pending is MoveRequest || pending is PlaceRequest || pending is PurchaseRequest ||
                    pending is PoliticsRequest || pending is UserActionRequest || pending is EndTurnRequest ||
                    (dialogHidden && pending != null) // the "Answer" button of a question put away
                BoxWithConstraints(
                    Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxSize()
                        .padding(
                            top = edgeTop + (if (landscape) 30.dp else 48.dp) + topOverlayHeight,
                            start = edgeStart,
                            end = edgeEnd,
                            bottom = edgeBottom + if (actionsBelow) 60.dp else 8.dp,
                        ),
                ) {
                    val battleAsks = casualtyRequest != null || battleQuestion != null
                    CompositionLocalProvider(LocalAskOpponent provides askOpponent) { BattleWindow(
                        onShowMap = if (battleAsks) ({ dialogHidden = true }) else null,
                        battle = currentBattle,
                        images = images,
                        compact = landscape,
                        notice = casualtyNotice,
                        casualtyRequest = casualtyRequest,
                        question = battleQuestion,
                        showHelp = settings.showBattleHelp,
                        onDismissHelp = { AppSettings.update { it.copy(showBattleHelp = false) } },
                        strengths = battleStrengths,
                        colorOf = { name -> runCatching { Color(session.mapData.getPlayerColor(name).rgb) }.getOrNull() },
                        onDismiss = { hiddenBattleId = currentBattle.id },
                        modifier = Modifier.align(Alignment.TopCenter).heightIn(max = maxHeight)
                            // put away to look at the map: measured but not placed, so it is neither drawn nor
                            // touched, and stays composed with the losses chosen so far
                            .then(if (battleAsks && dialogHidden) Modifier.layout { m, c -> m.measure(c); layout(0, 0) {} } else Modifier),
                    ) }
                }
            }
            // after the battle window, so drawn over it: a lost connection stays in sight
            // (the window also starts below it, see topOverlayHeight)
            val density = LocalDensity.current
            Column(
                Modifier.align(Alignment.TopCenter).padding(top = edgeTop + if (landscape) 30.dp else 48.dp)
                    .onSizeChanged { topOverlayHeight = with(density) { it.height.toDp() } },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                // the way back to a calculator put away to look at the map; the X gives its setup up
                if (calcViewing && !calcPicking) {
                    OverlayChip {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { calcViewing = false; showCalc = true }) { Text("Back to calculator") }
                            IconButton(onClick = { calcViewing = false }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Filled.Close, contentDescription = "close calculator", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                onlineState?.let { state ->
                    OverlayChip { Text(state, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error) }
                }
                // the player to move closed the app: nobody stares at the map waiting for them
                val presence by Social.presence.collectAsState()
                val turn = onlineInfo?.turn
                // in my own phase the server waits for somebody else (the defender's losses, a scramble, an offer):
                // without a word it looks like a dead connection
                val myStep = onlineInfo?.seats?.any { it.nation == status.playerName && it.username == me } == true
                val decides = turn?.username?.takeIf { !turn.ai && it != me && myStep && pending == null }
                // my step without a question: the answer is on its way or the server works on it. Said after a moment, so a
                // link that died under the answer does not look like a missing button until the ping notices it (#110).
                // Only while the server says it is this player's move: not while the AI plays the seat or another player is asked
                val unasked = online && status.isHumanTurn && pending == null && onlineState == null && gameOver == null &&
                    turn != null && turn.username == me && !turn.ai
                val serverQuiet by produceState(false, unasked) {
                    value = false
                    if (unasked) {
                        delay(SERVER_QUIET_MS)
                        value = true
                    }
                }
                when {
                    decides != null -> OverlayChip {
                        Text(if (isAway(turn, me, presence)) "Waiting for $decides, who is away" else "Waiting for $decides to decide", style = MaterialTheme.typography.labelLarge)
                    }
                    turn != null && isAway(turn, me, presence) -> OverlayChip { Text("${turn.username} is away", style = MaterialTheme.typography.labelLarge) }
                    serverQuiet -> OverlayChip { Text("Waiting for the server…", style = MaterialTheme.typography.labelLarge) }
                }
            }
            // the phase banner shows for a moment over everything
            AnimatedVisibility(
                visible = bannerVisible && banner != null,
                enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                exit = fadeOut() + slideOutVertically(targetOffsetY = { -it / 2 }),
                modifier = Modifier.align(Alignment.TopCenter).padding(top = edgeTop + if (landscape) 52.dp else 8.dp, start = edgeStart, end = edgeEnd),
            ) {
                banner?.let { shown ->
                    // isHumanTurn means this device's player: online another human's turn is no AI turn either; read
                    // here, not when the banner is made, as the game's info may arrive while it shows
                    val otherHuman = gameInfo?.seats?.any { it.nation == shown.player && it.kind == "HUMAN" } == true
                    PhaseBannerCard(if (otherHuman) PhaseBanner(shown.player, shown.step, shown.round, true) else shown, images, playerColor)
                }
            }

            // bottom: move confirmation, phase actions (right) and the territory status line
            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = edgeStart, end = edgeEnd, bottom = edgeBottom)) {
                // what is left to place, as the desktop's place panel lists it (read again after every placement)
                (pending as? PlaceRequest)?.let { place ->
                    val toPlace = remember(place, madeMoves) { MoveHelper.unitsToPlace(session, place.player) }
                    if (toPlace.isNotEmpty()) PlaceQueue(toPlace, images, Modifier.align(Alignment.CenterHorizontally).padding(bottom = 6.dp))
                }
                aiMove?.let { move ->
                    // what the AI just moved: flag, units, from -> to
                    val flag = remember(move.player, images) {
                        images.getNow("flags/${move.player}.png", listOf("flags/${move.player}.png", "flags/${move.player}_small.png"))
                    }
                    OverlayChip(Modifier.align(Alignment.CenterHorizontally).padding(bottom = 6.dp).widthIn(max = 420.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (flag != null) {
                                Image(flag.asImageBitmap(), contentDescription = move.player, modifier = Modifier.height(18.dp).widthIn(max = 30.dp))
                                Spacer(Modifier.width(6.dp))
                            }
                            move.units.groupBy { it.type to it.owner }.entries.take(4).forEach { (key, units) ->
                                UnitIcon(images, key.first, key.second, size = 22)
                                Text("×${units.size} ", style = MaterialTheme.typography.labelMedium)
                            }
                            Text(
                                "${move.route.first()} → ${move.route.last()}",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                replayIndex?.let { index ->
                    replayList.getOrNull(index)?.let { item ->
                        OverlayChip(Modifier.align(Alignment.CenterHorizontally).padding(bottom = 6.dp)) {
                            ReplayChip(
                                item = item,
                                index = index,
                                total = replayList.size,
                                images = images,
                                onPrevious = { showReplay(replayList, index - 1) },
                                onNext = { showReplay(replayList, index + 1) },
                                onClose = ::closeReplay,
                                busy = historyBusy,
                            )
                        }
                    }
                }
                movePlan?.let { plan ->
                    MoveConfirmCard(
                        plan = plan,
                        images = images,
                        onConfirm = { confirmMove(plan) },
                        onCancel = { movePlan = null },
                        modifier = Modifier.align(Alignment.CenterHorizontally).padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
                phaseEndConfirm?.let { confirm ->
                    // the X keeps the phase open, the check ends it
                    PhaseEndCard(
                        confirm = confirm,
                        onCancel = { phaseEndConfirm = null },
                        onConfirm = { phaseEndConfirm = null; confirm.proceed() },
                        modifier = Modifier.align(Alignment.End).padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }
                // a line of its own in portrait: beside the phase buttons there is no room for it
                if (showScroller && !landscape) Box(Modifier.padding(start = 12.dp, top = 6.dp)) { unitScroller() }
                Row(
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    if (!landscape) {
                        Box(Modifier.weight(1f).padding(end = 8.dp), contentAlignment = Alignment.BottomStart) {
                            // one size for every territory: as tall as the phase buttons, as wide as the room
                            // beside the three icon buttons of a move (Material buttons are at least 58dp wide);
                            // fewer buttons leave a gap, wider ones (Buy) narrow the box and with it the chip
                            val chipWidth = configuration.screenWidthDp.dp - edgeStart - edgeEnd - 24.dp - 8.dp - (3 * 58 + 2 * 8).dp
                            territoryChip(Modifier.size(chipWidth, 46.dp), true)
                        }
                    } else {
                        Box(Modifier.weight(1f)) { if (showScroller) unitScroller() }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PhaseActions(
                        session = session,
                        pendingRequest = pending,
                        onBackToGame = if (inHistory) ::closeReplay else null,
                        gameOver = gameOver,
                        hasSelection = moveFrom != null,
                        onClearSelection = ::clearSelection,
                        onUndo = { showMoves = true },
                        onDone = { confirm ->
                            when {
                                // a lone battle is fought without the battle list, so warn before combat move ends
                                // (online the server switches edit mode off when the phase ends)
                                editMode && !online && (pending as? MoveRequest)?.nonCombat == false -> editModeEndMove = confirm
                                // units left unplaced are lost: asked whatever the settings say, as on the desktop
                                pending is PlaceRequest && confirm.message.isNotEmpty() -> phaseEndConfirm = confirm
                                settings.confirmPhaseEnd -> phaseEndConfirm = confirm
                                else -> confirm.proceed()
                            }
                        },
                        onQuit = leaveFinished,
                        movesCount = madeMoves.size,
                        onOpenDialog = { dialogHidden = false },
                        questionHidden = dialogHidden,
                        iconOnly = !landscape,
                        openingEndTurn = openingEndTurn,
                    )
                    }
                }
            }
        }
    }

    /** The details panel: beside the map in landscape, below it in portrait. */
    val sidePanel: @Composable () -> kotlin.Unit = {
        SidePanel(
            status = status,
            gameName = session.gameData.gameName,
            resourceLine = resourceLine,
            images = images,
            playerColor = playerColor,
            territory = selectedSnapshot,
            moveFrom = moveFrom,
            moveUnits = moveUnits,
            battle = currentBattle,
            stats = shown?.stats ?: emptyList(),
            showVictoryCities = shown?.hasVictoryCities ?: false,
            history = snapshot?.history ?: emptyList(),
            objectives = snapshot?.objectives ?: emptyList(),
            onFlagTap = ::jumpToCapital,
            onShowEvent = ::showHistoryEvent,
            onReplay = ::replayLastTurns,
            movesThisPhase = {
                if (pending is MoveRequest || pending is PlaceRequest) {
                    Text(
                        if (pending is PlaceRequest) "Placements this phase" else "Moves this phase",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
                    )
                    MovesList(
                        moves = madeMoves,
                        images = images,
                        onShowRoute = { previewRoute = it.routeTerritories },
                        onUndo = ::undoMove,
                        compact = true,
                    )
                }
            },
        )
    }

    // Beside the map no Scaffold insets: the map runs under the camera cutout and the system bars
    // (their insets left a blank strip at a side that showed the bare base tiles); the floating
    // controls keep their own distance (edgeStart ...), the panels pad themselves.
    val panelInsets = barsAndCutout.only(WindowInsetsSides.End + WindowInsetsSides.Vertical)
    val snackbarHost: @Composable () -> kotlin.Unit = {
        SnackbarHost(snackbarHostState, Modifier.windowInsetsPadding(barsAndCutout.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))) { DismissableSnackbar(it) }
    }
    Box(Modifier.fillMaxSize()) {
    if (landscape) {
        Scaffold(snackbarHost = snackbarHost, contentWindowInsets = WindowInsets(0)) {
            Row(Modifier.fillMaxSize()) {
                mapArea(Modifier.weight(1f).fillMaxHeight())
                if (showDetails) {
                    VerticalDivider()
                    Surface(tonalElevation = 3.dp, modifier = Modifier.fillMaxHeight()) {
                        Box(Modifier.windowInsetsPadding(panelInsets).width(SIDE_PANEL_WIDTH)) { sidePanel() }
                    }
                }
            }
        }
    } else {
        // maps with many resources (mana, diplomacy, ...) wrap the header: the bar grows by the extra lines
        var headerWrap by remember { mutableIntStateOf(0) }
        Scaffold(
            topBar = {
                TopAppBar(
                    expandedHeight = TopAppBarDefaults.TopAppBarExpandedHeight + with(LocalDensity.current) { headerWrap.toDp() },
                    colors = if (editMode) TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        titleContentColor = MaterialTheme.colorScheme.onError,
                        actionIconContentColor = MaterialTheme.colorScheme.onError,
                    ) else TopAppBarDefaults.topAppBarColors(),
                    title = {
                        Column {
                            if (editMode) Text("EDIT MODE", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            PlayerHeader(
                                status = status,
                                gameName = session.gameData.gameName,
                                resourceLine = resourceLine,
                                images = images,
                                playerColor = playerColor,
                                separator = "  ·  ",
                                large = true,
                                compact = true,
                                onFlagTap = ::jumpToCapital,
                                playerSuffix = turnSuffix,
                                onWrap = { headerWrap = it },
                            )
                        }
                    },
                    actions = {
                        if (editMode) {
                            IconButton(onClick = { switchEditMode(false) }) { Icon(Icons.Filled.Close, contentDescription = "Turn off edit mode") }
                        }
                        menu()
                    },
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) { DismissableSnackbar(it) } },
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                mapArea(Modifier.weight(1f).fillMaxWidth())
                if (showDetails) {
                    HorizontalDivider()
                    val windowHeight = LocalWindowInfo.current.containerSize.height
                    val panelHeight = with(LocalDensity.current) { (windowHeight * 0.42f).toDp() }
                    Surface(tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth().height(panelHeight)) {
                        sidePanel()
                    }
                }
            }
        }
    }

    // full screen pages over the game; plain composables, not dialog windows, so they survive
    // orientation, text size and layout changes made inside them
    if (showChat && chatChannel != null) {
        BackHandler { showChat = false }
        GameChatSheet(chatChannel, me) { showChat = false }
    }
    if (showGameSettings && gameInfo != null) FullScreenPage(onBack = { showGameSettings = false }) {
        GameSettingsPage(gameInfo, session.gameData) { showGameSettings = false }
    }
    if (showPlayers && gameInfo != null) PlayersSheet(gameInfo, status.playerName, images) { showPlayers = false }
    if (showOrders && session is OnlineSession) {
        val myNations = gameInfo?.seats.orEmpty().filter { it.username == me }.map { it.nation }
        StandingOrdersSheet(session, autoCasualties = gameInfo?.autoCasualties == true, nations = myNations, images = images) { showOrders = false }
    }
    takeOverName?.let { name -> if (session is OnlineSession) TakeOverDialog(session, name, onDismiss = { takeOverName = null }, onDone = { infoReload++ }) }
    if (reportGame && session is OnlineSession) {
        val chosen = reportedPlayer ?: opponents.singleOrNull()
        if (chosen != null) {
            ReportDialog(chosen, "game", gameId = session.gameId, onDismiss = { reportGame = false; reportedPlayer = null })
        } else {
            AppDialog(
                title = "Report which player?",
                onDismiss = { reportGame = false },
                buttons = { TextButton(onClick = { reportGame = false }) { Text("Cancel") } },
            ) {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    opponents.forEach { TextButton(onClick = { reportedPlayer = it }) { Text(it) } }
                }
            }
        }
    }
    if (showResign && session is OnlineSession) {
        ResignDialog(session, onlineInfo, me, onDismiss = { showResign = false }) {
            showResign = false
            GameController.quit()
            onQuit()
        }
    }
    if (session is OnlineSession) {
        val alone = onlineInfo?.seats?.none { it.username != null && it.username != me && !it.resigned } == true
        endOffer?.let { draw ->
            OfferEndDialog(session, draw, alone, onDismiss = { endOffer = null }) {
                endOffer = null
                infoReload++
                // with nobody else left the game has ended: its result shows instead
                if (it.status == "running") toast("The other players are asked")
            }
        }
        if (askEdit) OfferEditDialog(session, alone, onDismiss = { askEdit = false }) {
            askEdit = false
            infoReload++
            // with nobody else left it is allowed at once: the reloaded info says so
            if (!it.editAutoAccept) toast("The other players are asked")
        }
        // another player's offer shows by itself once, and again from the menu
        onlineInfo?.takeIf { !resigned }?.let(LobbyLists::offers).orEmpty()
            .firstOrNull { it.by != me && (shownOffer == it.edit || (me !in it.accepted && (it.edit to it.expiresAt) !in offersPutOff)) }?.let { offer ->
                val close = {
                    // the other offer's dialog, asked for from the menu, still follows
                    if (shownOffer == offer.edit) shownOffer = null
                    offersPutOff = offersPutOff + (offer.edit to offer.expiresAt)
                }
                // a dialog of its own per offer: the next one does not start with this one's error or wait
                key(offer.edit, offer.expiresAt) {
                    AnswerEndOfferDialog(session, offer, me, onDismiss = close) {
                        close()
                        infoReload++
                    }
                }
            }
    }
    if (showSettings) FullScreenPage(onBack = { showSettings = false }) { SettingsScreen(onBack = { showSettings = false }) }
    selectedSnapshot?.takeIf { showEffects && (it.effects.isNotEmpty() || it.otherYield.isNotEmpty()) }?.let { t ->
        AppDialog(
            title = t.name,
            subtitle = if (t.otherYield.isEmpty()) null else "Gives ${t.yieldText("PUs")} a turn",
            onDismiss = { showEffects = false },
            buttons = {},
        ) {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) { TerritoryEffects(t.effects, images, iconSize = 56.dp) }
        }
    }
    if (showCalc) FullScreenPage(onBack = { showCalc = false }) {
        BattleCalcScreen(
            session = session,
            images = images,
            territoryName = calcTerritory,
            attackerName = calcAttacker ?: status.playerName,
            state = calcState,
            onBack = { showCalc = false },
            onViewMap = { showCalc = false; calcViewing = true },
            onPickOnMap = { showCalc = false; calcPicking = true },
            onAttacker = { calcAttacker = it },
        )
    }
    gameNotes?.let { notes ->
        FullScreenPage(onBack = { gameNotes = null }) {
            Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                Row(Modifier.fillMaxWidth().padding(start = 4.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { gameNotes = null }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "back") }
                    Text(session.gameData.gameName, style = MaterialTheme.typography.titleMedium)
                }
                // like the desktop Help menu: the map's notes and the "Unit Help" table, plus the
                // desktop "Show Politics Panel" on maps whose relations change and the technologies
                // saved by name: a tab that is still loading (Tech) comes back once it is there
                var notesTab by rememberSaveable { mutableStateOf(gameInfoTab ?: if (notes.isBlank()) "Units" else "Notes") }
                val relations = snapshot?.relationships.orEmpty()
                val techs by produceState(emptyList<TechInfo>(), session) { value = withContext(Dispatchers.Default) { techInfos(session) } }
                val notesTabs = listOf("Notes", "Units") +
                    (if (relations.isEmpty()) emptyList() else listOf("Diplomacy")) +
                    (if (techs.isEmpty()) emptyList() else listOf("Tech")) + "Dice"
                val shownTab = notesTab.takeIf { it in notesTabs } ?: notesTabs.first()
                // scrollable, so four tabs in portrait keep "Diplomacy" on one line
                PrimaryScrollableTabRow(selectedTabIndex = notesTabs.indexOf(shownTab), edgePadding = 0.dp) {
                    notesTabs.forEach { label ->
                        Tab(selected = shownTab == label, onClick = { notesTab = label }, text = { Text(label, maxLines = 1) })
                    }
                }
                when (shownTab) {
                    "Notes" -> if (notes.isBlank()) {
                        Text("This map has no game notes.", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(16.dp))
                    } else {
                        GameNotesView(notes, notesBaseUrl, Modifier.fillMaxWidth().weight(1f))
                    }
                    "Diplomacy" -> Box(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(16.dp)) { DiplomacyView(relations, images) }
                    "Tech" -> TechList(techs, images)
                    "Dice" -> DiceStatsView(session, images, Modifier.weight(1f))
                    else -> {
                        val units by produceState<Map<GamePlayer, List<UnitStatsEntry>>?>(null, session) {
                            value = withContext(Dispatchers.Default) { unitStatsByPlayer(session) }
                        }
                        units?.let { UnitStatsList(it, images, status.playerName) }
                            ?: Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    }
                }
            }
        }
    }
    }

    editModeEndMove?.let { confirm ->
        EditModeBattleWarning(
            onDismiss = { editModeEndMove = null },
            // with edit mode off the phase ends as after any Done: asked first when the setting says so
            onTurnOff = {
                editModeEndMove = null
                switchEditMode(false) { if (settings.confirmPhaseEnd) phaseEndConfirm = confirm else confirm.proceed() }
            },
        )
    }

    // dialogs driven by engine questions; those that must be answered offer "Ask opponent" in a forum game
    CompositionLocalProvider(LocalAskOpponent provides askOpponent, LocalMapPeek provides dialogHiddenState) {
    when (val request = pending) {
        is PurchaseRequest -> {
            val capacity = remember(request) { MoveHelper.placementCapacity(session, request.player) }
            if (!dialogHidden) {
                PurchaseDialog(request, images, capacity, counts = purchaseCounts, onShowMap = { dialogHidden = true })
            }
        }
        is BattleRequest -> if (editMode && !online) {
            EditModeBattleWarning(onTurnOff = { switchEditMode(false) })
        } else {
            BattleListDialog(request)
        }
        is ConfirmRequest -> if (battleQuestion == null) ConfirmDialog(request)
        is CasualtyRequest -> if (casualtyRequest == null) CasualtyDialog(request, images)
        is SelectTerritoryRequest -> TerritoryPickerDialog(request)
        is RetreatRequest -> if (battleQuestion == null) RetreatDialog(request)
        // hidden while the game info is open (its "Current relations" button opens it), back afterwards
        is PoliticsRequest -> if (!dialogHidden && gameNotes == null) PoliticsDialog(
            request,
            session,
            onShowRelations = if (snapshot?.relationships.isNullOrEmpty()) null else { { openGameInfo("Diplomacy") } },
            onShowMap = { dialogHidden = true },
        )
        is UserActionRequest -> if (!dialogHidden) UserActionDialog(request, session, onShowMap = { dialogHidden = true })
        is TechRequest -> TechDialog(request)
        is RepairRequest -> RepairDialog(request, images)
        is ScrambleRequest -> ScrambleDialog(request, images)
        is KamikazeRequest -> KamikazeDialog(request, images)
        is PickTerritoryAndUnitsRequest -> PickTerritoryAndUnitsDialog(request, images)
        is CasualtyNoticeRequest -> {
            // shown inside the battle window; without a battle window, continue right away
            if (currentBattle == null) LaunchedEffect(request) { request.complete(true) }
        }
        is SelectUnitsRequest -> if (battleQuestion == null) UnitPickerDialog(
            // one spec per request: the picker keeps its counts in remember(spec), and the battle
            // marker pulse recomposes this screen every frame while a battle is on the map
            remember(request) {
                UnitPickerSpec(
                    title = request.title,
                    message = request.message,
                    units = request.candidates,
                    max = request.max,
                    onConfirm = { request.complete(it) },
                    onCancel = { request.complete(emptyList()) },
                )
            },
            images,
        )
        is DiceFailedRequest -> DiceFailedDialog(request)
        is ForumTurnRequest -> {
            val context = LocalContext.current
            ForumTurnSheet(request) { thread, heldBack ->
                if (heldBack) {
                    android.widget.Toast.makeText(context, "Turn sent. The forum holds it for a moderator.", android.widget.Toast.LENGTH_LONG).show()
                }
                GameController.quit()
                onOpenForum(thread)
            }
        }
        else -> {}
    }
    }
    unitPicker?.let { UnitPickerDialog(it, images) }
    val territoryTool = editTool
    if (editSession != null) {
        editTerritory?.let { territory ->
            if (territoryTool != null) {
                // the tool stays active after the dialog, for the next territory
                EditTerritoryDialog(territoryTool, territory, editSession, images) { error -> editTerritory = null; error?.let(::toast) }
            }
        }
        editPlayerTool?.let { (tool, player) ->
            EditPlayerDialog(tool, editSession, player, images) { error -> editPlayerTool = null; error?.let(::toast) }
        }
    }
    messageDialog?.let { MessageDialog(it.title, it.text, it.images) { messageDialog = null } }
    var resultSeen by remember(session) { mutableStateOf(false) }
    gameOver?.takeIf { !it.replay && !resultSeen }?.let { result ->
        ResultDialog(result, session, images, onLeave = leaveFinished, onStay = { resultSeen = true })
    }
    if (showMoves) {
        MovesDialog(
            title = if (pending is PlaceRequest) "Placements this phase" else "Moves this phase",
            moves = madeMoves,
            images = images,
            onShowRoute = { move ->
                previewRoute = move.routeTerritories
                showMoves = false
                snapshot?.byName?.get(move.routeTerritories.last())?.let { mapState.centerOn(it.centerX.toFloat(), it.centerY.toFloat()) }
            },
            onUndo = ::undoMove,
            // online each undo waits for the server's next question: one move at a time
            onUndoAll = if (session is OnlineSession) null else ::undoAllMoves,
            onClose = { showMoves = false },
        )
    }

    manualPost?.let { post ->
        ForumSavePostDialog(post) { heldBack ->
            manualPost = null
            when (heldBack) {
                null -> {}
                true -> toast("Save posted. The forum holds it for a moderator.")
                false -> toast("Save posted to the forum thread.")
            }
            if (heldBack != null && post.question.isNotEmpty()) askedThread = post.thread
        }
    }
    askedThread?.let { thread ->
        AlertDialog(
            onDismissRequest = { askedThread = null },
            title = { Text("Question posted") },
            text = {
                Text(
                    "Stop here until your opponent answers? The game is saved at this question. Go on later with " +
                        "Load game, or with \"Open save\" on your post in the thread; it keeps posting to the thread.",
                )
            },
            confirmButton = {
                Button(onClick = {
                    askedThread = null
                    GameController.quit()
                    onOpenForum(thread)
                }) { Text("Wait for the answer") }
            },
            dismissButton = { TextButton(onClick = { askedThread = null }) { Text("Keep playing") } },
        )
    }
    if (showSaveDialog) {
        SaveGameDialog(
            defaultName = "${session.gameData.gameName} R${status.round}".replace(Regex("[^A-Za-z0-9 _-]"), ""),
            onSave = { name ->
                showSaveDialog = false
                scope.launch {
                    val result = withContext(Dispatchers.IO) {
                        runCatching { GameController.saveGame(MobileEngine.getSaveGamesFolder().resolve("$name.tsvg")) }
                    }
                    toast(if (result.isSuccess) "Saved as $name" else "Save failed: ${result.exceptionOrNull()?.message}")
                }
            },
            onCancel = { showSaveDialog = false },
        )
    }
    kamikazeConfirm?.let { plan ->
        val lost = plan.lostAir.groupBy { it.type.name }.entries.joinToString(", ") { (name, units) -> "${units.size} $name" }
        val ask = remember(plan) {
            ConfirmRequest(
                "Planes cannot return",
                "$lost cannot reach a friendly landing spot from ${plan.to.name} and will be lost at the end of the turn. " +
                    "The rules of this game allow it (Kamikaze Airplanes). Move anyway?",
            )
        }
        LaunchedEffect(ask) {
            val yes = withContext(Dispatchers.IO) { runCatching { ask.result.get() }.getOrDefault(false) }
            kamikazeConfirm = null
            if (yes) performMove(plan)
        }
        ConfirmDialog(ask)
    }
    if (showQuitDialog) {
        // remembered: a request made anew on every recomposition (an AI battle redraws the
        // screen constantly) would never see its answer
        val quit = remember {
            when {
                spectating -> ConfirmRequest("Stop watching?", "It continues on the server.")
                session is OnlineSession -> ConfirmRequest("Leave game?", "It continues on the server.")
                session is ReplaySession -> ConfirmRequest("Leave replay?", "")
                else -> ConfirmRequest("Quit game?", "Unsaved progress is lost.")
            }
        }
        LaunchedEffect(quit) {
            val yes = withContext(Dispatchers.IO) { runCatching { quit.result.get() }.getOrDefault(false) }
            showQuitDialog = false
            if (yes) {
                GameController.quit()
                onQuit()
            }
        }
        ConfirmDialog(quit)
    }
}

/**
 * How far floating content must stay from the left/right edge so the rounded display corners
 * (Pixel phones) do not cut it off: about 0.6 of the largest corner radius.
 */
@Composable
private fun roundedCornerInset(): Dp {
    val view = LocalView.current
    val density = LocalDensity.current
    // the system reports the corner radius from Android 12 on; older devices get a small margin
    if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S) return 12.dp
    val insets = view.rootWindowInsets ?: return 0.dp
    val radius = listOf(
        RoundedCorner.POSITION_TOP_LEFT,
        RoundedCorner.POSITION_TOP_RIGHT,
        RoundedCorner.POSITION_BOTTOM_LEFT,
        RoundedCorner.POSITION_BOTTOM_RIGHT,
    ).mapNotNull { insets.getRoundedCorner(it)?.radius }.maxOrNull() ?: 0
    return with(density) { (radius * 0.6f).toDp() }
}

private fun findActivity(context: Context): Activity? {
    var current: Context? = context
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

/** What the phase banner announces. */
class PhaseBanner(val player: String, val step: String, val round: Int, val human: Boolean)

/** The units still to place, by type with their count, and how to place them. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlaceQueue(units: List<Unit>, images: ImageCache, modifier: Modifier = Modifier) {
    OverlayChip(modifier.widthIn(max = 420.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            FlowRow(verticalArrangement = Arrangement.Center) {
                units.groupBy { it.type to it.owner }.forEach { (key, group) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        UnitIcon(images, key.first, key.second, size = 26)
                        Text("×${group.size} ", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            // not "with a factory": ships, bids and new factories go elsewhere
            Text("Tap a territory to place", style = MaterialTheme.typography.labelSmall)
        }
    }
}

/**
 * The phase announcement: the nation's flag and color, the phase in large type, nation and round
 * below, on a dark translucent card that slides in from the top.
 */
@Composable
private fun PhaseBannerCard(banner: PhaseBanner, images: ImageCache, playerColor: androidx.compose.ui.graphics.Color?) {
    val flag = remember(banner.player, images) {
        if (banner.player.isBlank()) null
        else images.getNow("flags/${banner.player}.png", listOf("flags/${banner.player}.png", "flags/${banner.player}_large.png"))
    }
    val accent = playerColor ?: MaterialTheme.colorScheme.primary
    Surface(
        color = androidx.compose.ui.graphics.Color(0xF0161A20),
        contentColor = androidx.compose.ui.graphics.Color.White,
        shape = MaterialTheme.shapes.large,
        shadowElevation = 8.dp,
        modifier = Modifier.widthIn(min = 260.dp, max = 440.dp),
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 16.dp, end = 20.dp, top = 12.dp, bottom = 10.dp)) {
                if (flag != null) {
                    Image(
                        flag.asImageBitmap(),
                        contentDescription = banner.player,
                        modifier = Modifier.height(34.dp).widthIn(max = 56.dp),
                    )
                    Spacer(Modifier.width(14.dp))
                } else {
                    Box(Modifier.size(34.dp).background(accent, MaterialTheme.shapes.small))
                    Spacer(Modifier.width(14.dp))
                }
                Column {
                    Text(
                        banner.step,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        buildString {
                            append(banner.player)
                            if (banner.round > 0) append("  ·  Round ").append(banner.round)
                            if (!banner.human) append("  ·  AI")
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = androidx.compose.ui.graphics.Color(0xFFD5D9E0),
                    )
                }
            }
            // the nation's map color as a bar along the bottom edge
            Box(Modifier.fillMaxWidth().height(4.dp).background(accent))
        }
    }
}

/** The phases every turn has; the others are optional and fold into these on the indicator. */
private val MAIN_PHASES = setOf("purchase", "combat", "noncombat", "place", "endturn")

/** The kind of phase a step belongs to, or null for engine-only steps (tech activation, bids, ...). */
internal fun stepKind(stepName: String): String? = when {
    stepName.isBlank() -> null
    GameStep.isTechStepName(stepName) -> "tech"
    GameStep.isPurchaseOrBidStepName(stepName) -> "purchase"
    GameStep.isMoveStepName(stepName) -> if (stepName.contains("NonCombat", true)) "noncombat" else "combat"
    GameStep.isBattleStepName(stepName) -> "battle"
    GameStep.isPlaceStepName(stepName) -> "place"
    GameStep.isPoliticsStepName(stepName) -> "politics"
    GameStep.isUserActionsStepName(stepName) -> "actions"
    GameStep.isEndTurnStepName(stepName) -> "endturn"
    else -> null
}

/** An icon for a game step, by its name: purchase, moves, battle, placement, end turn, politics, tech. */
internal fun stepIcon(stepName: String): androidx.compose.ui.graphics.vector.ImageVector = when {
    GameStep.isPurchaseOrBidStepName(stepName) -> Icons.Filled.ShoppingCart
    GameStep.isMoveStepName(stepName) -> if (stepName.contains("NonCombat", true)) Icons.Filled.Loop else Icons.AutoMirrored.Filled.ArrowForward
    GameStep.isBattleStepName(stepName) -> Icons.Filled.Whatshot
    GameStep.isPlaceStepName(stepName) -> Icons.Filled.AddLocationAlt
    GameStep.isEndTurnStepName(stepName) -> Icons.Filled.Flag
    GameStep.isPoliticsStepName(stepName) || GameStep.isUserActionsStepName(stepName) -> Icons.Filled.Handshake
    GameStep.isTechStepName(stepName) -> Icons.Filled.Science
    else -> Icons.Filled.Info
}

internal fun summarizeUnits(units: Collection<Unit>): String =
    units.groupBy { it.type.name }.entries.joinToString(", ") { "${it.value.size} ${it.key}" }

/** How long a hint or error stays on screen; the stock snackbar durations (4 s, 10 s) felt too long. */
private const val BRIEF_MESSAGE_MILLIS = 2000L

/** A tap takes the snackbar away at once: it sits over the move card and would block its X until it times out. */
@Composable
private fun DismissableSnackbar(data: SnackbarData) {
    Snackbar(data, Modifier.clickable(onClickLabel = "dismiss") { data.dismiss() })
}

/** Shows a snackbar for [BRIEF_MESSAGE_MILLIS] and takes it away again. */
private suspend fun showBriefly(host: SnackbarHostState, text: String) {
    val showing = kotlinx.coroutines.coroutineScope {
        val job = launch { host.showSnackbar(text, duration = SnackbarDuration.Indefinite) }
        delay(BRIEF_MESSAGE_MILLIS)
        host.currentSnackbarData?.dismiss()
        job
    }
    showing.cancel()
}

/**
 * The unit scroller: the arrows select the previous / next units that can still move, the moon puts
 * the selected units to sleep. A small check beside the moon shows that the selected units sleep (a
 * tap wakes them), and a long press wakes every unit.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun UnitScrollerBar(
    /** Units still to move, or null to leave the count out. */
    left: Int?,
    sleeping: Boolean,
    onPrevious: () -> kotlin.Unit,
    onNext: () -> kotlin.Unit,
    onSleep: () -> kotlin.Unit,
    onWakeAll: () -> kotlin.Unit,
) {
    Surface(color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f), shape = MaterialTheme.shapes.small) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPrevious) { Icon(Icons.Filled.ChevronLeft, contentDescription = "previous units") }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .combinedClickable(
                        role = Role.Button,
                        onClickLabel = if (sleeping) "wake" else "sleep",
                        onLongClickLabel = "wake all",
                        onLongClick = onWakeAll,
                        onClick = onSleep,
                    )
                    .semantics {
                        contentDescription = "sleep"
                        stateDescription = if (sleeping) "sleeping" else "awake"
                    },
            ) {
                Icon(Icons.Outlined.BedtimeOutlined, contentDescription = null)
                if (sleeping) {
                    // a bold check drawn by hand (the icon's stroke is thin), with a light rim so it stands out on the moon
                    val checkColor = MaterialTheme.colorScheme.primary
                    val rimColor = MaterialTheme.colorScheme.surface
                    Canvas(Modifier.align(Alignment.BottomEnd).padding(end = 4.dp, bottom = 4.dp).size(26.dp)) {
                        val check = Path().apply {
                            moveTo(size.width * 0.15f, size.height * 0.55f)
                            lineTo(size.width * 0.4f, size.height * 0.8f)
                            lineTo(size.width * 0.88f, size.height * 0.22f)
                        }
                        drawPath(check, rimColor, style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                        drawPath(check, checkColor, style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                }
            }
            IconButton(onClick = onNext) { Icon(Icons.Filled.ChevronRight, contentDescription = "next units") }
            if (left != null) {
                Text(
                    "$left left",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 10.dp),
                )
            }
        }
    }
}

/** Small translucent box for text floating on the map. */
@Composable
internal fun OverlayChip(modifier: Modifier = Modifier, content: @Composable () -> kotlin.Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
        shape = MaterialTheme.shapes.small,
        modifier = modifier,
    ) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalArrangement = Arrangement.Center) { content() }
    }
}

/**
 * Turn progress as a page indicator: a dot per step of this nation's turn, the current one large
 * and colored, with the current step's symbol and name beside it. Small enough to stay out of
 * the way at the top of the map.
 */
@Composable
private fun TurnStepStrip(
    steps: List<Pair<String, String>>,
    currentStep: String,
    modifier: Modifier = Modifier,
    optional: String = "",
    suffix: String = "",
) {
    val currentIndex = steps.indexOfFirst { it.first == currentStep }
    val mainName = steps.getOrNull(currentIndex)?.second ?: ""
    // "Combat Move · Battle" while an optional phase runs inside a main one
    val currentName = if (optional.isNotBlank()) listOf(mainName, optional).filter { it.isNotBlank() }.joinToString(" · ") else mainName
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        shape = MaterialTheme.shapes.small,
        modifier = modifier,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) {
            if (currentIndex >= 0) {
                Icon(stepIcon(currentStep), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    if (suffix.isBlank()) currentName else "$currentName · $suffix",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                )
                Spacer(Modifier.width(10.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                steps.forEachIndexed { index, _ ->
                    val current = index == currentIndex
                    val done = currentIndex >= 0 && index < currentIndex
                    Box(
                        Modifier
                            .size(if (current) 9.dp else 6.dp)
                            .background(
                                when {
                                    current -> MaterialTheme.colorScheme.primary
                                    done -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                                    else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f)
                                },
                                androidx.compose.foundation.shape.CircleShape,
                            ),
                    )
                    if (current && optional.isNotBlank()) {
                        // the small extra marker: an optional phase inside the current main phase
                        Box(
                            Modifier
                                .padding(start = 1.dp)
                                .size(5.dp)
                                .background(MaterialTheme.colorScheme.tertiary, androidx.compose.foundation.shape.CircleShape),
                        )
                    }
                }
            }
        }
    }
}

/** A page over the whole game screen that the back gesture closes. */
@Composable
private fun FullScreenPage(onBack: () -> kotlin.Unit, content: @Composable () -> kotlin.Unit) {
    BackHandler(onBack = onBack)
    Surface(Modifier.fillMaxSize().zIndex(10f)) { content() }
}

/** Icon plus a short word: readable for players who see poorly or read little English. */
@Composable
private fun ButtonLabel(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, iconOnly: Boolean = false) {
    Icon(icon, contentDescription = text, modifier = Modifier.size(22.dp))
    if (text.isNotBlank() && !iconOnly) {
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

/**
 * In edit mode the engine rolls no casualties for the human: losses are chosen freely, none by
 * default. Shown before the battles, with only the way out. [onDismiss] null: it must be answered.
 */
@Composable
private fun EditModeBattleWarning(onDismiss: (() -> kotlin.Unit)? = null, onTurnOff: () -> kotlin.Unit) {
    AppDialog(
        title = "Edit mode is on",
        subtitle = "Edit mode is on: battles would not kill anything. Turn off edit mode to fight normally.",
        onDismiss = onDismiss,
        buttons = { Button(onClick = onTurnOff) { Text("Turn off edit mode") } },
    ) {}
}

/** A question asked before a phase is ended, because phases cannot be re-entered. */
class PhaseEndConfirm(val title: String, val message: String, val button: String, val proceed: () -> kotlin.Unit)

/** The buttons that advance the game, bottom right of the map. */
@Composable
private fun PhaseActions(
    session: GameSession,
    pendingRequest: UiRequest<*>?,
    gameOver: GameResult?,
    hasSelection: Boolean,
    onClearSelection: () -> kotlin.Unit,
    onUndo: () -> kotlin.Unit,
    onDone: (PhaseEndConfirm) -> kotlin.Unit,
    onQuit: () -> kotlin.Unit,
    movesCount: Int = 0,
    /** Brings back a purchase, politics or action screen put away to look at the map. */
    onOpenDialog: () -> kotlin.Unit = {},
    /** A question of the engine is put away to look at the map: a button brings it back. */
    questionHidden: Boolean = false,
    /** Set while the map shows the past: the desktop's "Show Current Game" replaces the phase buttons. */
    onBackToGame: (() -> kotlin.Unit)? = null,
    /** Clear, Undo and Done as symbols only, for the narrow portrait screen. */
    iconOnly: Boolean = false,
    /** What the end-turn button reads when that step opens the nation's turn: it ends nothing, so it asks nothing. */
    openingEndTurn: String? = null,
) {
    val compactPadding = PaddingValues(horizontal = 14.dp)
    val buttonModifier = Modifier.heightIn(min = 46.dp)
    if (onBackToGame != null) {
        Button(onClick = onBackToGame, contentPadding = compactPadding, modifier = buttonModifier) { ButtonLabel(Icons.Filled.Close, "Back to game") }
        return
    }
    if (gameOver != null) {
        Button(onClick = onQuit, contentPadding = compactPadding, modifier = buttonModifier) { ButtonLabel(Icons.AutoMirrored.Filled.ArrowBack, "Menu") }
        return
    }
    when (pendingRequest) {
        is MoveRequest -> {
            if (hasSelection) {
                FilledTonalButton(onClick = onClearSelection, contentPadding = compactPadding, modifier = buttonModifier) { ButtonLabel(Icons.Filled.Clear, "Clear", iconOnly) }
            }
            val moves = movesCount
            FilledTonalButton(onClick = onUndo, enabled = moves > 0, contentPadding = compactPadding, modifier = buttonModifier) {
                ButtonLabel(Icons.AutoMirrored.Filled.Undo, if (moves > 0) "Undo · $moves" else "Undo", iconOnly)
            }
            Button(
                onClick = {
                    val phase = if (pendingRequest.nonCombat) "non-combat move" else "combat move"
                    onDone(
                        PhaseEndConfirm(
                            title = "End $phase?",
                            message = if (moves == 0) "No units moved." else "",
                            button = "End phase",
                        ) { pendingRequest.complete(Optional.empty()) },
                    )
                },
                contentPadding = compactPadding,
                modifier = buttonModifier,
            ) { ButtonLabel(Icons.Filled.Check, "Done", iconOnly) }
        }
        is PlaceRequest -> {
            FilledTonalButton(onClick = onUndo, enabled = movesCount > 0, contentPadding = compactPadding, modifier = buttonModifier) {
                ButtonLabel(Icons.AutoMirrored.Filled.Undo, if (movesCount > 0) "Undo · $movesCount" else "Undo", iconOnly)
            }
            Button(
                onClick = {
                    val remaining = MoveHelper.unitsToPlace(session, pendingRequest.player).size
                    onDone(
                        PhaseEndConfirm(
                            title = "End placement?",
                            message = if (remaining > 0) "$remaining unit(s) not placed, they will be lost." else "",
                            button = "End phase",
                        ) { pendingRequest.complete(Optional.empty()) },
                    )
                },
                contentPadding = compactPadding,
                modifier = buttonModifier,
            ) { ButtonLabel(Icons.Filled.Check, "Done", iconOnly) }
        }
        is PurchaseRequest -> {
            Button(onClick = onOpenDialog, contentPadding = compactPadding, modifier = buttonModifier) {
                ButtonLabel(Icons.Filled.ShoppingCart, if (pendingRequest.bid) "Bid" else "Buy")
            }
        }
        is PoliticsRequest, is UserActionRequest -> {
            Button(onClick = onOpenDialog, contentPadding = compactPadding, modifier = buttonModifier) {
                ButtonLabel(Icons.Filled.Handshake, if (pendingRequest is PoliticsRequest) "Politics" else "Actions")
            }
        }
        is EndTurnRequest -> {
            Button(
                onClick = {
                    if (openingEndTurn != null) pendingRequest.complete(true)
                    else onDone(
                        PhaseEndConfirm(
                            title = "End turn?",
                            message = "",
                            button = "End turn",
                        ) { pendingRequest.complete(true) },
                    )
                },
                contentPadding = compactPadding,
                modifier = buttonModifier,
            ) { ButtonLabel(Icons.Filled.Flag, openingEndTurn ?: "End turn") }
        }
        null -> {}
        else -> if (questionHidden) {
            Button(onClick = onOpenDialog, contentPadding = compactPadding, modifier = buttonModifier) {
                ButtonLabel(Icons.AutoMirrored.Filled.ArrowBack, "Answer")
            }
        }
    }
}

/**
 * The question before a phase ends, shown as a small card right above the Done button instead of
 * a pop-up: the phase that ends and, if anything, what is left unresolved.
 */
@Composable
private fun PhaseEndCard(
    confirm: PhaseEndConfirm,
    onCancel: () -> kotlin.Unit,
    onConfirm: () -> kotlin.Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.widthIn(max = 420.dp),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
    ) {
        Row(
            Modifier.padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f, fill = false)) {
                Text(confirm.title, style = MaterialTheme.typography.titleSmall)
                if (confirm.message.isNotBlank()) {
                    Text(confirm.message, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                }
            }
            Spacer(Modifier.width(10.dp))
            IconButton(onClick = onCancel) { Icon(Icons.Filled.Close, contentDescription = "keep going") }
            ConfirmButton(onClick = onConfirm)
        }
    }
}

/** Floating confirmation shown over the map once a destination was tapped and the route is drawn. */
@Composable
private fun MoveConfirmCard(
    plan: MovePlan,
    images: ImageCache,
    onConfirm: () -> kotlin.Unit,
    onCancel: () -> kotlin.Unit,
    modifier: Modifier = Modifier,
) {
    val route = plan.description.route
    val groups = remember(plan) { plan.description.units.groupBy { it.type to it.owner } }
    Card(
        modifier = modifier.widthIn(max = 420.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
    ) {
        Column(Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)) {
            // one line: the units, "from -> to" (with the number of steps when it is not one), X and check
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    val steps = route.numberOfSteps()
                    Text(
                        "${route.start.name} → ${plan.to.name}" + if (steps > 1) "  ($steps)" else "",
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 2.dp),
                    ) {
                        groups.entries.take(5).forEach { (key, units) ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                UnitIcon(images, key.first, key.second, size = 24)
                                Text("×${units.size}", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        if (groups.size > 5) Text("…", style = MaterialTheme.typography.labelMedium)
                    }
                }
                IconButton(onClick = onCancel) { Icon(Icons.Filled.Close, contentDescription = "cancel") }
                ConfirmButton(onClick = onConfirm)
            }
            plan.warning?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 4.dp))
            }
            if (plan.lostAir.isNotEmpty()) {
                Text(
                    "${plan.lostAir.size} plane(s) will be lost",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}
