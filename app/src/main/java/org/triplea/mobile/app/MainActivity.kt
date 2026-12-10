package org.triplea.mobile.app

import android.os.Build
import org.triplea.mobile.app.stats.UsagePing
import android.util.Log
import android.os.Bundle
import androidx.activity.ComponentActivity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.flow.MutableStateFlow
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.NavHostController
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.ui.Modifier
import org.triplea.mobile.app.online.Social
import org.triplea.mobile.app.ui.DefenderBanner
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.compose.rememberNavController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import org.triplea.mobile.app.game.GameController
import org.triplea.mobile.app.online.OnlineSession
import java.nio.file.Path
import org.triplea.mobile.app.ui.GameScreen
import org.triplea.mobile.app.ui.AboutScreen
import org.triplea.mobile.app.ui.DirectChatScreen
import org.triplea.mobile.app.ui.HomeScreen
import org.triplea.mobile.app.ui.MultiplayerScreen
import org.triplea.mobile.app.ui.HowToPlayScreen
import org.triplea.mobile.app.ui.LoadGameScreen
import org.triplea.mobile.app.ui.MapBrowserScreen
import org.triplea.mobile.app.ui.OnlineScreen
import org.triplea.mobile.app.ui.AccountScreen
import org.triplea.mobile.app.ui.ForgotPasswordScreen
import org.triplea.mobile.app.ui.LegalScreen
import org.triplea.mobile.app.ui.LocalOpenRules
import org.triplea.mobile.app.ui.LocalOpenTerms
import org.triplea.mobile.app.ui.RulesScreen
import org.triplea.mobile.app.ui.OnlineSetupScreen
import org.triplea.mobile.app.ui.LeaderboardScreen
import org.triplea.mobile.app.ui.ProfileScreen
import org.triplea.mobile.app.ui.SettingsScreen
import org.triplea.mobile.app.ui.SetupScreen
import org.triplea.mobile.app.forum.DiceRegistrationScreen
import org.triplea.mobile.app.forum.ForumAccount
import org.triplea.mobile.app.forum.ForumGamesScreen
import org.triplea.mobile.forum.Forum
import org.triplea.mobile.app.forum.ForumLoginScreen
import org.triplea.mobile.app.forum.ForumSaves
import org.triplea.mobile.app.forum.ForumThreadScreen
import org.triplea.mobile.app.forum.ForumTurnJob
import org.triplea.mobile.forum.NodeBbClient

/** Holds navigation arguments that are awkward to encode into a route string. */
object NavArgs {
    @Volatile
    var saveFile: Path? = null

    /** The forum thread the thread screen shows, and that a save opened from it belongs to. */
    @Volatile
    var forumThread: NodeBbClient.GameThread? = null

    /** The setup screen starts a new play-by-forum game. */
    @Volatile
    var newForumGame: Boolean = false

    /** A save game handed to the app by another app (a chat, a mail); the load screen imports it. */
    val pendingImport = MutableStateFlow<Uri?>(null)

    /** An online game to open (a tapped notification, the battle banner); the Online screen opens it once logged in. */
    val pendingGame = MutableStateFlow<String?>(null)

    /** The forum thread a tapped "your turn" notification opens. */
    val pendingThread = MutableStateFlow<NodeBbClient.GameThread?>(null)

    /**
     * A turn or save is being written up or sent to the forum: no other screen may open by itself. Leaving would lose the
     * comment, and a send under way would finish unseen, so the turn could be posted twice.
     */
    val forumPostOpen = MutableStateFlow(false)
}

class MainActivity : ComponentActivity() {
    companion object {
        /** The online game a notification opens; the FCM data key too, so a tap on a push the system showed carries it. */
        const val EXTRA_GAME_ID = "gameId"
        private val GAME_ID = Regex("[A-Za-z0-9]{1,32}")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // a recreate must not replay the launch intent (the same save imported, the same thread opened again), nor must a
        // start from the recent apps, which brings the intent of days ago back
        val fromRecents = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        if (savedInstanceState == null && !fromRecents) takeIntent(intent)
        setContent {
            TripleATheme {
                Surface {
                    AppNavigation()
                }
            }
        }
    }

    // the only activity, and rotation does not recreate it: started and stopped mean the app is seen or not
    override fun onStart() {
        super.onStart()
        Social.foreground()
        // the app came to the front: look for forum turns at once instead of at the next periodic check
        ForumTurnJob.checkNow(this)
        UsagePing.maybeSend(this)
    }

    override fun onStop() {
        super.onStop()
        Social.background()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        takeIntent(intent)
    }

