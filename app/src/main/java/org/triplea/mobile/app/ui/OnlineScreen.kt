package org.triplea.mobile.app.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material3.Surface
import androidx.compose.material3.ButtonDefaults
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.app.ActivityCompat
import androidx.activity.compose.LocalActivity
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.text.format.DateUtils
import androidx.compose.foundation.Image
import android.content.Context
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.core.content.edit
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.takeOrElse
import org.triplea.mobile.app.AppServices
import org.triplea.mobile.app.online.LobbyFilter
import org.triplea.mobile.protocol.TimeControlDto
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.triplea.mobile.app.AppSettings
import org.triplea.mobile.MobileEngine
import org.triplea.mobile.app.NavArgs
import org.triplea.mobile.app.maps.DownloadState
import org.triplea.mobile.app.maps.ListingState
import org.triplea.mobile.app.maps.MapDownloadManager
import org.triplea.mobile.app.maps.MapEntry
import java.util.Locale
import org.triplea.mobile.app.push.PushPlatform
import org.triplea.mobile.app.R
import org.triplea.mobile.app.game.GameController
import org.triplea.mobile.app.online.LobbyLists
import org.triplea.mobile.app.online.Notifications
import org.triplea.mobile.app.online.OnlineApi
import org.triplea.mobile.app.online.OnlineCache
import org.triplea.mobile.app.online.Social
import org.triplea.mobile.app.online.TurnCheckWorker
import org.triplea.mobile.app.online.UserIcons
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import org.triplea.mobile.online.client.ServerApi
import org.triplea.mobile.online.client.ServerException
import org.triplea.mobile.protocol.ActivePlayersDto
import org.triplea.mobile.protocol.FriendDto
import org.triplea.mobile.protocol.GameInfoDto
import org.triplea.mobile.protocol.LobbyUpdate
import java.nio.file.Path


private const val LOBBY_RELOAD_DELAY_MS = 300L
private const val LOCAL_NETWORK = "android.permission.ACCESS_LOCAL_NETWORK"

/** Usernames are typed as they are: no autocorrect ("bob" became "Bobby") and no capital first letter. */
internal val usernameKeyboard = KeyboardOptions(capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false, keyboardType = KeyboardType.Ascii)

