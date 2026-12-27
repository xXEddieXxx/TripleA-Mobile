package org.triplea.mobile.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TimerOff
import androidx.compose.material.icons.filled.Rule
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.material.icons.filled.Download
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import games.strategy.engine.data.GameData
import org.triplea.mobile.MobileEngine
import org.triplea.mobile.app.maps.DownloadState
import org.triplea.mobile.app.maps.ListingState
import org.triplea.mobile.app.maps.MapDownloadManager
import org.triplea.mobile.app.maps.MapEntry
import org.triplea.mobile.app.AppServices
import org.triplea.mobile.app.AppSettings
import org.triplea.mobile.app.game.GameController
import org.triplea.mobile.app.online.LobbyLists
import org.triplea.mobile.app.online.OnlineApi
import org.triplea.mobile.app.online.Social
import org.triplea.mobile.app.online.TurnCheckWorker
import org.triplea.mobile.online.client.ServerApi
import org.triplea.mobile.online.client.ServerException
import org.triplea.mobile.protocol.CreateGameRequest
import org.triplea.mobile.protocol.GameInfoDto
import org.triplea.mobile.protocol.SeatDto
import org.triplea.mobile.protocol.TimeControlDto
import org.triplea.mobile.protocol.UpdateGameRequest

private const val RELOAD_DELAY_MS = 300L

/** A LobbyUpdate reloads at once; this poll covers a dropped social socket, so nobody waits here for a start they missed. */
private const val POLL_MS = 10_000L

private val MAP_HERO_HEIGHT = 132.dp

/** Who may see and join an online game: the server's visibility value and its label. */
private val visibilities = listOf("link" to "Invite code", "friends" to "Friends", "public" to "Public", "password" to "Password")

internal fun visibilityLabel(game: GameInfoDto) = visibilities.firstOrNull { it.first == game.visibility }?.second ?: game.visibility

internal fun visibilityIcon(value: String) = when (value) {
    "link" -> Icons.Filled.Key
    "friends" -> Icons.Filled.Group
    "password" -> Icons.Filled.Lock
    else -> Icons.Filled.Public
}

/** The pace choices of a game, as the server's time control types; null is "No preference". */
internal val paces = listOf("live", "hours", "daily")

/** The pace of [control] for chips and cards; old games may still carry the former clock types. */
internal fun paceLabel(control: TimeControlDto?): String =
    when (control?.type) {
        null -> "No preference"
        "live" -> "Live"
        "hours" -> "A few hours"
        "daily" -> "One turn a day"
        "blitz" -> "Blitz"
        "rapid" -> "Rapid"
        "correspondence" -> "Daily"
        else -> control.type
    }

internal fun paceIcon(control: TimeControlDto?) = when (control?.type) {
    null -> Icons.Filled.TimerOff
    "live", "blitz" -> Icons.Filled.Bolt
    "hours", "rapid" -> Icons.Filled.Timer
    else -> Icons.Filled.CalendarMonth
}

/** The computer seats of the dropdown: server kind and label. */
private val computerSeats = listOf("EASY_AI" to "Easy AI", "FAST_AI" to "Fast AI", "HARD_AI" to "Hard AI", "DOES_NOTHING" to "Does nothing")

/** A seat as the nation rows and the game cards show it: the player (✓ when ready), "Free" or the AI. */
internal fun seatLabel(seat: SeatDto): String =
    when (seat.kind) {
        "OPEN" -> "Free"
        "HUMAN" -> seat.username.orEmpty() + if (seat.ready) " ✓" else ""
        else -> computerSeats.firstOrNull { it.first == seat.kind }?.second ?: seat.kind
    }

/** Game [id] as the caller may see it: one of their games, else a lobby game they may join; null once it is gone. */
private fun fetch(server: ServerApi, id: String): GameInfoDto? =
    try {
        server.game(id)
    } catch (e: ServerException) {
        if (e.status != 404) throw e
        server.lobby().firstOrNull { it.id == id }
    }