    private fun takeIntent(intent: Intent?) {
        if (intent?.action == ForumTurnJob.ACTION_OPEN_THREAD) {
            val topic = intent.getIntExtra(ForumTurnJob.EXTRA_TOPIC, 0)
            val forum = Forum.entries.firstOrNull { it.name == intent.getStringExtra(ForumTurnJob.EXTRA_FORUM) } ?: Forum.TRIPLEA
            if (topic > 0) {
                NavArgs.pendingThread.value = NodeBbClient.GameThread.of(
                    forum,
                    topic,
                    intent.getStringExtra(ForumTurnJob.EXTRA_SLUG).orEmpty(),
                    intent.getStringExtra(ForumTurnJob.EXTRA_TITLE).orEmpty(),
                )
            }
            return
        }
        val uri: Uri? = when (intent?.action) {
            Intent.ACTION_VIEW -> intent.data
            // shared "to" the app: the file travels as a stream extra, not as the data URI
            Intent.ACTION_SEND -> @Suppress("DEPRECATION") (
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                else intent.getParcelableExtra(Intent.EXTRA_STREAM)
            )
            else -> null
        }
        Log.i("Import", "intent action=${intent?.action} type=${intent?.type} data=${intent?.data} stream=$uri")
        if (uri != null) NavArgs.pendingImport.value = uri
        // only a server game id; anything else an app could put here is ignored
        intent?.getStringExtra(EXTRA_GAME_ID)?.takeIf { GAME_ID.matches(it) }?.let { NavArgs.pendingGame.value = it }
        intent?.removeExtra(EXTRA_GAME_ID)
    }
}

@Composable
private fun TripleATheme(content: @Composable () -> Unit) {
    val settings by AppSettings.state.collectAsState()
    val dark = when (settings.theme) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val scheme = if (dark) {
        darkColorScheme(primary = Color(0xFF9FC5E8), secondary = Color(0xFFC9B37E))
    } else {
        lightColorScheme(primary = Color(0xFF2E4A62), secondary = Color(0xFF8A6D2F))
    }
    // the default Material sizes are small for a map game held at arm's length: raise the small styles
    val base = Typography()
    val typography = Typography(
        bodySmall = base.bodySmall.copy(fontSize = 14.sp, lineHeight = 19.sp),
        bodyMedium = base.bodyMedium.copy(fontSize = 16.sp, lineHeight = 22.sp),
        labelSmall = base.labelSmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
        labelMedium = base.labelMedium.copy(fontSize = 14.sp, lineHeight = 18.sp),
        labelLarge = base.labelLarge.copy(fontSize = 16.sp, lineHeight = 20.sp),
        titleSmall = base.titleSmall.copy(fontSize = 16.sp, lineHeight = 22.sp),
    )
    MaterialTheme(colorScheme = scheme, typography = typography, content = content)
}

@Composable
private fun AppNavigation() {
    val navController = rememberNavController()
    val pendingImport by NavArgs.pendingImport.collectAsState()
    val forumPostOpen by NavArgs.forumPostOpen.collectAsState()
    LaunchedEffect(pendingImport, forumPostOpen) {
        if (pendingImport != null && !forumPostOpen) navController.navigate("load") { launchSingleTop = true }
    }
    val pendingThread by NavArgs.pendingThread.collectAsState()
    LaunchedEffect(pendingThread, forumPostOpen) {
        val thread = pendingThread ?: return@LaunchedEffect
        if (forumPostOpen) return@LaunchedEffect
        NavArgs.forumThread = thread
        if (navController.currentDestination?.route == "game" && GameController.watching) {
            // a save only looked at has nothing to lose: it goes, with the thread it came from, so Back leads home
            navController.navigate("forum/thread") { popUpTo("home") }
            GameController.quit()
        } else {
            // on top of a running game, as its menu's "Forum thread" does: Back leads to the game, and opening another asks
            navController.navigate("forum/thread")
        }
        NavArgs.pendingThread.value = null
    }
    val pendingGame by NavArgs.pendingGame.collectAsState()
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route
    // a running local game is never quit silently: the player confirms first (see the dialog below)
    val gameOver by GameController.gameOver.collectAsState()
    // on any screen: the game also runs under its forum thread or the load screen. session and watching are plain fields,
    // not Compose state: right here because a session starts and ends before the route changes, which recomposes this;
    // gameOver is read as state for the end of the game
    val localRunning = gameOver == null && GameController.localGameRunning
    LaunchedEffect(pendingGame, localRunning) {
        if (pendingGame == null || localRunning) return@LaunchedEffect
        // the online game already shown: nothing to open, no reconnect
        val shown = GameController.session
        if (currentRoute == "game" && shown is OnlineSession && shown.gameId == pendingGame) {
            NavArgs.pendingGame.value = null
            return@LaunchedEffect
        }
        // a forum save only looked at goes as the Leave of the dialog below does: nothing to lose, nothing kept loaded
        if (currentRoute == "game" && GameController.watching) {
            navController.navigate("online") { popUpTo("home") }
            GameController.quit()
            return@LaunchedEffect
        }
        // already on Online: OnlineScreen opens it; a singleTop navigate would replace (dispose) that screen mid-open
        if (currentRoute != "online") navController.navigate("online") {
            popUpTo("online")
            launchSingleTop = true
        }
    }
    if (pendingGame != null && localRunning) {
        AlertDialog(
            onDismissRequest = { NavArgs.pendingGame.value = null },
            title = { Text("Leave this game to decide?") },
            // the autosave is from the start of the round
            text = { Text("What you did since the last save is lost.") },
            confirmButton = {
                TextButton(onClick = {
                    // navigate first: GameScreen's onQuit acts only while the game route is shown
                    navController.navigate("online") { popUpTo("home") }
                    GameController.quit()
                }) { Text("Leave") }
            },
            dismissButton = { TextButton(onClick = { NavArgs.pendingGame.value = null }) { Text("Stay") } },
        )
    }
    val notices by Social.notices.collectAsState()
    // inside that same game its question dialog is already open
    val playing = (GameController.session as? OnlineSession)?.gameId?.takeIf { currentRoute == "game" }
    val bannerNotices = notices.values.filter { it.gameId != playing }.sortedBy { it.deadline ?: Long.MAX_VALUE }
    Column(Modifier.fillMaxSize()) {
        // "Decide now" takes the notification tap's path, with its "Leave this game to decide?" in a local game
        if (bannerNotices.isNotEmpty()) DefenderBanner(bannerNotices) { NavArgs.pendingGame.value = it }
        CompositionLocalProvider(
            LocalOpenRules provides { navController.navigate("rules") },
            LocalOpenTerms provides { navController.navigate("terms") },
        ) {
            AppRoutes(navController, Modifier.weight(1f).then(if (bannerNotices.isNotEmpty()) Modifier.consumeWindowInsets(WindowInsets.statusBars) else Modifier))
        }
    }
}