/**
 * Online play: log in; tabs for my games, the lobby with its chat, and friends. Lobby games
 * open in the setup screen ([onOpenSetup], null for a new game).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnlineScreen(
    onBack: () -> kotlin.Unit,
    onOpenGame: () -> kotlin.Unit,
    onOpenSetup: (String?) -> kotlin.Unit,
    onOpenChat: (String) -> kotlin.Unit,
    /** Gets the address a registration just mailed a code to, else null. */
    onOpenAccount: (String?) -> kotlin.Unit,
    onOpenPrivacy: () -> kotlin.Unit,
    onForgotPassword: () -> kotlin.Unit,
    onOpenProfile: (String) -> kotlin.Unit,
    onOpenLeaderboard: () -> kotlin.Unit,
) {
    val settings by AppSettings.state.collectAsState()
    val tokens = AppSettings.tokens
    val api = remember(settings.serverUrl) { runCatching { OnlineApi.forUrl(settings.serverUrl) } }
    val scope = rememberCoroutineScope()
    var username by remember { mutableStateOf(tokens.tokens?.username) }
    // back from Account after a delete: the tokens are gone, show the login form
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { username = tokens.tokens?.username }
    // a moderator reset the name: nothing online until a new one is chosen (the rename changes username, which recomposes)
    // observable: re-read on every token write (login, refresh, rename), not only when username changes
    val tokenChanges by tokens.changes.collectAsState()
    val mustRename = tokenChanges >= 0 && username != null && tokens.tokens?.mustRename == true
    LaunchedEffect(tokenChanges) { Social.syncMute() }
    var error by remember { mutableStateOf<String?>(null) }
    val busyState = remember { mutableStateOf(false) }
    val busy by busyState
    // the server's e-mail feature: the register e-mail field and "Forgot password?" exist only with it
    var mailOn by remember { mutableStateOf(false) }
    var games by remember { mutableStateOf<List<GameInfoDto>>(emptyList()) }
    var lobbyGames by remember { mutableStateOf<List<GameInfoDto>>(emptyList()) }
    // updates pushed since the running reload started (Main only, in order): newer than what that reload fetches
    val pushed = remember { mutableListOf<LobbyUpdate>() }
    var friends by remember { mutableStateOf<List<FriendDto>>(emptyList()) }
    // null: a server without /players/active (404) or not loaded yet
    var active by remember { mutableStateOf<ActivePlayersDto?>(null) }
    var showActive by remember { mutableStateOf(false) }
    // the pull-to-refresh spinner, until the lists are reloaded
    var refreshing by remember { mutableStateOf(false) }
    // here, not in the tab: switching tabs keeps the lobby's filters
    var lobbyFilter by remember { mutableStateOf(LobbyFilter()) }
    // a locked password game whose Watch asks for the password
    var watchLocked by remember { mutableStateOf<GameInfoDto?>(null) }
    // a locked password game whose Join asks for the password first, before any seat is taken
    var joinLocked by remember { mutableStateOf<GameInfoDto?>(null) }
    // a running game that was opened without its map on this device, and whether to watch it
    var missingMap by remember { mutableStateOf<Pair<GameInfoDto, Boolean>?>(null) }
    var showJoinByCode by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val lobbyVersion by Social.lobbyVersion.collectAsState()
    val unread by Social.unread.collectAsState()
    val previews = rememberMapPreviews()

    var loadJob by remember { mutableStateOf<Job?>(null) }
    var activeJob by remember { mutableStateOf<Job?>(null) }
    // the lists are the server's (or the last visit's, from OnlineCache): until then an empty list means "not known yet"
    var loaded by remember { mutableStateOf(false) }
    // why the last reload failed; gone with the next one that works (the social socket's reconnect starts it)
    var loadError by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current

    /** Whose lists [OnlineCache] holds: another server or user never sees them. */
    fun account() = "${settings.serverUrl}|$username"

    /**
     * Runs [call] off the main thread with the spinner on ([runBusy]); success runs [done] on Main. A refused
     * refresh logs out either way: back to the login form.
     */
    fun run(done: () -> kotlin.Unit = {}, call: (ServerApi) -> kotlin.Unit) {
        val server = api.getOrElse { error = "Invalid server URL: ${settings.serverUrl}"; return }
        scope.runBusy(busyState, { error = it }, { call(server) }, after = { username = tokens.tokens?.username }) { done() }
    }

    /** Every list of the three tabs, fetched on IO and shown on Main; a newer reload cancels this one, so no stale result lands. */
    fun reload() {
        val server = api.getOrNull() ?: return
        loadJob?.cancel()
        pushed.clear()
        loadJob = scope.launch {
            try {
                val (mine, lobby, friendList) = withContext(Dispatchers.IO) {
                    Social.resetPresence()
                    // at once, not one after the other: three round trips in the time of one
                    val mine = async { server.games() }
                    val lobby = async { server.lobby() }
                    val friendList = async { server.friends() }
                    Triple(mine.await(), lobby.await(), friendList.await()).also { Social.loadBlocks() }
                }
                val me = username.orEmpty()
                games = pushed.fold(mine) { list, update -> LobbyLists.mine(list, update, me) }
                lobbyGames = pushed.fold(lobby) { list, update -> LobbyLists.lobby(list, update, me) }
                friends = friendList
                loaded = true
                loadError = null
                val account = account()
                scope.launch(Dispatchers.IO) { OnlineCache.write(context, account, OnlineCache.Lists(mine, lobby, friendList)) }
                Social.friendsLoaded(friendList)
                // the indicator is optional and never delays the lists: an older server answers 404 (hidden), other failures keep the last value
                activeJob?.cancel()
                activeJob = scope.launch {
                    active = try {
                        // the list knows icons (mine among them) also on a server without the icons route
                        withContext(Dispatchers.IO) { server.activePlayers() }.also { list ->
                            UserIcons.put(list.players.mapNotNull { player -> player.icon?.let { player.username to it } }.toMap())
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: ServerException) {
                        if (e.status == 404) null else active
                    } catch (e: Exception) {
                        active
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                loadError = e.message ?: e.javaClass.simpleName
                username = tokens.tokens?.username // a refused refresh logged out: back to the login form
            }
        }
    }

    fun clearLists() {
        loadJob?.cancel()
        activeJob?.cancel()
        loaded = false
        loadError = null
        games = emptyList()
        lobbyGames = emptyList()
        friends = emptyList()
        active = null
    }

    /** A lobby or friends change on the server: [call], then the lists again. */
    fun change(call: (ServerApi) -> kotlin.Unit) = run(done = ::reload, call = call)

    /** "Join" in the lobby: unlocks a password game with [password], takes its first free seat and opens the setup. */
    fun join(game: GameInfoDto, password: String? = null) {
        // taken meanwhile: the setup shows who sits where now
        val nation = game.seats.firstOrNull { it.kind == "OPEN" }?.nation ?: return onOpenSetup(game.id)
        run(done = { onOpenSetup(game.id) }) { server ->
            if (password != null) {
                server.unlock(game.id, password)
                unlockedGames += game.id
            }
            joinOrForget(server, game, nation)
        }
    }

    fun open(id: String, spectate: Boolean = false, known: GameInfoDto? = null) = run { server ->
        // another game's notification tapped while this one opened: that one opens instead (the pendingGame effect below)
        fun replaced(): Boolean {
            NavArgs.pendingGame.compareAndSet(id, null)
            return NavArgs.pendingGame.value != null
        }
        val game = known ?: server.game(id)
        // a lobby push (someone joined or is ready) opens the lobby setup; a game that started meanwhile opens as a game
        if (game.status == "lobby") {
            scope.launch { if (!replaced()) onOpenSetup(id) }
            return@run
        }
        if (game.status != "running") error("This game is over")
        // the server answers with a game to watch too (#111): an old notification of a game the user left opens nothing
        if (!spectate && game.seats.none { it.username == username.orEmpty() }) error("No such game")
        // its map is not on this device: the download is offered instead of failing at the first save (#99)
        if (MobileEngine.listInstalledGames().none { sameMap(it.mapName, game.mapName) }) {
            scope.launch { if (!replaced()) missingMap = game to spectate }
            return@run
        }
        val session = if (spectate && game.visibility == "password") {
            forgettingUnlock(id) { GameController.startOnline(server, game, username.orEmpty(), spectate) }
        } else {
            GameController.startOnline(server, game, username.orEmpty(), spectate)
        }
        scope.showOnline(session) {
            if (replaced()) {
                if (GameController.session === session) GameController.quit()
                return@showOnline
            }
            // what its notifications told is on the screen now: a later tap on one would open nothing (#109)
            Notifications.cancel(context, Notifications.TURNS, id)
            Notifications.cancel(context, Notifications.BATTLE, id)
            // an offer to end it or to allow edit mode: the game screen asks
            for (edit in listOf(false, true)) Notifications.cancel(context, Notifications.BATTLE, TurnCheckWorker.prefixOf(edit) + id)
            onOpenGame()
        }
    }

    fun leave() {
        // a notification tapped while logged out: not wanted any more, it must not interrupt a later local game
        NavArgs.pendingGame.value = null
        Social.stop()
        onBack()
    }
    BackHandler(onBack = ::leave)

    // Android 17 blocks private addresses (the emulator's host, a LAN server) without this permission;
    // the turn notifications need the other one (Android 13+). Asked together: one request at a time.
    // Local servers speak plain http, the public one https: only the former needs the permission
    val localServer = settings.serverUrl.startsWith("http://", ignoreCase = true)
    val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
        if (granted[LOCAL_NETWORK] == false) error = "Without the local network permission only public servers can be reached."
    }
    LaunchedEffect(Unit) {
        listOfNotNull(
            LOCAL_NETWORK.takeIf { localServer && Build.VERSION.SDK_INT >= 37 },
            Manifest.permission.POST_NOTIFICATIONS.takeIf { Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU },
        ).takeIf { it.isNotEmpty() }?.let { permissions.launch(it.toTypedArray()) }
    }
    // the last visit's lists until the server's arrive; a logout takes them off the device
    LaunchedEffect(username, settings.serverUrl) {
        val account = account()
        val loggedIn = username != null
        val cached = withContext(Dispatchers.IO) {
            if (loggedIn) OnlineCache.read(context, account) else null.also { OnlineCache.clear(context) }
        }
        if (cached != null && !loaded) {
            games = cached.games
            lobbyGames = cached.lobby
            friends = cached.friends
            loaded = true
        }
    }
    LaunchedEffect(username, api, mustRename) {
        val server = api.getOrNull()
        if (username != null && !mustRename && server != null) Social.start(server) else Social.stop()
        // turn notifications poll only while logged in
        if (username != null) TurnCheckWorker.start(context) else TurnCheckWorker.stop(context)
    }
    // push: this device's token for this account at every login and Online visit (an upsert); none without Firebase
    LaunchedEffect(username, api) {
        val server = api.getOrNull() ?: return@LaunchedEffect
        if (username != null) withContext(Dispatchers.IO) { runCatching { PushPlatform.token(context)?.let(server::registerDevice) } }
    }
    val pendingGame by NavArgs.pendingGame.collectAsState()
    // a tapped notification or the battle banner: opened as from the list, once logged in
    LaunchedEffect(username, pendingGame, mustRename, busy) {
        val id = pendingGame ?: return@LaunchedEffect
        // opens after the rename, and after a call that still runs: open() does nothing meanwhile
        if (username == null || mustRename || busy) return@LaunchedEffect
        NavArgs.pendingGame.value = null
        open(id)
    }
    LaunchedEffect(username, api) {
        val server = api.getOrNull() ?: return@LaunchedEffect
        // an unreachable or older server: no e-mail features
        if (username == null) mailOn = withContext(Dispatchers.IO) { runCatching { server.features().email }.getOrDefault(false) }
    }
    // the first run loads the lists, later ones follow FriendsChanged and a (re)connect: a burst of them waits
    // 300 ms and reloads once (a newer one cancels this effect's delay)
    LaunchedEffect(username, lobbyVersion, mustRename) {
        if (username == null || mustRename) return@LaunchedEffect
        if (lobbyVersion > 0) delay(LOBBY_RELOAD_DELAY_MS)
        reload()
    }
    // every LobbyUpdate changes the lists in place, without a request; one that lands during a reload is applied
    // again to that reload's result
    LaunchedEffect(Unit) {
        Social.gameUpdates.collect { update ->
            val me = username.orEmpty()
            // only a running reload needs it again; between reloads the list would only grow
            if (loadJob?.isActive == true) pushed += update
            games = LobbyLists.mine(games, update, me)
            lobbyGames = LobbyLists.lobby(lobbyGames, update, me)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Online") },
                navigationIcon = {
                    IconButton(onClick = ::leave) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "back") }
                },
                actions = {
                    val me = username
                    if (me != null) {
                        active?.takeIf { it.total > 0 && !mustRename }?.let { ActivePlayersIndicator(it.total) { showActive = true } }
                        Box {
                            // my icon opens the account menu, as in most online games; from UserIcons, so a new one shows at once
                            IconButton(onClick = { showMenu = true }) {
                                UserIcon(me, null, 32.dp, Modifier.semantics { contentDescription = "menu of $me" })
                            }
                            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                                // a pending rename leaves only Log out; refreshing is a swipe down on the lists
                                if (!mustRename) {
                                    DropdownMenuItem(text = { Text("Profile") }, onClick = { showMenu = false; onOpenProfile(me) })
                                    DropdownMenuItem(text = { Text("Top players") }, onClick = { showMenu = false; onOpenLeaderboard() })
                                    DropdownMenuItem(text = { Text("Account") }, onClick = { showMenu = false; onOpenAccount(null) })
                                    DropdownMenuItem(text = { Text("Privacy policy") }, onClick = { showMenu = false; onOpenPrivacy() })
                                    HorizontalDivider()
                                }
                                DropdownMenuItem(text = { Text("Log out") }, enabled = !busy, onClick = {
                                    showMenu = false
                                    run(done = { Social.stop(); clearLists() }) { server ->
                                        // pushes for this account stop on this device (never enabling Firebase); a failure must not block the logout
                                        runCatching { PushPlatform.currentToken(context)?.let(server::unregisterDevice) }
                                        server.logout()
                                    }
                                })
                            }
                        }
                    }
                },
            )
        },
    ) { padding ->
        // edge to edge: the keyboard would cover the lobby chat field without imePadding
        Column(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding().padding(horizontal = 16.dp)) {
            (error ?: loadError)?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(vertical = 8.dp)) }
            if (busy) CircularProgressIndicator(Modifier.padding(8.dp).align(Alignment.CenterHorizontally))
            val me = username
            if (me == null) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    Image(
                        painterResource(R.drawable.triplea_logo),
                        contentDescription = null,
                        modifier = Modifier.height(96.dp).align(Alignment.CenterHorizontally).padding(vertical = 8.dp),
                    )
                    LoginForm(enabled = !busy, mailOn = mailOn, onOpenPrivacy = onOpenPrivacy, onForgotPassword = onForgotPassword) { name, password, email, register ->
                        // registered with an e-mail: the Account screen takes the mailed code
                        run(done = { if (email != null) onOpenAccount(email) }) { server ->
                            if (register) server.register(name, password, ageConfirmed = true, email = email) else server.login(name, password)
                        }
                    }
                }
                PrivacyFooter(onOpenPrivacy)
                return@Column
            }
            if (mustRename) {
                RenameScreen(enabled = !busy) { newName -> run { it.rename(newName) } }
                return@Column
            }
            val waitingForMe = games.count { isMyTurn(it, me) || LobbyLists.invites(it, me) }
            // seen here: no notification for these any more
            LaunchedEffect(games) {
                withContext(Dispatchers.IO) { games.filter { LobbyLists.invites(it, me) }.forEach { TurnCheckWorker.newInvitation(context, it.id, invited = true) } }
            }
            val friendNews = friends.count { it.status == "incoming" } + friends.sumOf { f -> f.channel?.let { unread[it] } ?: 0 }
            NotificationsOffBanner()
            PrimaryTabRow(selectedTabIndex = tab) {
                OnlineTab(tab == 0, "Games", waitingForMe, "waiting for you") { tab = 0 }
                OnlineTab(tab == 1, "Lobby", 0, "") { tab = 1 }
                OnlineTab(tab == 2, "Friends", friendNews, "new") { tab = 2 }
            }
            // a swipe down reloads the lists and checks the turns at once, as in most apps
            PullToRefreshBox(
                isRefreshing = refreshing,
                onRefresh = {
                    refreshing = true
                    reload()
                    TurnCheckWorker.checkNow(context)
                    scope.launch { loadJob?.join(); refreshing = false }
                },
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
            Column(Modifier.fillMaxSize()) {
            val shown = when (tab) { 0 -> games; 1 -> lobbyGames; else -> friends }
            // nothing known yet: a tab's "No games yet" would be a guess; scrollable so the pull to refresh works
            if (!loaded && shown.isEmpty()) {
                Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.Center) {
                    if (loadError == null) CircularProgressIndicator() else Text("Pull down to try again.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else when (tab) {
                0 -> GamesTab(
                    games, me, previews, busy, onNew = { onOpenSetup(null) }, onJoinByCode = { showJoinByCode = true },
                    onDecline = { game -> change { server -> LobbyLists.invitedSeats(game, me).forEach { server.leave(game.id, it) } } },
                ) { game ->
                    if (game.status == "lobby") onOpenSetup(game.id) else open(game.id, known = game)
                }
                1 -> LobbyTab(
                    lobbyGames, me, previews, busy, lobbyFilter, { lobbyFilter = it }, onOpenProfile,
                    onNew = { onOpenSetup(null) }, onJoinByCode = { showJoinByCode = true }, onOpenSetup = onOpenSetup,
                    onJoin = { if (it.visibility == "password" && it.id !in unlockedGames) joinLocked = it else join(it) },
                ) {
                    if (it.visibility == "password" && it.id !in unlockedGames) watchLocked = it else open(it.id, spectate = true, known = it)
                }
                else -> FriendsTab(friends, enabled = !busy, change = ::change, onOpenChat = onOpenChat, onOpenProfile = onOpenProfile)
            }
            }
            }
        }
    }

    if (username == null) return
    ModerationDialog()
    joinLocked?.let { game ->
        GamePasswordDialog("Password for ${game.gameName}", "Join", checkLength = false, onDismiss = { joinLocked = null }) { password ->
            joinLocked = null
            join(game, password)
        }
    }
    missingMap?.let { (game, spectate) ->
        MissingMapDialog(game.mapName, onDismiss = { missingMap = null }) {
            missingMap = null
            // with the game as it was read: one that is only watched cannot be fetched by its id
            open(game.id, spectate, known = game)
        }
    }
    watchLocked?.let { game ->
        GamePasswordDialog("Password for ${game.gameName}", "Watch", checkLength = false, onDismiss = { watchLocked = null }) { password ->
            watchLocked = null
            run(done = { open(game.id, spectate = true, known = game) }) { server ->
                server.unlock(game.id, password)
                unlockedGames += game.id
            }
        }
    }
    active?.takeIf { showActive }?.let { list ->
        ActivePlayersSheet(
            list,
            // me too: the server lists me, and I cannot befriend myself
            known = friends.mapTo(hashSetOf(username.orEmpty())) { it.username },
            enabled = !busy,
            onAdd = { who -> change { it.requestFriend(who) } },
            onProfile = { who -> showActive = false; onOpenProfile(who) },
            onDismiss = { showActive = false },
        )
    }
    if (showJoinByCode) {
        JoinByCodeDialog(
            find = { code ->
                try {
                    withContext(Dispatchers.IO) { api.getOrThrow().gameByCode(code) }
                } finally {
                    // a refused refresh logged out, as after run(): back to the login form
                    username = tokens.tokens?.username
                }
            },
            onDismiss = { showJoinByCode = false },
        ) { id, code, nation ->
            showJoinByCode = false
            run(done = { onOpenSetup(id) }) { it.join(id, nation, code) }
        }
    }
}