/**
 * The setup of an online game in the lobby: map, options, who plays each nation, Ready and
 * the game's chat. With [gameId] null the user picks a game first, which is created with defaults. Every
 * player on this screen switches into the game when it starts.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OnlineSetupScreen(
    gameId: String?,
    onBack: () -> kotlin.Unit,
    onOpenProfile: (String) -> kotlin.Unit,
    onOpenGame: () -> kotlin.Unit,
    /** The map browser, to get a map this device lacks. */
    onOpenMaps: () -> kotlin.Unit,
) {
    val settings by AppSettings.state.collectAsState()
    val api = remember(settings.serverUrl) { runCatching { OnlineApi.forUrl(settings.serverUrl) } }
    val me = remember { AppSettings.tokens.tokens?.username.orEmpty() }
    val scope = rememberCoroutineScope()
    var id by rememberSaveable { mutableStateOf(gameId) }
    var game by remember { mutableStateOf<GameInfoDto?>(null) }
    var gone by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<String?>(null) }
    // the last failed load, cleared by the next good one (apart from [problem], an action's error)
    var loadProblem by remember { mutableStateOf<String?>(null) }
    // counts the game states that actions applied, so a load that started before one is dropped
    var applied by remember { mutableIntStateOf(0) }
    val busyState = remember { mutableStateOf(false) }
    val busy by busyState
    var starting by remember { mutableStateOf(false) }
    var choosing by rememberSaveable { mutableStateOf(gameId == null) }
    var installed by remember { mutableStateOf<List<MobileEngine.InstalledGame>?>(null) }
    // whose seat sheet is open: its title and nations, one or a whole faction
    var seatFor by remember { mutableStateOf<Pair<String, List<String>>?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    // a password game's free seats taken before it was unlocked: the nations; and the creator's "Password" choice
    var passwordSeats by remember { mutableStateOf<List<String>?>(null) }
    var settingPassword by remember { mutableStateOf(false) }
    var showMore by remember { mutableStateOf(false) }
    // the "Ready again" pill: my Ready was reset by someone else's change
    var wasReady by remember { mutableStateOf(false) }
    var unreadied by remember { mutableStateOf(false) }
    var readyReset by remember { mutableStateOf(false) }
    val lobbyVersion by Social.lobbyVersion.collectAsState()

    /**
     * Runs [call] off the main thread with the spinner on. Its answer, if any, is the game's new state (a new
     * game after a create or a map change); [done] runs on success.
     */
    fun run(done: () -> kotlin.Unit = {}, call: (ServerApi) -> GameInfoDto?) {
        val server = api.getOrElse { problem = "Invalid server URL: ${settings.serverUrl}"; return }
        scope.runBusy(busyState, { problem = it }, { call(server) }) { updated ->
            if (updated != null) {
                applied++
                game = updated
                id = updated.id
                choosing = false
            }
            done()
        }
    }

    // seen here: no notification for this invitation any more
    val context = LocalContext.current
    LaunchedEffect(game) {
        game?.takeIf { LobbyLists.invites(it, me) }?.let { withContext(Dispatchers.IO) { TurnCheckWorker.newInvitation(context, it.id, invited = true) } }
    }

    fun open(running: GameInfoDto) {
        if (starting) return
        val server = api.getOrNull() ?: return
        starting = true
        scope.launch {
            withContext(Dispatchers.IO) { runCatching { scope.showOnline(GameController.startOnline(server, running, me), onOpenGame) } }
                .onFailure { problem = it.message ?: it.javaClass.simpleName; starting = false }
        }
    }

    /**
     * "New online game" and "Change map": the first nation is mine, the others free seats (a game without one is not
     * listed in the lobby); a map change keeps the options.
     */
    fun create(pick: MobileEngine.InstalledGame) = run { server ->
        val data = MobileEngine.parseGame(pick.xmlPath).orElse(null) ?: throw IllegalStateException("Could not read ${pick.gameName}")
        // as offline: nations the map hides are the computer's (the server enforces it), the first shown one is mine
        val players = data.playerList.players
        val mine = players.firstOrNull { !it.isHidden }
        val old = game
        val request = CreateGameRequest(
            pick.mapName,
            pick.gameName,
            players.map { player ->
                when {
                    player.isHidden -> SeatDto(player.name, if (player.isDefaultTypeDoesNothing) "DOES_NOTHING" else "FAST_AI")
                    player == mine -> SeatDto(player.name, "HUMAN", me)
                    else -> SeatDto(player.name, "OPEN")
                }
            },
            // the app never knows a game's password: a map change of a password game asks for it again, not open to all until then
            visibility = if (old == null) "public" else old.visibility.takeIf { it != "password" } ?: "friends",
            timeControl = old?.timeControl,
            allowSpectators = old?.allowSpectators ?: true,
            rated = old?.rated ?: false,
            abandonAfterDays = old?.abandonAfterDays ?: 30,
            autoCasualties = old?.autoCasualties ?: true,
            editAutoAccept = old?.editAutoAccept ?: false,
            // a map change keeps the rules the new game has too
            options = validRules(data, old?.options.orEmpty()),
            title = old?.title,
        )
        val created = try {
            server.createGame(request)
        } catch (e: ServerException) {
            // public games need a confirmed e-mail address: without one the default is a game for friends
            if (e.status != 403 || old != null) throw e
            server.createGame(request.copy(visibility = "friends"))
        }
        // nobody else joined the old game (the button is only offered then), so it goes; if that fails the
        // new game still is the one shown (the old one stays in the list and can be deleted there)
        old?.let { runCatching { server.deleteGame(it.id) } }
        created
    }

    fun setSeats(current: GameInfoDto, nations: List<String>, kind: String, username: String?) = run { server ->
        if (nations.size == 1) server.putSeat(current.id, nations.single(), kind, username)
        else server.putSeats(current.id, nations.map { SeatDto(it, kind, username) })
    }

    fun patch(current: GameInfoDto, update: UpdateGameRequest) = run { it.patchGame(current.id, update) }

    // read again on every return: the map browser may have just installed the game's map
    var resumes by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { resumes++ }
    // a finished download (of the map browser or of this screen's "Download map") changes the installed maps too
    val installedMaps by MapDownloadManager.installed.collectAsState()
    val listing by MapDownloadManager.listing.collectAsState()
    val downloads by MapDownloadManager.downloads.collectAsState()
    var details by remember { mutableStateOf<GameDetails?>(null) }
    val detailsCache = remember { HashMap<java.nio.file.Path, GameDetails>() }
    var rules by remember { mutableStateOf<GameDetails?>(null) }
    // the game's parsed XML with its online rules applied; [forRules]: the editable Rules page, else the details page
    fun openDetails(current: GameInfoDto, forRules: Boolean) {
        scope.launch {
            val xml = installed?.firstOrNull { sameMap(it.mapName, current.mapName) && it.gameName == current.gameName }?.xmlPath
            if (xml == null) {
                problem = "Could not read ${current.gameName}"
            } else {
                runCatching { (detailsCache[xml] ?: loadGameDetails(xml).also { detailsCache[xml] = it }).also { applyRules(it.session.gameData, current.options) } }
                    .onSuccess { if (forRules) rules = it else details = it }
                    .onFailure { problem = it.message ?: "Could not read ${current.gameName}" }
            }
        }
    }
    // also after a failed load: without the listing no unplayable map is known and no map can be downloaded here
    LaunchedEffect(Unit) { if (listing !is ListingState.Loaded) MapDownloadManager.refreshListing() }
    LaunchedEffect(resumes, installedMaps) {
        val list = withContext(Dispatchers.IO) { runCatching { MobileEngine.listInstalledGames() } }
        installed = list.getOrElse { problem = "Could not read the installed maps: ${it.message}"; emptyList() }
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    // a key: taking a seat ("Take seat") starts the poll, losing the last one stops it
    val holdsSeat = game?.seats.orEmpty().any { it.username == me }
    // this game's LobbyUpdates (joins, Ready, options, the start) are applied as they come; a deleted game is loaded
    // once more, so the load's "gone" handling runs
    var reloads by remember { mutableIntStateOf(0) }
    LaunchedEffect(id) {
        Social.gameUpdates.collect { update ->
            if (update.game.id != id) return@collect
            if (update.deleted) {
                reloads++
            } else {
                applied++
                // a link game's copy without the code (a leaver's) keeps the one already known: "Take seat" needs it.
                // A game that stopped being a link game has no code any more
                game = update.game.let { new ->
                    if (new.inviteCode == null && new.visibility == "link") new.copy(inviteCode = game?.inviteCode) else new
                }
            }
        }
    }
    LaunchedEffect(id, lobbyVersion, reloads, api, holdsSeat) {
        val shown = id ?: return@LaunchedEffect
        val server = api.getOrNull() ?: return@LaunchedEffect
        Social.start(server)
        if (game != null) delay(RELOAD_DELAY_MS)
        // a load on every LobbyUpdate and resume; then only seat holders of a lobby game poll, while the screen
        // is resumed: they must not miss the start if the social socket dropped
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                val before = applied
                try {
                    val fresh = withContext(Dispatchers.IO) { fetch(server, shown) }
                    loadProblem = null
                    // an action's answer landed meanwhile: this older answer must not replace it
                    if (applied == before) {
                        gone = fresh == null
                        game = fresh
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    loadProblem = e.message ?: e.javaClass.simpleName
                }
                val now = game
                // a failed first load (nothing shown yet) keeps trying
                if (gone || (now != null && (now.status != "lobby" || now.seats.none { it.username == me }))) break
                delay(POLL_MS)
            }
        }
    }
    val current = game
    val mine = current?.seats.orEmpty().filter { it.username == me }
    LaunchedEffect(current?.status) {
        if (current?.status == "running" && mine.isNotEmpty()) open(current)
    }

    if (choosing) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp)) {
            Text(if (id == null) "New online game" else "Change map", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(bottom = 12.dp))
            problem?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            val list = installed
            if (list == null || busy) {
                CircularProgressIndicator(Modifier.padding(24.dp).align(Alignment.CenterHorizontally))
            } else {
                // maps the listing marks Unplayable are not offered for an online game (unknown while the listing is not loaded)
                val unplayable = (listing as? ListingState.Loaded)?.maps.orEmpty()
                    .filter { it.quality == MapEntry.UNPLAYABLE }.map { it.normalizedName }.toSet()
                Box(Modifier.weight(1f)) { GameChooser(list.filterNot { MapEntry.normalizeName(it.mapName) in unplayable }, ::create) }
            }
            OutlinedButton(onClick = { if (id == null) onBack() else choosing = false }, modifier = Modifier.padding(top = 8.dp)) { Text("Back") }
        }
        return
    }

    details?.let { GameDetailsPage(it, onBack = { details = null }); return }
    rules?.let { shownRules ->
        val live = game
        OnlineRulesPage(
            shownRules.session.gameData,
            editable = live != null && live.creator == me && live.status == "lobby",
            applyBlocked = if (live?.mapReady == false) "Apply is possible once the map is loaded." else null,
            onBack = { rules = null },
        ) { changed ->
            rules = null
            live?.let { patch(it, UpdateGameRequest(options = changed)) }
        }
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (current?.creator == me && current.status == "lobby") "New online game" else "Online game") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "back") } },
            )
        },
    ) { padding ->
        // edge to edge: the keyboard would cover the chat field without imePadding
        Column(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding().padding(horizontal = 16.dp, vertical = 8.dp)) {
            (problem ?: loadProblem)?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(bottom = 8.dp)) }
            if (current == null) {
                if (gone) EmptyState(Icons.Filled.SearchOff, "Game no longer available", action = "Back", onAction = onBack)
                else CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
                return@Column
            }
            val creator = current.creator == me
            val lobby = current.status == "lobby"
            val editable = creator && lobby && !busy
            val entry = (listing as? ListingState.Loaded)?.maps?.firstOrNull { it.normalizedName == MapEntry.normalizeName(current.mapName) }
            MapHero(
                current, installed,
                canChange = editable && current.seats.none { it.username != null && it.username != me },
                entry = entry,
                download = entry?.let { downloads[it.normalizedName] },
                onDownload = { e -> MapDownloadManager.dismissError(e); MapDownloadManager.download(e) },
                onGetMap = onOpenMaps,
                // notes, rules and units of the game, parsed once per game while this screen lives
                onDetails = { openDetails(current, forRules = false) },
            ) { choosing = true }
            when {
                lobby && !current.mapReady -> Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 6.dp)) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text("Loading map…", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 8.dp))
                }
                current.status == "aborted" -> Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 6.dp)) {
                    Icon(Icons.Filled.Error, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    Text(current.error ?: "Aborted", color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(start = 8.dp))
                }
                current.status == "running" && mine.isEmpty() -> StatusPill("Started", Icons.Filled.PlayArrow, Modifier.padding(vertical = 6.dp))
                current.status == "running" && starting -> Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 6.dp)) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text("Opening…", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 8.dp))
                }
                current.status == "running" -> Button(onClick = { open(current) }, modifier = Modifier.padding(vertical = 4.dp)) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                    Text("Open game", modifier = Modifier.padding(start = 8.dp))
                }
                !lobby -> StatusPill(current.status.replaceFirstChar { it.uppercase() }, null, Modifier.padding(vertical = 6.dp))
            }
            SettingsRow(current) { showSettings = true }
            current.inviteCode?.let { code -> InviteCodeRow("${current.id}:$code") }
            // nations the map hides get no row, as offline (the server seats the computer there); read from the installed game
            val nations by produceState(MapNations(), current.mapName, current.gameName, installed) {
                val xml = installed?.firstOrNull { sameMap(it.mapName, current.mapName) && it.gameName == current.gameName }?.xmlPath
                value = withContext(Dispatchers.IO) { xml?.let { MobileEngine.parseGame(it).orElse(null) }?.let(::nationsOf) ?: MapNations() }
            }
            val shownSeats = current.seats.filter { it.nation !in nations.hidden }
            // only sides of several nations: where everyone fights alone a heading per nation says nothing
            val factions = shownSeats.groupBy { nations.factions[it.nation] }.filter { (name, seats) -> name != null && seats.size > 1 }.toSortedMap(compareBy { it })
            val others = shownSeats - factions.values.flatten().toSet()
            val taken = shownSeats.count { it.kind != "OPEN" }
            Heading("Nations · $taken/${shownSeats.size} taken")
            // nothing to do: an AI's or (once it runs) an empty seat of someone else's game
            fun tappable(seats: List<SeatDto>) = !busy && seats.any { seat -> seat.username != null || (lobby && (creator || seat.kind == "OPEN")) }
            // the factions come once the game is read: from the top again, else the first one's heading lands above the fold
            LazyColumn(Modifier.weight(1f), state = remember(factions.isEmpty()) { LazyListState() }) {
                fun nationRows(seats: List<SeatDto>) = items(seats, key = { it.nation }) { seat ->
                    SeatRow(seat, me, inLobby = lobby, onClick = { seatFor = displayName(seat.nation) to listOf(seat.nation) }.takeIf { tappable(listOf(seat)) })
                }
                factions.forEach { (name, seats) ->
                    item(key = "faction:$name") {
                        FactionRow(displayName(name.orEmpty()), seats, me, onClick = { seatFor = displayName(name.orEmpty()) to seats.map { it.nation } }.takeIf { lobby && tappable(seats) })
                    }
                    nationRows(seats)
                }
                if (factions.isNotEmpty() && others.isNotEmpty()) item(key = "faction:") { Heading("Other nations") }
                nationRows(others)
            }
            // read anew from the game: someone may take a seat while its sheet is open
            seatFor?.let { (title, chosen) -> title to current.seats.filter { it.nation in chosen } }?.takeIf { (_, seats) -> seats.isNotEmpty() }?.let { (title, seats) ->
                val chosen = seats.map { it.nation }
                val free = seats.filter { it.kind == "OPEN" }.map { it.nation }
                val held = seats.filter { it.username == me }.map { it.nation }
                fun named(nations: List<String>) = if (chosen.size == 1) "seat" else nations.joinToString { displayName(it) }
                val actions: List<Pair<String, () -> kotlin.Unit>> = buildList {
                    if (lobby && !creator && free.isNotEmpty()) {
                        add("Take ${named(free)}" to {
                            if (current.visibility == "password" && current.id !in unlockedGames) passwordSeats = free
                            else run { server -> joinFree(free) { joinOrForget(server, current, it) } }
                        })
                    }
                    if (lobby && !creator && held.isNotEmpty()) {
                        add("Leave ${named(held)}" to {
                            run { server ->
                                // 404: the creator gave that seat to someone else meanwhile, so it is left already
                                held.forEach { nation -> try { server.leave(current.id, nation) } catch (e: ServerException) { if (e.status != 404) throw e } }
                                fetch(server, current.id)
                            }
                        })
                    }
                    seats.mapNotNull { it.username }.distinct().forEach { name -> add("Profile of $name" to { onOpenProfile(name) }) }
                }
                SeatSheet(title, seats, me, current, choose = { kind: String, username: String? -> setSeats(current, chosen, kind, username) }.takeIf { creator && lobby }, actions) { seatFor = null }
            }
            if (showSettings) {
                SettingsSheet(
                    current, editable, busy, problem,
                    onPatch = { patch(current, it) },
                    onPassword = { settingPassword = true },
                    onRules = { showSettings = false; openDetails(current, forRules = true) },
                    onMore = { showSettings = false; showMore = true },
                ) { showSettings = false }
            }
            passwordSeats?.let { free ->
                GamePasswordDialog("Password for ${current.gameName}", "Join", checkLength = false, onDismiss = { passwordSeats = null }) { password ->
                    passwordSeats = null
                    run { server ->
                        server.unlock(current.id, password)
                        unlockedGames += current.id
                        joinFree(free) { server.join(current.id, it) }
                    }
                }
            }
            if (settingPassword) {
                GamePasswordDialog("Game password", "Set", checkLength = true, onDismiss = { settingPassword = false }) { password ->
                    settingPassword = false
                    patch(current, UpdateGameRequest(visibility = "password", password = password))
                }
            }
            val ready = mine.isNotEmpty() && mine.all { it.ready }
            // the server's rule: holders of human seats plus free seats; online is for playing each other
            val plannedHumans = current.seats.mapNotNull { it.username.takeIf { _ -> it.kind == "HUMAN" } }.distinct().size + current.seats.count { it.kind == "OPEN" }
            val tooFewHumans = lobby && plannedHumans < 2
            LaunchedEffect(ready) {
                // my Ready went away without my "Not ready": an option or seat change reset it
                readyReset = !ready && wasReady && !unreadied
                wasReady = ready
                unreadied = false
            }
            if (tooFewHumans && !ready) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusPill("Needs 2 players", Icons.Filled.Groups, warning = true)
                    InfoButton("Players", "At least 2 human players are needed: free a seat or invite a friend. To play against the AI only, start an offline game.")
                }
            } else if (lobby && readyReset) {
                StatusPill("Ready again", Icons.Filled.Refresh, Modifier.padding(top = 6.dp), warning = true)
            }
            if (lobby) {
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (creator) {
                        OutlinedButton(onClick = { run(done = onBack) { it.deleteGame(current.id); null } }, enabled = !busy) {
                            Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                            Text("Delete", modifier = Modifier.padding(start = 6.dp))
                        }
                    } else if (mine.isNotEmpty()) {
                        OutlinedButton(onClick = { run(done = onBack) { server -> mine.forEach { server.leave(current.id, it.nation) }; null } }, enabled = !busy) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                            Text("Leave", modifier = Modifier.padding(start = 6.dp))
                        }
                    }
                    val onReady = {
                        unreadied = ready
                        run { it.ready(current.id, !ready) }
                    }
                    // un-ready always works
                    // the game is played with this device's map files: without them the start would leave me stuck
                    val mapHere = installed?.any { sameMap(it.mapName, current.mapName) } == true
                    // the creator's Ready starts the game: only once every other human seat is held and ready
                    val othersWaiting = creator && current.seats.any { it.kind == "OPEN" || (it.kind == "HUMAN" && it.username != me && !it.ready) }
                    val canReady = !busy && mine.isNotEmpty() && current.mapReady && (ready || (!tooFewHumans && mapHere && !othersWaiting))
                    if (ready) {
                        // ticked while ready; a tap takes it back
                        FilledTonalButton(onClick = onReady, enabled = canReady, modifier = Modifier.weight(1f).semantics { stateDescription = "ready, tap for not ready" }) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = FREE_SEAT, modifier = Modifier.size(ButtonDefaults.IconSize))
                            Text(if (creator) "Start game" else "Ready", modifier = Modifier.padding(start = 8.dp))
                        }
                    } else {
                        Button(onClick = onReady, enabled = canReady, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                            Text(if (creator && othersWaiting) "Waiting for players" else if (creator) "Start game" else "Ready", modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
            }
            // the game's chat is for its seat holders; it continues in the game
            if (mine.isNotEmpty()) ChatBar("game:${current.id}", me, onOpenProfile)
        }
    }

    val shown = current ?: return
    if (showMore) MoreDialog(shown, editable = shown.creator == me && shown.status == "lobby", onDismiss = { showMore = false }) { showMore = false; patch(shown, it) }
}