@Composable
private fun AppRoutes(navController: NavHostController, modifier: Modifier) {
    NavHost(navController = navController, startDestination = "home", modifier = modifier) {
        composable("home") {
            HomeScreen(
                onNewGame = {
                    NavArgs.saveFile = null
                    NavArgs.forumThread = null
                    NavArgs.newForumGame = false
                    navController.navigate("setup")
                },
                onLoadGames = { navController.navigate("load") },
                onMultiplayer = { navController.navigate("multiplayer") },
                onMapBrowser = { navController.navigate("maps") },
                onSettings = { navController.navigate("settings") },
                onHowToPlay = { navController.navigate("howto") },
                onAbout = { navController.navigate("about") },
            )
        }
        composable("multiplayer") {
            MultiplayerScreen(
                onOnline = { navController.navigate("online") },
                onPlayByForum = { navController.navigate("forum") },
                onBack = { navController.popBackStack() },
            )
        }
        composable("online") {
            OnlineScreen(
                onBack = { navController.popBackStack() },
                onOpenGame = { navController.navigate("game") },
                onOpenSetup = { id -> navController.navigate("onlineSetup" + (id?.let { "?game=$it" } ?: "")) },
                onOpenChat = { username -> navController.navigate("chat/$username") { launchSingleTop = true } },
                onOpenAccount = { sentTo -> navController.navigate("account" + (sentTo?.let { "?sentTo=" + Uri.encode(it) } ?: "")) },
                onOpenPrivacy = { navController.navigate("privacy") },
                onForgotPassword = { navController.navigate("forgotPassword") },
                onOpenProfile = { username -> navController.navigate("profile/" + Uri.encode(username)) },
                onOpenLeaderboard = { navController.navigate("leaderboard") },
            )
        }
        composable("account?sentTo={sentTo}", arguments = listOf(navArgument("sentTo") { type = NavType.StringType; nullable = true })) { entry ->
            AccountScreen(onBack = { navController.popBackStack() }, mailedTo = entry.arguments?.getString("sentTo"))
        }
        composable("profile/{username}") { entry ->
            ProfileScreen(
                username = entry.arguments?.getString("username").orEmpty(),
                onBack = { navController.popBackStack() },
                onOpenGame = { navController.navigate("game") },
            )
        }
        composable("leaderboard") {
            LeaderboardScreen(
                onBack = { navController.popBackStack() },
                onOpenProfile = { username -> navController.navigate("profile/" + Uri.encode(username)) },
            )
        }
        composable("privacy") {
            LegalScreen("Privacy policy", "privacy.md", onBack = { navController.popBackStack() })
        }
        composable("terms") {
            LegalScreen("Terms of use", "terms.md", onBack = { navController.popBackStack() })
        }
        composable("rules") {
            RulesScreen(onBack = { navController.popBackStack() })
        }
        composable("forgotPassword") {
            // logged in: back to the online lists, which read the new tokens
            ForgotPasswordScreen(onBack = { navController.popBackStack() }, onLoggedIn = { navController.popBackStack() })
        }
        composable("chat/{username}") { entry ->
            DirectChatScreen(username = entry.arguments?.getString("username").orEmpty(), onBack = { navController.popBackStack() })
        }
        composable("onlineSetup?game={game}", arguments = listOf(navArgument("game") { type = NavType.StringType; nullable = true })) { entry ->
            OnlineSetupScreen(
                gameId = entry.arguments?.getString("game"),
                onBack = { navController.popBackStack() },
                onOpenProfile = { username -> navController.navigate("profile/" + Uri.encode(username)) },
                // the game's quit goes back to the online lists, not to this setup
                onOpenGame = { navController.navigate("game") { popUpTo("online") } },
                onOpenMaps = { navController.navigate("maps") },
            )
        }
        composable("forum") {
            ForumGamesScreen(
                onSignIn = { navController.navigate("forum/login") },
                onOpenThread = { thread ->
                    NavArgs.forumThread = thread
                    navController.navigate("forum/thread")
                },
                onNewGame = {
                    NavArgs.saveFile = null
                    NavArgs.forumThread = null
                    NavArgs.newForumGame = true
                    navController.navigate("setup")
                },
                onBack = { navController.popBackStack() },
            )
        }
        composable("forum/thread") {
            val thread = NavArgs.forumThread
            if (thread == null) {
                LaunchedEffect(Unit) { navController.popBackStack() }
            } else {
                ForumThreadScreen(
                    thread = thread,
                    onOpenSave = { save ->
                        NavArgs.saveFile = save
                        NavArgs.newForumGame = false
                        navController.navigate("setup")
                    },
                    onWatch = { navController.navigate("game") },
                    onSignIn = {
                        // the login opens on the forum the thread is on
                        ForumAccount.select(thread.forum())
                        navController.navigate("forum/login")
                    },
                    onStartGame = {
                        // the setup's game list and dice emails, the game then posting to this thread
                        NavArgs.saveFile = null
                        NavArgs.newForumGame = false
                        navController.navigate("setup")
                    },
                    onBack = { navController.popBackStack() },
                )
            }
        }
        composable("dice/register") {
            DiceRegistrationScreen(onBack = { navController.popBackStack() })
        }
        composable("forum/login") {
            ForumLoginScreen(
                forum = ForumAccount.selected.value,
                onSignedIn = { navController.popBackStack() },
                onBack = { navController.popBackStack() },
            )
        }
        composable("about") {
            AboutScreen(onBack = { navController.popBackStack() }, onOpenPrivacy = { navController.navigate("privacy") })
        }
        composable("howto") {
            HowToPlayScreen(onBack = { navController.popBackStack() })
        }
        composable("load") {
            LoadGameScreen(
                onBack = { navController.popBackStack() },
                onLoad = { save ->
                    NavArgs.saveFile = save
                    // a save downloaded from a forum thread still posts to it
                    NavArgs.forumThread = ForumSaves.threadFor(save)
                    NavArgs.newForumGame = false
                    navController.navigate("setup")
                },
            )
        }
        composable("settings") {
            SettingsScreen(onBack = { navController.popBackStack() })
        }
        composable("maps") {
            MapBrowserScreen(onBack = { navController.popBackStack() })
        }
        composable("setup") {
            SetupScreen(
                saveFile = NavArgs.saveFile,
                forumThread = NavArgs.forumThread,
                newForumGame = NavArgs.newForumGame,
                onRegisterDiceEmail = { navController.navigate("dice/register") },
                onGameStarted = {
                    navController.navigate("game") {
                        popUpTo("home") { inclusive = false }
                    }
                },
                onBack = { navController.popBackStack() },
            )
        }
        composable("game") {
            GameScreen(
                onQuit = {
                    // a replay goes back to its profile, an online game to its list (only online games sit on top
                    // of it). Only from the game itself: the screen calls this again once the session is gone, and a
                    // forum game ended by a sent turn has already moved to its thread
                    val shown = navController.currentDestination?.route == "game"
                    val back = shown && (navController.popBackStack("profile/{username}", inclusive = false) || navController.popBackStack("online", inclusive = false))
                    if (shown && !back) navController.navigate("home") {
                        popUpTo("home") { inclusive = true }
                    }
                },
                onOpenForum = { thread ->
                    NavArgs.forumThread = thread
                    if (GameController.session == null) {
                        // the turn is sent and the game over: home > forum > thread, so Back leads to the games
                        navController.navigate("forum") { popUpTo("home") }
                    }
                    navController.navigate("forum/thread")
                },
            )
        }
    }
}