/** A tab with a count badge (none at 0); the badge is read out with the label. */
@Composable
private fun OnlineTab(selected: Boolean, label: String, count: Int, what: String, onClick: () -> kotlin.Unit) {
    Tab(
        selected = selected,
        onClick = onClick,
        text = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label)
                if (count > 0) Badge(Modifier.padding(start = 6.dp)) { Text("$count") }
            }
        },
        modifier = Modifier.semantics { contentDescription = label + if (count > 0) ", $count $what" else "" },
    )
}

private fun isMyTurn(game: GameInfoDto, me: String) = game.status == "running" && game.turn?.let { !it.ai && it.username == me } == true

/** A friend gave me a seat in their lobby game: Open shows its lobby, where Ready accepts; Decline gives the seat back. */
@Composable
private fun InvitationCard(game: GameInfoDto, me: String, preview: Path?, enabled: Boolean, onDecline: () -> kotlin.Unit, onOpen: () -> kotlin.Unit) {
    val nations = LobbyLists.invitedSeats(game, me)
    Card(
        Modifier.fillMaxWidth().clickable(enabled = enabled, onClickLabel = "open the lobby", onClick = onOpen),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MapThumb(preview, 64.dp)
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text("${game.creator} invites you", style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${game.title ?: game.gameName} · you play ${nations.joinToString { displayName(it) }}",
                        style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                }
                nations.firstOrNull()?.let { NationFlag(AppServices.engineImages, it, 36.dp) }
            }
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onDecline, enabled = enabled) { Text("Decline") }
                Button(onClick = onOpen, enabled = enabled, modifier = Modifier.weight(1f)) { Text("Open lobby") }
            }
        }
    }
}