/** The creator names the game (or removes its name with "Remove"). */
@Composable
private fun GameTitleDialog(current: String?, onDismiss: () -> kotlin.Unit, onSave: (String) -> kotlin.Unit) {
    var text by remember { mutableStateOf(current.orEmpty()) }
    val length = text.trim().codePointCount(0, text.trim().length)
    AppDialog(
        title = "Name the game",
        subtitle = "Shown in the lobby, ${GAME_TITLE_LENGTH.first} to ${GAME_TITLE_LENGTH.last} characters",
        onDismiss = onDismiss,
        buttons = {
            // "" removes the name: the lobby shows the scenario's again
            if (current != null) TextButton(onClick = { onSave("") }) { Text("Remove") }
            TextButton(onClick = onDismiss) { Text("Cancel") }
            Button(enabled = length in GAME_TITLE_LENGTH, onClick = { onSave(text.trim()) }) { Text("Save") }
        },
    ) {
        OutlinedTextField(
            text,
            { if (it.codePointCount(0, it.length) <= GAME_TITLE_LENGTH.last) text = it.replace('\n', ' ') },
            placeholder = { Text("e.g. Beginners welcome") },
            singleLine = true,
            supportingText = { Text("$length/${GAME_TITLE_LENGTH.last}") },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        )
    }
}