/**
 * My games in sections: invitations, my turn (least time left first), then waiting, in setup, finished and archived (both
 * folded). A long press archives a game; the archive is this device's only, and a new turn of mine takes a game out of it.
 */
@Composable
private fun ColumnScope.GamesTab(
    games: List<GameInfoDto>,
    me: String,
    previews: Map<String, Path?>,
    busy: Boolean,
    onNew: () -> kotlin.Unit,
    onJoinByCode: () -> kotlin.Unit,
    onDecline: (GameInfoDto) -> kotlin.Unit,
    onOpen: (GameInfoDto) -> kotlin.Unit,
) {
    var showFinished by rememberSaveable { mutableStateOf(false) }
    var showArchived by rememberSaveable { mutableStateOf(false) }
    val prefs = LocalContext.current.getSharedPreferences("archive", Context.MODE_PRIVATE)
    // game id -> the start of my turn it was archived in ("" if none): only a later turn of mine brings it back
    var archived by remember {
        mutableStateOf(prefs.getStringSet("games", null).orEmpty().associate { it.substringBefore('|') to it.substringAfter('|') })
    }
    fun saveArchive(entries: Map<String, String>) {
        archived = entries
        prefs.edit { putStringSet("games", entries.mapTo(HashSet()) { (id, turn) -> "$id|$turn" }) }
    }
    fun turnOf(game: GameInfoDto) = if (isMyTurn(game, me)) game.turnSince?.toString().orEmpty() else ""
    // a new turn of mine or an invitation brings a game back; games the server no longer lists are dropped (none before the first load)
    LaunchedEffect(games) {
        if (games.isEmpty()) return@LaunchedEffect
        val keep = archived.filter { (id, turn) -> games.any { it.id == id && !LobbyLists.invites(it, me) && (!isMyTurn(it, me) || turnOf(it) == turn) } }
        if (keep != archived) saveArchive(keep)
    }
    val (inArchive, shown) = games.partition { it.id in archived }
    val running = shown.filter { it.status == "running" }
    val (mine, waiting) = running.partition { isMyTurn(it, me) }
    val (invitations, setup) = shown.filter { it.status == "lobby" }.partition { LobbyLists.invites(it, me) }
    val done = shown.filter { it.status != "running" && it.status != "lobby" }
    @Composable
    fun card(game: GameInfoDto) {
        val isArchived = game.id in archived
        GameCard(
            game, me, previews[game.mapName], enabled = !busy,
            archiveLabel = if (isArchived) "Unarchive" else "Archive",
            onArchive = { saveArchive(if (isArchived) archived - game.id else archived + (game.id to turnOf(game))) },
        ) { onOpen(game) }
    }
    Box(Modifier.weight(1f).fillMaxWidth()) {
        if (games.isEmpty() && !busy) {
            EmptyState(Icons.Filled.SportsEsports, "No games yet", action = "New game", onAction = onNew)
        }
        // the bottom padding keeps the last card clear of the floating button
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(top = 4.dp, bottom = 80.dp)) {
            fun section(title: String, list: List<GameInfoDto>) {
                if (list.isEmpty()) return
                item(key = "h$title") { Heading("$title · ${list.size}") }
                items(list, key = { it.id }) { game -> card(game) }
            }
            fun folded(title: String, list: List<GameInfoDto>, open: Boolean, toggle: () -> kotlin.Unit) {
                if (list.isEmpty()) return
                item(key = "h$title") {
                    Row(
                        Modifier.fillMaxWidth().clickable(onClickLabel = if (open) "fold" else "unfold", onClick = toggle),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Heading("$title · ${list.size}", Modifier.weight(1f))
                        Icon(if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (open) items(list, key = { it.id }) { game -> card(game) }
            }
            if (invitations.isNotEmpty()) item(key = "hInvitations") { Heading("Invitations · ${invitations.size}") }
            items(invitations, key = { it.id }) { game ->
                InvitationCard(game, me, previews[game.mapName], enabled = !busy, onDecline = { onDecline(game) }) { onOpen(game) }
            }
            section("Your turn", mine.sortedBy { it.turnSince ?: Long.MAX_VALUE })
            section("Waiting", waiting)
            section("Setting up", setup)
            folded("Finished", done, showFinished) { showFinished = !showFinished }
            folded("Archive", inArchive, showArchived) { showArchived = !showArchived }
        }
        // the empty state has its own "New game" button
        if (games.isNotEmpty()) PlusMenu(busy, onNew, onJoinByCode, Modifier.align(Alignment.BottomEnd))
    }
}

/** One row above the lobby list: the search, and a Filter button with the number of active filters that opens them. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LobbyFilters(filter: LobbyFilter, onChange: (LobbyFilter) -> kotlin.Unit) {
    var sheet by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            filter.query,
            { onChange(filter.copy(query = it)) },
            // one line: a wrapped placeholder makes the field twice as tall
            placeholder = { Text("Game, map or player", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (filter.query.isNotEmpty()) IconButton(onClick = { onChange(filter.copy(query = "")) }) { Icon(Icons.Filled.Close, contentDescription = "clear search") }
            },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        BadgedBox(
            badge = { if (filter.active > 0) Badge { Text("${filter.active}") } },
            modifier = Modifier.padding(start = 8.dp),
        ) {
            FilledTonalIconButton(onClick = { sheet = true }) {
                Icon(Icons.Filled.Tune, contentDescription = if (filter.active > 0) "filters, ${filter.active} active" else "filters")
            }
        }
    }
    if (sheet) {
        ModalBottomSheet(onDismissRequest = { sheet = false }) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 32.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Filters", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    if (filter.active > 0) TextButton(onClick = { onChange(LobbyFilter(query = filter.query)) }) { Text("Reset") }
                }
                FilterChips(filter, onChange)
            }
        }
    }
}

/** The kinds of game, the pace and "No password", as chips. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterChips(filter: LobbyFilter, onChange: (LobbyFilter) -> kotlin.Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(filter.open, { onChange(filter.copy(open = !filter.open)) }, label = { Text("Open") })
            FilterChip(filter.full, { onChange(filter.copy(full = !filter.full)) }, label = { Text("Full") })
            FilterChip(filter.running, { onChange(filter.copy(running = !filter.running)) }, label = { Text("Running") })
            var paceMenu by remember { mutableStateOf(false) }
            Box {
                val pace = filter.pace?.let { TimeControlDto(it) }
                FilterChip(
                    pace != null,
                    { paceMenu = true },
                    label = { Text(pace?.let(::paceLabel) ?: "Any pace") },
                    leadingIcon = { Icon(paceIcon(pace), contentDescription = null, Modifier.size(18.dp)) },
                )
                DropdownMenu(expanded = paceMenu, onDismissRequest = { paceMenu = false }) {
                    (listOf<String?>(null) + paces).forEach { type ->
                        DropdownMenuItem(
                            text = { Text(type?.let { paceLabel(TimeControlDto(it)) } ?: "Any pace") },
                            onClick = { paceMenu = false; onChange(filter.copy(pace = type)) },
                        )
                    }
                }
            }
            FilterChip(
                filter.hidePassword,
                { onChange(filter.copy(hidePassword = !filter.hidePassword)) },
                label = { Text("Hide password games") },
                leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null, Modifier.size(18.dp)) },
            )
    }
}

/**
 * The lobby: games of others, open to join, full and waiting to start, and running ones to watch, as [filter] picks
 * them; the folded lobby chat below.
 */
@Composable
private fun ColumnScope.LobbyTab(
    lobbyGames: List<GameInfoDto>,
    me: String,
    previews: Map<String, Path?>,
    busy: Boolean,
    filter: LobbyFilter,
    onFilter: (LobbyFilter) -> kotlin.Unit,
    onOpenProfile: (String) -> kotlin.Unit,
    onNew: () -> kotlin.Unit,
    onJoinByCode: () -> kotlin.Unit,
    onOpenSetup: (String) -> kotlin.Unit,
    onJoin: (GameInfoDto) -> kotlin.Unit,
    onWatch: (GameInfoDto) -> kotlin.Unit,
) {
    // my own lobby games show here too (others look for them here); my running games only in the Games tab
    fun mine(game: GameInfoDto) = game.seats.any { it.username == me }
    val shown = lobbyGames.filter { game -> (game.status == "lobby" || !mine(game)) && filter.matches(game) }
    val (waiting, running) = shown.partition { it.status == "lobby" }
    val (open, full) = waiting.partition { game -> game.seats.any { it.kind == "OPEN" } }
    Box(Modifier.weight(1f).fillMaxWidth()) {
    // the bottom padding keeps the last card clear of the + button
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(top = 4.dp, bottom = 64.dp)) {
        item(key = "filters") { LobbyFilters(filter, onFilter) }
        if (shown.isEmpty()) {
            item(key = "none") {
                // a filter hides them: undo it; nothing at all: start one
                val filtered = filter != LobbyFilter()
                EmptyState(
                    Icons.Filled.Public, if (filtered) "No games match" else "No games right now", Modifier.padding(vertical = 0.dp),
                    action = if (filtered) "Reset filters" else "New game",
                    onAction = { if (filtered) onFilter(LobbyFilter()) else onNew() },
                )
            }
        }
        if (open.isNotEmpty()) item(key = "hOpen") { Heading("Open games · ${open.size}") }
        // Join takes a free seat at once; a tap on the card only looks at the game
        items(open, key = { it.id }) { game ->
            // in my own game I hold a seat already: Open, not Join
            if (mine(game)) LobbyCard(game, me, previews[game.mapName], "Open", enabled = !busy) { onOpenSetup(game.id) }
            else LobbyCard(game, me, previews[game.mapName], "Join", enabled = !busy, onAction = { onJoin(game) }) { onOpenSetup(game.id) }
        }
        if (full.isNotEmpty()) item(key = "hFull") { Heading("Full · waiting for ready · ${full.size}") }
        items(full, key = { it.id }) { game -> LobbyCard(game, me, previews[game.mapName], if (mine(game)) "Open" else "View", enabled = !busy) { onOpenSetup(game.id) } }
        if (running.isNotEmpty()) item(key = "hWatch") { Heading("Running · ${running.size}") }
        items(running, key = { "w" + it.id }) { game -> WatchCard(game, previews[game.mapName], enabled = !busy) { onWatch(game) } }
    }
    PlusMenu(busy, onNew, onJoinByCode, Modifier.align(Alignment.BottomEnd))
    }
    ChatBar("lobby", me, onOpenProfile)
}

/**
 * While notifications are off (the Android 13+ permission or the app's switch), a banner: without them nobody hears
 * of their turn. "Turn on" asks again; Android shows no prompt after a denial, so then the app's settings open.
 */
@Composable
private fun NotificationsOffBanner() {
    val context = LocalContext.current
    fun enabled() = NotificationManagerCompat.from(context).areNotificationsEnabled()
    var on by remember { mutableStateOf(enabled()) }
    // back from the system settings: read again
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { on = enabled() }
    fun openSettings() = context.startActivity(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
    // a "Don't allow" in the prompt stays an answer; granted with the app's switch still off, only the settings help
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        on = enabled()
        if (granted && !on) openSettings()
    }
    val activity = LocalActivity.current
    if (on) return
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
    ) {
        Row(Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.NotificationsOff, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
            Text(
                "Notifications are off: you won't hear when it's your turn",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
            )
            TextButton(colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onErrorContainer), onClick = {
                val permission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                // the screen asked once already: Android prompts again only while it offers a rationale, after a
                // second denial only the settings can grant it
                val prompts = permission && activity != null &&
                    ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.POST_NOTIFICATIONS)
                if (prompts) ask.launch(Manifest.permission.POST_NOTIFICATIONS) else openSettings()
            }) { Text("Turn on") }
        }
    }
}