/** The name lengths the server accepts for a game. */
private val GAME_TITLE_LENGTH = 3..40

/** The game's settings in one line (name, who can join, pace, rated, changed rules); a tap opens them all. */
@Composable
private fun SettingsRow(game: GameInfoDto, onClick: () -> kotlin.Unit) {
    val summary = listOfNotNull(
        visibilityLabel(game),
        game.timeControl?.let(::paceLabel),
        if (game.rated) "Rated" else "Unrated",
        game.options.size.takeIf { it > 0 }?.let { "$it rules changed" },
    ).joinToString(" · ")
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(visibilityIcon(game.visibility), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(game.title ?: "Game settings", style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.Filled.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** All settings of the game: the creator changes them in the lobby ([editable]), everyone else reads them. [problem]: the last refusal, hidden behind the sheet otherwise. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SettingsSheet(
    game: GameInfoDto,
    editable: Boolean,
    busy: Boolean,
    problem: String?,
    onPatch: (UpdateGameRequest) -> kotlin.Unit,
    onPassword: () -> kotlin.Unit,
    onRules: () -> kotlin.Unit,
    onMore: () -> kotlin.Unit,
    onDismiss: () -> kotlin.Unit,
) {
    var naming by remember { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 24.dp)) {
            Text("Game settings", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 4.dp))
            problem?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(start = 4.dp, top = 4.dp)) }
            // the name others see in the lobby; joiners see it only when there is one
            if (editable || game.title != null) SettingsLine(Icons.Filled.Edit, "Name", game.title ?: "None", editable) { naming = true }
            Heading("Who can join")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                visibilities.forEach { (value, label) ->
                    ChoiceChip(label, visibilityIcon(value), value == game.visibility, editable) {
                        // Password again: a new password
                        if (value == "password") onPassword() else if (value != game.visibility) onPatch(UpdateGameRequest(visibility = value))
                    }
                }
            }
            Heading("Pace")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (listOf<String?>(null) + paces).forEach { type ->
                    val choice = type?.let { TimeControlDto(it) }
                    ChoiceChip(paceLabel(choice), paceIcon(choice), type == game.timeControl?.type, editable) {
                        if (type != game.timeControl?.type) onPatch(if (choice == null) UpdateGameRequest(noTimeControl = true) else UpdateGameRequest(timeControl = choice))
                    }
                }
            }
            SettingsLine(Icons.Filled.Leaderboard, "Rating", if (game.rated) "Rated" else "Unrated", editable) { onPatch(UpdateGameRequest(rated = !game.rated)) }
            SettingsLine(Icons.Filled.Rule, "Rules", if (game.options.isEmpty()) "Standard" else "${game.options.size} changed", !busy, onRules)
            SettingsLine(Icons.Filled.Tune, "More options", "", !busy, onMore)
        }
    }
    if (naming) GameTitleDialog(game.title, onDismiss = { naming = false }) { title -> naming = false; onPatch(UpdateGameRequest(title = title)) }
}