/** The small + of the Games and Lobby tabs: everything to get into a game of one's own, a new one or one by its invite code. */
@Composable
private fun PlusMenu(busy: Boolean, onNew: () -> kotlin.Unit, onJoinByCode: () -> kotlin.Unit, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    Box(modifier.padding(8.dp)) {
        SmallFloatingActionButton(onClick = { open = true }) { Icon(Icons.Filled.Add, contentDescription = "new game or join with code") }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text("New game") },
                leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null) },
                enabled = !busy,
                onClick = { open = false; onNew() },
            )
            DropdownMenuItem(
                text = { Text("Join with code") },
                leadingIcon = { Icon(Icons.Filled.Key, contentDescription = null) },
                enabled = !busy,
                onClick = { open = false; onJoinByCode() },
            )
        }
    }
}

@Composable
private fun ColumnScope.PrivacyFooter(onOpenPrivacy: () -> kotlin.Unit) {
    Row(Modifier.align(Alignment.CenterHorizontally)) {
        TextButton(onClick = LocalOpenTerms.current) { Text("Terms of use", style = MaterialTheme.typography.bodySmall) }
        TextButton(onClick = onOpenPrivacy) { Text("Privacy policy", style = MaterialTheme.typography.bodySmall) }
    }
}

/** Log in or register; [mailOn] adds the optional e-mail and "Forgot password?". onSubmit gets name, password, e-mail (null if none) and register. */
@Composable
private fun LoginForm(
    enabled: Boolean,
    mailOn: Boolean,
    onOpenPrivacy: () -> kotlin.Unit,
    onForgotPassword: () -> kotlin.Unit,
    onSubmit: (String, String, String?, Boolean) -> kotlin.Unit,
) {
    // saveable: reading the linked terms leaves this screen; the password is never saved
    var name by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var adult by rememberSaveable { mutableStateOf(false) }
    var acceptTerms by rememberSaveable { mutableStateOf(false) }
    OutlinedTextField(
        name,
        { name = it.trim() },
        label = { Text("Username") },
        leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
        singleLine = true,
        keyboardOptions = usernameKeyboard,
        modifier = Modifier.fillMaxWidth(),
    )
    PasswordField("Password", password) { password = it }
    if (mailOn) {
        TextButton(onClick = onForgotPassword, enabled = enabled) { Text("Forgot password?") }
        OutlinedTextField(
            email,
            { email = it.trim() },
            label = { Text("E-mail (optional)") },
            supportingText = { Text("For a password reset") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth(),
        )
    }
    Button(
        onClick = { onSubmit(name, password, null, false) },
        enabled = enabled && name.isNotEmpty() && password.isNotEmpty(),
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
    ) { Text("Log in") }
    Heading("New here?", Modifier.padding(top = 16.dp))
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { adult = !adult }) {
        Checkbox(checked = adult, onCheckedChange = { adult = it })
        Text("I am 16 or older")
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = acceptTerms, onCheckedChange = { acceptTerms = it })
        val openRules = LocalOpenRules.current
        val openTerms = LocalOpenTerms.current
        val linkStyle = TextLinkStyles(SpanStyle(color = MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline))
        // one paragraph that wraps; the links open their screens, the rest of the text toggles the box
        Text(
            buildAnnotatedString {
                append("I accept the ")
                withLink(LinkAnnotation.Clickable("terms", linkStyle) { openTerms() }) { append("terms of use") }
                append(" and the ")
                withLink(LinkAnnotation.Clickable("rules", linkStyle) { openRules() }) { append("rules") }
                append(". The ")
                // told, not accepted: a privacy policy is information, no contract
                withLink(LinkAnnotation.Clickable("privacy", linkStyle) { onOpenPrivacy() }) { append("privacy policy") }
                append(" says what we store.")
            },
            modifier = Modifier.weight(1f).clickable { acceptTerms = !acceptTerms },
        )
    }
    OutlinedButton(
        onClick = { onSubmit(name, password, email.takeIf { mailOn && it.isNotEmpty() }, true) },
        enabled = enabled && name.isNotEmpty() && password.isNotEmpty() && adult && acceptTerms,
        modifier = Modifier.fillMaxWidth(),
    ) { Text("Register") }
}