/**
 * The settings of a running online game, read-only (the game menu's "Game settings"): what the lobby set (who can
 * join, pace, rating, automatic casualties, ...) and below every rule of [data], the game as it runs.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GameSettingsPage(game: GameInfoDto, data: GameData, onBack: () -> kotlin.Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Game settings") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "back") } },
            )
        },
    ) { padding ->
        GameOptionsList(data, readOnly = true, Modifier.padding(padding)) {
            Column {
                fun onOff(on: Boolean) = if (on) "On" else "Off"
                SettingsLine(Icons.Filled.Edit, "Name", game.title ?: game.gameName, false) {}
                SettingsLine(Icons.Filled.Public, "Map", game.mapName, false) {}
                SettingsLine(visibilityIcon(game.visibility), "Who can join", visibilityLabel(game), false) {}
                SettingsLine(paceIcon(game.timeControl), "Pace", paceLabel(game.timeControl), false) {}
                SettingsLine(Icons.Filled.Leaderboard, "Rating", if (game.rated) "Rated" else "Unrated", false) {}
                SettingsLine(Icons.Filled.Shield, "Automatic casualties", onOff(game.autoCasualties), false) {}
                SettingsLine(Icons.Filled.Edit, "Edit mode without asking", onOff(game.editAutoAccept), false) {}
                SettingsLine(Icons.Filled.Timer, "Abandoned after 30 days", onOff(game.abandonAfterDays > 0), false) {}
                // link games are seen by their players only, so nobody could watch them
                if (game.visibility != "link") SettingsLine(Icons.Filled.Visibility, "Spectators", onOff(game.allowSpectators), false) {}
                SettingsLine(Icons.Filled.Rule, "Rules", if (game.options.isEmpty()) "Standard" else "${game.options.size} changed", false) {}
            }
        }
    }
}

@Composable
private fun SettingsLine(icon: ImageVector, label: String, value: String, enabled: Boolean, onClick: () -> kotlin.Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onClick).heightIn(min = 52.dp).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(horizontal = 12.dp))
        Text(
            value, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.End,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ChoiceChip(label: String, icon: ImageVector, selected: Boolean, enabled: Boolean, onClick: () -> kotlin.Unit) {
    FilterChip(
        selected, onClick, enabled = enabled, label = { Text(label) },
        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) },
    )
}

/** The map as the screen's banner: its preview (if installed here), the game name and nation count, and "Change". */
@Composable
private fun MapHero(
    game: GameInfoDto,
    installed: List<MobileEngine.InstalledGame>?,
    canChange: Boolean,
    entry: MapEntry?,
    download: DownloadState?,
    onDownload: (MapEntry) -> kotlin.Unit,
    onGetMap: () -> kotlin.Unit,
    onDetails: () -> kotlin.Unit,
    onChange: () -> kotlin.Unit,
) {
    val map = remember(installed, game.mapName) { installed?.let { list -> groupByMap(list.filter { sameMap(it.mapName, game.mapName) }).firstOrNull() } }
    val preview = rememberPreview(map?.previewFile, 720)
    Box(Modifier.fillMaxWidth().height(MAP_HERO_HEIGHT).clip(RoundedCornerShape(12.dp)).then(if (map != null) Modifier.clickable(onClickLabel = "show the game's rules", onClick = onDetails) else Modifier)) {
        PreviewImage(preview, Modifier.fillMaxSize())
        // a scrim under the name: readable on any map
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.4f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.7f))))
        // the game is played with the map files of this device
        if (installed != null && map == null) {
            val pill = Modifier.align(Alignment.TopStart).padding(8.dp)
            when {
                entry == null -> StatusPill("Not installed · Get map", Icons.Filled.Download, pill.clickable(onClickLabel = "open the map browser", onClick = onGetMap), warning = true)
                download is DownloadState.Downloading -> StatusPill("Downloading" + (download.fraction?.let { " ${(it * 100).toInt()}%" } ?: "…"), Icons.Filled.Download, pill)
                download is DownloadState.Installing -> StatusPill("Installing…", Icons.Filled.Download, pill)
                download is DownloadState.Failed -> StatusPill("${download.message} · Retry", Icons.Filled.Download, pill.clickable(onClickLabel = "download again") { onDownload(entry) }, warning = true)
                else -> StatusPill("Download map", Icons.Filled.Download, pill.clickable(onClickLabel = "download the map") { onDownload(entry) }, warning = true)
            }
        }
        if (canChange) {
            FilledTonalButton(
                onClick = onChange,
                contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                modifier = Modifier.align(Alignment.TopEnd).padding(4.dp),
            ) {
                Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                Text("Change", modifier = Modifier.padding(start = 6.dp))
            }
        }
        Row(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                game.gameName,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            StatusPill("${game.seats.size}", Icons.Filled.Flag, Modifier.padding(start = 8.dp).clearAndSetSemantics { contentDescription = "${game.seats.size} nations" })
        }
    }
}

/** [join]s every seat of [nations]; one that someone else took meanwhile (409) is left out, an error only if none was left. */
private fun joinFree(nations: List<String>, join: (String) -> GameInfoDto): GameInfoDto {
    var taken: ServerException? = null
    val joined = nations.mapNotNull { nation ->
        try {
            join(nation)
        } catch (e: ServerException) {
            if (e.status != 409) throw e
            taken = e
            null
        }
    }
    return joined.lastOrNull() ?: throw checkNotNull(taken)
}

/** What the installed game says about its nations: the [hidden] ones and each one's faction (Axis, Allies), as the server's teams. */
private class MapNations(val hidden: Set<String> = emptySet(), val factions: Map<String, String?> = emptyMap())

private fun nationsOf(data: GameData) = MapNations(
    data.playerList.players.filter { it.isHidden }.mapTo(HashSet()) { it.name },
    data.playerList.players.associate { it.name to data.allianceTracker.getAlliancesPlayerIsIn(it).minOrNull() },
)

/** A faction above its nations: who plays it as a whole, else how many of its seats are free; a tap sets or takes them all. */
@Composable
private fun FactionRow(name: String, seats: List<SeatDto>, me: String, onClick: (() -> kotlin.Unit)?) {
    val free = seats.count { it.kind == "OPEN" }
    val holders = seats.map { holderText(it, me) }.distinct()
    Surface(
        onClick = onClick ?: {},
        enabled = onClick != null,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 2.dp),
    ) {
        Row(Modifier.heightIn(min = 48.dp).padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                if (free in 1 until seats.size) "$free of ${seats.size} free" else if (free > 0) "All ${seats.size} free" else holders.joinToString(),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
            )
            if (onClick != null) Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Who holds [seat], under the nation's name. */
private fun holderText(seat: SeatDto, me: String) = when {
    seat.kind == "OPEN" -> "Anyone can take it"
    seat.kind == "HUMAN" -> seat.username.orEmpty() + if (seat.username == me) " (you)" else ""
    else -> seatLabel(seat)
}

/** A nation with who plays it and, [inLobby], how far they are (Free, Invited, Not ready, Ready); a tap runs [onClick], none without it. */
@Composable
private fun SeatRow(seat: SeatDto, me: String, inLobby: Boolean, onClick: (() -> kotlin.Unit)?) {
    val open = seat.kind == "OPEN"
    Surface(
        onClick = onClick ?: {},
        enabled = onClick != null,
        shape = RoundedCornerShape(12.dp),
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.heightIn(min = 56.dp).padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            // keeps its place for a nation without a flag
            Box(Modifier.size(36.dp)) { NationFlag(AppServices.engineImages, seat.nation, 36.dp) }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(displayName(seat.nation), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    seat.username?.takeIf { seat.kind == "HUMAN" }?.let { UserIcon(it, null, 20.dp) }
                    Text(holderText(seat, me), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            when {
                open -> StatusPill("Free", Icons.Filled.Add, free = true)
                seat.kind != "HUMAN" -> StatusPill("Computer", Icons.Filled.SmartToy)
                !inLobby -> {}
                seat.ready -> StatusPill("Ready", Icons.Filled.Check, free = true)
                seat.invited -> StatusPill("Invited", Icons.Filled.Mail)
                else -> StatusPill("Not ready", null)
            }
            if (onClick != null) Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * Who plays [title], a nation or a faction with all its [seats]. The creator picks with [choose] (seat kind, username):
 * themselves, a friend, nobody yet or a computer player; [actions] are what else the user can do with these seats.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SeatSheet(
    title: String,
    seats: List<SeatDto>,
    me: String,
    game: GameInfoDto,
    choose: ((String, String?) -> kotlin.Unit)?,
    actions: List<Pair<String, () -> kotlin.Unit>>,
    onDismiss: () -> kotlin.Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 24.dp)) {
            // who has them all now, null when they differ
            val now = seats.map { it.kind to it.username }.distinct().singleOrNull()
            val faction = seats.size > 1
            Row(Modifier.padding(start = 4.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (!faction) seats.forEach { NationFlag(AppServices.engineImages, it.nation, 44.dp) }
                Column(Modifier.padding(start = if (faction) 0.dp else 12.dp)) {
                    Text(title, style = MaterialTheme.typography.titleLarge)
                    Text(
                        when {
                            faction -> seats.joinToString { displayName(it.nation) }
                            choose != null -> "Who plays this nation?"
                            else -> holderText(seats.first(), me)
                        },
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    // a whole faction goes to the one picked, also the seats others took
                    val replaced = seats.mapNotNull { it.username }.filter { it != me }.distinct()
                    if (faction && choose != null && now == null && replaced.isNotEmpty()) {
                        Text("Your choice also replaces ${replaced.joinToString()}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
            if (choose != null) {
                fun pick(kind: String, username: String? = null) {
                    onDismiss()
                    // the same again would only reset everyone's Ready
                    if (now != kind to username) choose(kind, username)
                }
                PlayerChoice({ UserIcon(me, null, 36.dp) }, "Me", me, now?.second == me, null) { pick("HUMAN", me) }
                InviteChoices(now?.second, game) { pick("HUMAN", it) }
                PlayerChoice(
                    {
                        Box(Modifier.size(36.dp).background(FREE_SEAT, CircleShape), contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White)
                        }
                    },
                    "Leave free", "Anyone who can join may take it", now?.first == "OPEN", null,
                ) { pick("OPEN") }
                Heading("Computer")
                // two rows of two: four in one row break the labels on narrow screens and large fonts
                FlowRow(
                    Modifier.padding(top = 4.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    maxItemsInEachRow = 2,
                ) {
                    computerSeats.forEach { (kind, label) ->
                        val selected = now?.first == kind
                        OutlinedButton(
                            onClick = { pick(kind) },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp),
                            colors = if (selected) ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer) else ButtonDefaults.outlinedButtonColors(),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).semantics { this.selected = selected },
                        ) { Text(label, textAlign = TextAlign.Center) }
                    }
                }
            }
            actions.forEach { (label, action) ->
                FilledTonalButton(onClick = { onDismiss(); action() }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(top = 4.dp)) { Text(label) }
            }
        }
    }
}

/** One choice of the seat sheet: [icon], name, a line under it and [hint] (what a tap does), ticked when [selected]. */
@Composable
private fun PlayerChoice(icon: @Composable () -> kotlin.Unit, name: String, detail: String, selected: Boolean, hint: String?, onClick: () -> kotlin.Unit) {
    Surface(
        selected = selected,
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.heightIn(min = 56.dp).padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            icon()
            NameAndStatus(name, detail)
            if (selected) Icon(Icons.Filled.Check, contentDescription = null)
            else hint?.let { Text(it, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary) }
        }
    }
}

/** What a link game's player shares: the game id and its code, as "Join by code" reads them. */
@Composable
private fun InviteCodeRow(code: String) {
    val context = LocalContext.current
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            modifier = Modifier.weight(1f, fill = false).clearAndSetSemantics { contentDescription = "invite code $code" },
        ) {
            Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(code, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 6.dp))
            }
        }
        IconButton(onClick = {
            context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("TripleA invite", code))
        }) { Icon(Icons.Filled.ContentCopy, contentDescription = "copy invite code") }
    }
}