/** One line on how a game stands: whose turn and the pace, how far a setup is, or the result of a finished game. */
private fun gameStatus(game: GameInfoDto, me: String, presence: Map<String, Boolean> = emptyMap()): String = when (game.status) {
    "running" -> game.turn?.let { turn ->
        val who = when {
            turn.ai -> "AI to move"
            turn.username == me -> "Your turn"
            else -> "${turn.username ?: displayName(turn.nation)} to move"
        }
        // an open offer (to end the game, to allow edit mode) comes first: it wants an answer whoever is to move
        (LobbyLists.offers(game).map { LobbyLists.endOfferText(it, me) } + listOfNotNull(who, "away".takeIf { isAway(turn, me, presence) }, game.timeControl?.let(::paceLabel)))
            .joinToString(" · ")
    }.orEmpty()
    "lobby" -> {
        // free seats first, as they hold the start up longest
        val free = game.seats.count { it.kind == "OPEN" }
        val humans = game.seats.filter { it.kind == "HUMAN" }
        val pace = game.timeControl?.let { " · " + paceLabel(it) }.orEmpty()
        if (free > 0) "$free free · ${visibilityLabel(game)}$pace" else "Full · ${humans.count { it.ready }}/${humans.size} ready$pace"
    }
    "finished" -> {
        val myNations = game.seats.filter { it.username == me }.map { it.nation }
        when {
            // as in the stats: giving up stays a resignation even if the team won later
            game.seats.any { it.username == me && it.resigned } -> "Resigned"
            game.winners.isEmpty() -> "No winner"
            game.winners.any { it in myNations } -> "Won"
            myNations.isNotEmpty() -> "Lost"
            else -> "Won by " + game.winners.joinToString { displayName(it) }
        }
    }
    else -> game.status.replaceFirstChar { it.uppercase() }
}