/**
 * The collapsed chat: the last message and the number of new ones. A tap unfolds the chat below it and folds it
 * again; like the game's chat, the bar drags it taller, shorter or shut, and the arrow steps to the next size.
 */
@Composable
internal fun ChatBar(channel: String, me: String, onOpenProfile: (String) -> kotlin.Unit) {
    val chats by Social.chat.collectAsState()
    val blocked by Social.blocked.collectAsState()
    val messages = chats[channel].orEmpty().filter { it.username !in blocked }
    val last = messages.lastOrNull()
    val density = LocalDensity.current
    // what the screen leaves the open chat (rows above it, the keyboard), known once it is laid out
    var room by remember { mutableFloatStateOf(Float.MAX_VALUE) }
    val heightState = remember { mutableFloatStateOf(0f) }
    var height by heightState
    val open = height > 0f
    // most of the screen, or the room there is; the height chosen comes back with the room, as in the game's chat.
    // Closed, the last room counts for nothing: it may have been none (keyboard) and would keep the chat shut
    val full = with(density) { (LocalConfiguration.current.screenHeightDp.dp * CHAT_FULL).toPx() }
        .coerceAtMost(if (open) room else Float.MAX_VALUE)
    val half = with(density) { CHAT_HEIGHT.toPx() }.coerceAtMost(full)
    val unread = rememberUnread(channel, me, open)
    Surface(
        onClick = { height = if (open) 0f else half },
        shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(top = 8.dp)
            // no drag while the keyboard leaves the chat next to no room: any move would shut it and drop what is typed
            .then(if (full >= with(density) { 48.dp.toPx() }) Modifier.chatHandleDrag(heightState, half, full) else Modifier),
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(
                last?.let { "${it.username}: ${it.text}" } ?: "Chat",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
                color = if (last == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
            )
            if (unread > 0) Badge(Modifier.padding(end = 6.dp)) { Text("$unread") }
            // the arrow steps up: closed, the opening height, the tall one; from there it closes
            val tall = height >= full
            IconButton(onClick = { height = if (tall) 0f else if (open) full else half }, modifier = Modifier.size(32.dp)) {
                Icon(if (tall) Icons.Filled.ExpandMore else Icons.Filled.ExpandLess, contentDescription = if (tall) "close chat" else if (open) "larger chat" else "open chat")
            }
        }
    }
    // shortcut: unfolds in the screen instead of a bottom sheet, whose window got no keyboard insets (the
    // keyboard hid the text field); the nation list above shrinks while it is open
    if (open) ChatPanel(
        channel,
        me,
        Modifier.fillMaxWidth().layout { measurable, constraints ->
            room = constraints.maxHeight.toFloat()
            val shown = height.coerceAtMost(full).toInt().coerceAtMost(constraints.maxHeight)
            val placeable = measurable.measure(constraints.copy(minHeight = shown, maxHeight = shown))
            layout(placeable.width, placeable.height) { placeable.place(0, 0) }
        },
        onOpenProfile = onOpenProfile,
    )
}