/** A game as one plain row: map picture, name, [status] and the map and round; [action] is an optional button on the right. */
@Composable
private fun GameRow(
    game: GameInfoDto,
    preview: Path?,
    status: String,
    statusColor: Color = Color.Unspecified,
    statusIcon: ImageVector? = null,
    // lobby cards: who is in (the creator first), so a game and its players are seen at once
    showPlayers: Boolean = false,
    action: @Composable () -> kotlin.Unit = {},
) {
    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
        MapThumb(preview, 52.dp)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            // the creator's name for the game, else the scenario's
            Text(game.title ?: game.gameName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            // the colour of "Won" and "Lost" is chosen from the plain status in GameCard
            val line = if (game.rated && status.isNotEmpty()) "Rated · $status" else status
            if (line.isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    statusIcon?.let { Icon(it, contentDescription = null, tint = statusColor.takeOrElse { LocalContentColor.current }, modifier = Modifier.size(18.dp).padding(end = 4.dp)) }
                    Text(line, style = MaterialTheme.typography.bodyMedium, color = statusColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            val players = (listOf(game.creator) + game.seats.mapNotNull { it.username }).filter { it.isNotEmpty() }.distinct()
            val details = listOfNotNull(
                players.takeIf { showPlayers && it.isNotEmpty() }?.joinToString(", "),
                game.gameName.takeIf { game.title != null },
                mapTitle(game.mapName).takeUnless { it.equals(game.gameName, ignoreCase = true) },
                game.round.takeIf { it > 0 }?.let { "Round $it" },
            ).joinToString(" · ")
            if (details.isNotEmpty()) {
                Text(details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        action()
    }
}

/** One of my games; a tap opens a lobby game's setup or a running game. My turn stands out in the primary colours. */
@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun GameCard(
    game: GameInfoDto,
    me: String,
    preview: Path?,
    enabled: Boolean,
    archiveLabel: String,
    onArchive: () -> kotlin.Unit,
    onOpen: () -> kotlin.Unit,
) {
    val tappable = game.status == "running" || game.status == "lobby"
    var menu by remember { mutableStateOf(false) }
    val colors = if (isMyTurn(game, me)) {
        CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    } else {
        CardDefaults.cardColors()
    }
    val presence by Social.presence.collectAsState()
    val status = gameStatus(game, me, presence)
    // colour plus a trophy, so the outcome never depends on colour alone
    val (statusColor, statusIcon) = when (status) {
        "Won" -> FREE_SEAT to Icons.Filled.EmojiEvents
        "Lost" -> MaterialTheme.colorScheme.error to null
        else -> Color.Unspecified to null
    }
    Box {
        Card(
            Modifier.fillMaxWidth().combinedClickable(
                enabled = enabled,
                onClickLabel = if (tappable) "open" else null,
                onLongClickLabel = archiveLabel,
                onLongClick = { menu = true },
                onClick = { if (tappable) onOpen() },
            ),
            colors = colors,
        ) {
            GameRow(game, preview, status, statusColor, statusIcon)
            game.error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(start = 10.dp, end = 10.dp, bottom = 10.dp)) }
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(text = { Text(archiveLabel) }, onClick = { menu = false; onArchive() })
        }
    }
}

/** A lobby game I hold no seat in; Join (or a tap) opens its setup, where a free seat is taken. */
@Composable
private fun LobbyCard(
    game: GameInfoDto,
    me: String,
    preview: Path?,
    action: String,
    enabled: Boolean,
    // the button's own action; none: it opens the game as a tap on the card does
    onAction: (() -> kotlin.Unit)? = null,
    onOpen: () -> kotlin.Unit,
) {
    Card(Modifier.fillMaxWidth().then(if (enabled) Modifier.clickable(onClick = onOpen) else Modifier)) {
        GameRow(game, preview, gameStatus(game, me), statusIcon = lockOf(game), showPlayers = true) {
            Button(onClick = onAction ?: onOpen, enabled = enabled) { Text(action) }
        }
    }
}

/** The lock of a password game, shown before its status. */
private fun lockOf(game: GameInfoDto) = if (game.visibility == "password") Icons.Filled.Lock else null

/** A running game whose turn is this old says so in the lobby. */
private const val QUIET_GAME_MS = 48 * 3_600_000L

/**
 * A running game of others: its pace and the Watch button, greyed out without spectators. Version 0: the server
 * has no save old enough for spectators yet.
 */
@Composable
private fun WatchCard(game: GameInfoDto, preview: Path?, enabled: Boolean, onWatch: () -> kotlin.Unit) {
    val watchable = game.allowSpectators && game.version > 0
    // a turn nobody has played for days: the game still runs for the server, but there is nothing to watch (#111)
    val now = System.currentTimeMillis()
    val quiet = game.turnSince?.takeIf { now - it >= QUIET_GAME_MS }?.let { "No move for ${waitingText(it, now)}" }
    val status = listOfNotNull(
        "No spectators".takeUnless { game.allowSpectators },
        // instead of "Running" (the section's title says that): next to the Watch button there is room for one of them
        quiet ?: "Running".takeIf { game.allowSpectators },
        game.timeControl?.let(::paceLabel),
    ).joinToString(" · ")
    Card(Modifier.fillMaxWidth().alpha(if (game.allowSpectators) 1f else 0.6f)) {
        GameRow(game, preview, status, statusIcon = lockOf(game), showPlayers = true) {
            if (game.allowSpectators) OutlinedButton(onClick = onWatch, enabled = enabled && watchable) { Text("Watch") }
        }
    }
}

/** Requests, online and offline friends as cards, blocked users, and the floating "Add friend" button. */
@Composable
private fun ColumnScope.FriendsTab(
    friends: List<FriendDto>,
    enabled: Boolean,
    change: ((ServerApi) -> kotlin.Unit) -> kotlin.Unit,
    onOpenChat: (String) -> kotlin.Unit,
    onOpenProfile: (String) -> kotlin.Unit,
) {
    val presence by Social.presence.collectAsState()
    val blocked by Social.blocked.collectAsState()
    val unread by Social.unread.collectAsState()
    var adding by remember { mutableStateOf(false) }
    var reporting by remember { mutableStateOf<String?>(null) }
    // the friend to remove (false) or block (true), once confirmed: undoing either needs a new friend request
    var confirming by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    val (accepted, requests) = friends.partition { it.status == "accepted" }
    val (online, offline) = accepted.partition { presence[it.username] ?: it.online }

    @Composable
    fun Friend(friend: FriendDto, isOnline: Boolean) = FriendCard(
        friend,
        isOnline,
        unread = friend.channel?.let { unread[it] } ?: 0,
        enabled = enabled,
        onChat = { onOpenChat(friend.username) },
        onRemove = { confirming = friend.username to false },
        onBlock = { confirming = friend.username to true },
        onReport = { reporting = friend.username },
        onProfile = { onOpenProfile(friend.username) },
    )

    Box(Modifier.weight(1f).fillMaxWidth()) {
        // the bottom padding keeps the last card's buttons clear of the floating button
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(top = 4.dp, bottom = 80.dp)) {
            if (requests.isNotEmpty()) item { Heading("Requests · ${requests.size}") }
            items(requests, key = { "p" + it.username }) { friend -> RequestCard(friend, enabled, change) { onOpenProfile(friend.username) } }
            if (online.isNotEmpty()) item { Heading("Online · ${online.size}") }
            items(online, key = { "f" + it.username }) { Friend(it, true) }
            if (offline.isNotEmpty()) item { Heading("Offline · ${offline.size}") }
            items(offline, key = { "f" + it.username }) { Friend(it, false) }
            if (accepted.isEmpty()) item { EmptyState(Icons.Filled.Group, "No friends yet") }
            blockedSection(blocked, enabled, change)
        }
        ExtendedFloatingActionButton(
            onClick = { adding = true },
            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
            text = { Text("Add friend") },
            modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
        )
    }

    if (adding) {
        TextDialog("Add friend", "Username", "Send request", usernameKeyboard, onDismiss = { adding = false }) { who ->
            adding = false
            change { it.requestFriend(who) }
        }
    }
    confirming?.let { (user, block) ->
        AppDialog(
            title = if (block) "Block $user?" else "Remove $user?",
            subtitle = if (block) "Ends the friendship and hides their messages." else "To be friends again, one of you sends a new request.",
            onDismiss = { confirming = null },
            buttons = {
                TextButton(onClick = { confirming = null }) { Text("Cancel") }
                Button(onClick = {
                    confirming = null
                    change { if (block) it.block(user) else it.removeFriend(user) }
                }) { Text(if (block) "Block" else "Remove") }
            },
        ) {}
    }
    reporting?.let { user ->
        ReportDialog(user, "name", onDismiss = { reporting = null })
    }
}

/** Blocked users, each with "Unblock". */
private fun LazyListScope.blockedSection(blocked: Set<String>, enabled: Boolean, change: ((ServerApi) -> kotlin.Unit) -> kotlin.Unit) {
    if (blocked.isEmpty()) return
    item { Heading("Blocked · ${blocked.size}") }
    items(blocked.sorted(), key = { "b$it" }) { user ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(user, modifier = Modifier.weight(1f).padding(start = 6.dp))
            TextButton(onClick = { change { it.unblock(user) } }, enabled = enabled) { Text("Unblock") }
        }
    }
}

/** An incoming request (Accept or decline) or my outgoing one (withdraw); the avatar opens the profile. */
@Composable
private fun RequestCard(friend: FriendDto, enabled: Boolean, change: ((ServerApi) -> kotlin.Unit) -> kotlin.Unit, onProfile: () -> kotlin.Unit) {
    val incoming = friend.status == "incoming"
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(friend.username, OFFLINE_DOT, onProfile, icon = friend.icon)
            NameAndStatus(friend.username, if (incoming) "wants to be your friend" else "request sent")
            if (incoming) Button(onClick = { change { it.acceptFriend(friend.username) } }, enabled = enabled) { Text("Accept") }
            IconButton(onClick = { change { it.removeFriend(friend.username) } }, enabled = enabled) {
                Icon(Icons.Filled.Close, contentDescription = if (incoming) "decline ${friend.username}" else "withdraw request to ${friend.username}")
            }
        }
    }
}