/** The height the lobby's chat opens with, and how much of the screen it takes at its tallest. */
private val CHAT_HEIGHT = 240.dp
private const val CHAT_FULL = 0.7f

/** The creator's accepted friends, those online first; [current] is picked now; picking one invites them unless they are in [game] already. */
@Composable
private fun ColumnScope.InviteChoices(current: String?, game: GameInfoDto, onInvite: (String) -> kotlin.Unit) {
    // fetched on every open, so friends accepted since the Online screen's last load are offered too
    val friends = rememberFriendChannels(refresh = true)
    val presence by Social.presence.collectAsState()
    val onlineFriends by Social.onlineFriends.collectAsState()
    fun online(name: String) = presence[name] ?: (name in onlineFriends)
    val channels = friends.channels
    val error = friends.error
    when {
        channels == null && error != null -> LoadFailed(error, friends.retry)
        channels == null -> CircularProgressIndicator(Modifier.padding(8.dp).align(Alignment.CenterHorizontally))
        else -> channels.keys.sortedWith(compareBy({ !online(it) }, { it.lowercase() })).forEach { name ->
            val inGame = game.seats.any { it.username == name }
            PlayerChoice({ UserIcon(name, null, 36.dp) }, name, if (online(name)) "Online" else "Offline", current == name, if (inGame) null else "Invite") { onInvite(name) }
        }
    }
}

/** Automatic casualties, spectators and when a game nobody plays is abandoned; read-only unless [editable] (the creator in the lobby). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MoreDialog(game: GameInfoDto, editable: Boolean, onDismiss: () -> kotlin.Unit, onApply: (UpdateGameRequest) -> kotlin.Unit) {
    var abandon by remember { mutableStateOf(game.abandonAfterDays > 0) }
    var allowSpectators by remember { mutableStateOf(game.allowSpectators) }
    var autoCasualties by remember { mutableStateOf(game.autoCasualties) }
    var editAutoAccept by remember { mutableStateOf(game.editAutoAccept) }
    // link games are seen by their players only, so nobody could watch them
    val spectatorsPossible = game.visibility != "link"
    AppDialog(
        title = "Options",
        onDismiss = onDismiss,
        buttons = {
            TextButton(onClick = onDismiss) { Text(if (editable) "Cancel" else "Close") }
            if (editable) {
                Button(onClick = {
                    onApply(
                        UpdateGameRequest(
                            abandonAfterDays = if (abandon) 30 else 0,
                            allowSpectators = allowSpectators,
                            autoCasualties = autoCasualties.takeIf { it != game.autoCasualties },
                            editAutoAccept = editAutoAccept.takeIf { it != game.editAutoAccept },
                        ),
                    )
                }) { Text("Apply") }
            }
        },
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("What these do", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                InfoButton(
                    "Options",
                    buildAnnotatedString {
                        OPTION_HELP.forEachIndexed { index, (option, what) ->
                            if (index > 0) append("\n\n")
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(option) }
                            append("\n$what")
                        }
                    },
                )
            }
            SwitchRow("Automatic casualties", Icons.Filled.Shield, autoCasualties, editable) { autoCasualties = it }
            SwitchRow("Edit mode without asking", Icons.Filled.Edit, editAutoAccept, editable && !game.rated) { editAutoAccept = it }
            SwitchRow("Abandoned after 30 days", Icons.Filled.Timer, abandon, editable) { abandon = it }
            if (spectatorsPossible) SwitchRow("Spectators", Icons.Filled.Visibility, allowSpectators, editable) { allowSpectators = it }
        }
    }
}

/** The lobby options in the order of their switches, each with what it does in a line or two. */
private val OPTION_HELP = listOf(
    "Automatic casualties" to "Battle losses are picked for you, cheapest units first, so nobody waits. Off: you choose them.",
    "Edit mode without asking" to "A player may change units, owners and resources by hand in their own move or placement phase. " +
        "Off, and always in a rated game: the other players must accept first.",
    "Abandoned after 30 days" to "A player who does not answer for 30 days is resigned and takes the loss. " +
        "The Fast AI plays on, unless only one side is left: that side wins.",
    "Spectators" to "Others can watch, a few saves behind. Not in invite-code games.",
)

/** An icon, a short label and a switch; the whole row toggles unless not [enabled]. */
@Composable
private fun SwitchRow(label: String, icon: ImageVector, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> kotlin.Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable(enabled = enabled) { onChange(!checked) }.semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f).padding(horizontal = 12.dp))
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
    }
}