/** An accepted friend: status dot and line, unread badge, chat button and the ⋮ menu; a tap opens the chat, the avatar the profile. */
@Composable
private fun FriendCard(
    friend: FriendDto,
    online: Boolean,
    unread: Int,
    enabled: Boolean,
    onChat: () -> kotlin.Unit,
    onRemove: () -> kotlin.Unit,
    onBlock: () -> kotlin.Unit,
    onReport: () -> kotlin.Unit,
    onProfile: () -> kotlin.Unit,
) {
    var menu by remember { mutableStateOf(false) }
    // the server sends activity only for online friends; live presence may have turned them offline since
    val activity = friend.activity?.takeIf { online }
    val status = when {
        activity != null -> activity
        online -> "online"
        else -> friend.lastSeen?.let { "last seen " + DateUtils.getRelativeTimeSpanString(it, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS) } ?: "offline"
    }
    Card(Modifier.fillMaxWidth().clickable(onClick = onChat)) {
        Row(Modifier.padding(start = 10.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(friend.username, if (activity != null) PLAYING_DOT else if (online) ONLINE_DOT else OFFLINE_DOT, onProfile, icon = friend.icon)
            NameAndStatus(friend.username, status)
            if (unread > 0) Badge { Text("$unread", modifier = Modifier.semantics { contentDescription = "$unread unread" }) }
            IconButton(onClick = onChat) { Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "chat with ${friend.username}") }
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, contentDescription = "more for ${friend.username}") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Profile") }, onClick = { menu = false; onProfile() })
                    DropdownMenuItem(text = { Text("Remove friend") }, enabled = enabled, onClick = { menu = false; onRemove() })
                    DropdownMenuItem(text = { Text("Block") }, enabled = enabled, onClick = { menu = false; onBlock() })
                    DropdownMenuItem(text = { Text("Report") }, enabled = enabled, onClick = { menu = false; onReport() })
                }
            }
        }
    }
}

/** One text field and a confirm button that sends the trimmed text. */
@Composable
private fun TextDialog(
    title: String,
    label: String,
    confirm: String,
    keyboard: KeyboardOptions,
    maxLength: Int = 100,
    onDismiss: () -> kotlin.Unit,
    onConfirm: (String) -> kotlin.Unit,
) {
    var text by remember { mutableStateOf("") }
    AppDialog(
        title = title,
        onDismiss = onDismiss,
        buttons = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
            Button(enabled = text.isNotBlank(), onClick = { onConfirm(text.trim()) }) { Text(confirm) }
        },
    ) {
        OutlinedTextField(text, { text = it.take(maxLength) }, label = { Text(label) }, keyboardOptions = keyboard, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp))
    }
}

/**
 * Reads an invite (the code, or "gameId:code" as the copy button shares it), looks the game up with [find] and offers
 * its open seats; [onJoin] gets the game id, the code and the chosen nation.
 */
/** A running game's map is not on this device: offers its download and calls [onInstalled] once it is there. */
@Composable
private fun MissingMapDialog(mapName: String, onDismiss: () -> kotlin.Unit, onInstalled: () -> kotlin.Unit) {
    val key = MapEntry.normalizeName(mapName)
    val listing by MapDownloadManager.listing.collectAsState()
    val downloads by MapDownloadManager.downloads.collectAsState()
    val installed by MapDownloadManager.installed.collectAsState()
    // only a download seen here opens the game: a map that is there but unreadable must not open it in a loop
    var started by remember { mutableStateOf(key in MapDownloadManager.downloads.value) }
    LaunchedEffect(Unit) { if (listing is ListingState.Idle) MapDownloadManager.refreshListing() }
    LaunchedEffect(installed) { if (started && key in installed) onInstalled() }
    val entry = (listing as? ListingState.Loaded)?.maps?.firstOrNull { it.normalizedName == key }
    val download = downloads[key]
    val map = entry?.name ?: mapName
    AppDialog(
        title = "Map needed",
        onDismiss = onDismiss,
        buttons = {
            // a running download goes on in the background; the game opens with the next tap on it
            TextButton(onClick = onDismiss) { Text("Close") }
            if (entry != null && (download == null || download is DownloadState.Failed)) {
                Button(onClick = { started = true; MapDownloadManager.dismissError(entry); MapDownloadManager.download(entry) }) {
                    Text(if (download == null) "Download" else "Retry")
                }
            }
        },
    ) {
        Text(
            when {
                download is DownloadState.Downloading -> "Downloading $map" + (download.fraction?.let { " ${(it * 100).toInt()}%" } ?: "…")
                download is DownloadState.Installing -> "Installing $map…"
                download is DownloadState.Failed -> download.message
                entry != null -> "This game is played on $map, which is not on this device. Download it" +
                    (entry.sizeBytes?.let { String.format(Locale.ROOT, " (%.0f MB)", it / 1_048_576.0) } ?: "") + " to open the game."
                listing is ListingState.Error -> "This game is played on $map, which is not on this device. The map list could not be loaded: " +
                    "get the map from Maps on the home screen."
                listing is ListingState.Loaded -> "This game is played on $map, which is not on this device and not in the map list."
                else -> "Looking up $map…"
            },
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
    }
}

@Composable
private fun JoinByCodeDialog(
    find: suspend (code: String) -> GameInfoDto,
    onDismiss: () -> kotlin.Unit,
    onJoin: (String, String, String) -> kotlin.Unit,
) {
    var invite by remember { mutableStateOf("") }
    var found by remember { mutableStateOf<GameInfoDto?>(null) }
    var nation by remember { mutableStateOf<String?>(null) }
    var problem by remember { mutableStateOf<String?>(null) }
    var searching by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    // "gameId:code", also typed as "gameId: code"
    val code = invite.substringAfterLast(':').trim()
    val open = found?.seats.orEmpty().filter { it.kind == "OPEN" && it.username == null }.map { it.nation }
    AppDialog(
        title = "Join by code",
        onDismiss = onDismiss,
        buttons = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
            val game = found
            if (game == null) {
                Button(
                    enabled = code.isNotBlank() && !searching,
                    onClick = {
                        searching = true
                        problem = null
                        scope.launch {
                            // the field is locked while this runs, so the result belongs to the code still shown
                            try {
                                val game = find(code)
                                found = game
                                // one open seat: nothing to choose
                                nation = game.seats.filter { it.kind == "OPEN" && it.username == null }.singleOrNull()?.nation
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                problem = e.message ?: "No game with this code"
                            } finally {
                                searching = false
                            }
                        }
                    },
                ) { Text("Find game") }
            } else {
                Button(enabled = nation != null, onClick = { nation?.let { onJoin(game.id, code, it) } }) { Text("Join") }
            }
        },
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            OutlinedTextField(
                invite,
                { invite = it; found = null; nation = null; problem = null },
                label = { Text("Invite code") },
                leadingIcon = { Icon(Icons.Filled.Key, contentDescription = null) },
                enabled = !searching,
                isError = problem != null,
                supportingText = problem?.let { { Text(it) } },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            found?.let { game ->
                Text(
                    if (game.creator.isBlank()) game.gameName else "${game.gameName} by ${game.creator}",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                )
                if (open.isEmpty()) Text("No open seat left in this game.")
                open.forEach { seat ->
                    Row(
                        Modifier.fillMaxWidth().selectable(selected = seat == nation, onClick = { nation = seat }, role = Role.RadioButton),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = seat == nation, onClick = null)
                        Text(seat, modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
        }
    }
}
