package org.triplea.mobile.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.triplea.mobile.app.game.GameController
import org.triplea.mobile.app.online.OnlineSession
import org.triplea.mobile.protocol.GameInfoDto
import org.triplea.mobile.protocol.StandingOrdersDto

/**
 * The server's info on [session]'s game (seats, who waits since when), fetched again after a new step, when [reload]
 * changes (after a take-over) and every 10 minutes while somebody waits (a take-over entry may come due).
 */
@Composable
internal fun rememberGameInfo(session: OnlineSession, reload: Int = 0): GameInfoDto? {
    val status by GameController.status.collectAsState()
    var info by remember(session) { mutableStateOf<GameInfoDto?>(null) }
    LaunchedEffect(session, status, reload) {
        // a burst of changes (an AI turn) fetches once; the first fetch at once
        if (info != null) delay(INFO_DEBOUNCE_MS)
        withContext(Dispatchers.IO) { runCatching { session.api.game(session.gameId) } }.onSuccess { info = it }
    }
    val someoneWaits = info?.waitingSince?.isNotEmpty() == true
    LaunchedEffect(session, someoneWaits) {
        while (someoneWaits) {
            delay(INFO_REFRESH_MS)
            withContext(Dispatchers.IO) { runCatching { session.api.game(session.gameId) } }.onSuccess { info = it }
        }
    }
    return info
}

private const val INFO_DEBOUNCE_MS = 3_000L
private const val INFO_REFRESH_MS = 10 * 60_000L

/** A teammate's question may be answered by a team mate from this long on (the server checks it too). */
internal const val TAKE_OVER_AFTER_MS = 72 * 3_600_000L

/** One standing order: a chip per value; null is the engine's default answer. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OrderRow(icon: ImageVector, title: String, options: List<Pair<String?, String>>, value: String?, onChange: (String?) -> kotlin.Unit) {
    Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(title, style = MaterialTheme.typography.titleSmall)
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { (option, label) -> FilterChip(selected = value == option, onClick = { onChange(option) }, label = { Text(label) }) }
    }
}

/** The player's standing orders and defender mode in [session]'s game, loaded from and saved to the server. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StandingOrdersSheet(session: OnlineSession, onDismiss: () -> kotlin.Unit) {
    var orders by remember { mutableStateOf<StandingOrdersDto?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(session) {
        withContext(Dispatchers.IO) { runCatching { session.api.orders(session.gameId) } }
            .onSuccess { orders = it }.onFailure { error = it.message ?: it.javaClass.simpleName }
    }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        // the game runs fullscreen: a fixed bottom margin clears the gesture handle, as for the chat
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 32.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Standing orders", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                InfoButton("Standing orders", "How the server answers for you when you are not asked: outside your turn.")
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp)) }
            val o = orders
            if (o == null) {
                if (error == null) CircularProgressIndicator(Modifier.padding(16.dp).align(Alignment.CenterHorizontally))
                return@Column
            }
            OrderRow(Icons.Filled.Shield, "Defending", listOf("live" to "Always ask me", "hybrid" to "Ask me when online", "standing" to "Use my orders"), o.defenderMode) {
                orders = o.copy(defenderMode = it ?: "hybrid")
            }
            OrderRow(Icons.Filled.PersonRemove, "Casualties", listOf(null to "Default", "cheapest_first" to "Cheapest first", "aircraft_last" to "Aircraft last"), o.casualties) {
                orders = o.copy(casualties = it)
            }
            OrderRow(Icons.Filled.FlightTakeoff, "Scramble", listOf(null to "Default", "never" to "Never"), o.scramble) { orders = o.copy(scramble = it) }
            OrderRow(Icons.AutoMirrored.Filled.DirectionsRun, "Retreat", listOf(null to "Default", "never" to "Never"), o.retreat) { orders = o.copy(retreat = it) }
            OrderRow(Icons.Filled.Handshake, "Political offers", listOf(null to "Default", "decline" to "Decline", "ask" to "Always ask me"), o.offers) { orders = o.copy(offers = it) }
            Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Button(enabled = !busy, onClick = {
                    busy = true
                    error = null
                    scope.launch {
                        withContext(Dispatchers.IO) {
                            runCatching {
                                session.api.setOrders(session.gameId, o)
                                session.api.setDefenderMode(session.gameId, o.defenderMode)
                            }
                        }.onSuccess { onDismiss() }.onFailure { error = it.message ?: it.javaClass.simpleName }
                        busy = false
                    }
                }) { Text("Save") }
            }
        }
    }
}

/**
 * Gives up the game for good: the AI plays [me]'s nations, the server ends the game once only one team has players
 * left ([onResigned] then leaves the game screen). The consequence stays on screen: it cannot be undone.
 */
@Composable
internal fun ResignDialog(session: OnlineSession, info: GameInfoDto?, me: String, onDismiss: () -> kotlin.Unit, onResigned: () -> kotlin.Unit) {
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val seats = info?.seats.orEmpty()
    val myTeams = seats.filter { it.username == me }.mapNotNull { it.team }.toSet()
    // a teammate who still plays keeps the team in the game
    val teammateLeft = seats.any { it.username != null && it.username != me && !it.resigned && it.team != null && it.team in myTeams }
    val consequence = when {
        info?.vsAi == true -> if (teammateLeft) "The AI plays your nations; your teammates play on." else "The game ends. It counts as left in your stats against the AI."
        teammateLeft -> "The AI plays your nations; your teammates play on."
        else -> "Your team loses: the other side wins. It counts as resigned."
    }
    AppDialog(
        title = "Give up?",
        subtitle = "$consequence This cannot be undone.",
        onDismiss = onDismiss,
        status = error,
        statusColor = MaterialTheme.colorScheme.error,
        buttons = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
            Button(
                enabled = !busy,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError),
                onClick = {
                    busy = true
                    scope.launch {
                        withContext(Dispatchers.IO) { runCatching { session.api.resign(session.gameId) } }
                            .onSuccess { onResigned() }.onFailure { error = it.message ?: it.javaClass.simpleName }
                        busy = false
                    }
                },
            ) { Text("Give up") }
        },
    ) {}
}

/** A teammate who has not answered for 72 hours: all of [name]'s seats move to me and [name] counts as resigned (the server's rule; errors are shown). */
@Composable
internal fun TakeOverDialog(session: OnlineSession, name: String, onDismiss: () -> kotlin.Unit, onDone: () -> kotlin.Unit) {
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    AppDialog(
        title = "Take over $name?",
        subtitle = "$name has not answered for 72 hours. All of $name's nations become yours and $name counts as resigned. This cannot be undone.",
        onDismiss = onDismiss,
        status = error,
        statusColor = MaterialTheme.colorScheme.error,
        buttons = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
            Button(enabled = !busy, onClick = {
                busy = true
                scope.launch {
                    withContext(Dispatchers.IO) { runCatching { session.api.takeOver(session.gameId, name) } }
                        .onSuccess { onDone(); onDismiss() }.onFailure { error = it.message ?: it.javaClass.simpleName }
                    busy = false
                }
            }) { Text("Take over") }
        },
    ) {}
}

/**
 * The online screens' server call: [call] on IO while [busy] is set, then [done] with its result on Main, a failure
 * as [setError]'s text (null clears it at the start), and [after] either way. A tap while one runs does nothing
 * (a double tap lands before recomposition disables the button).
 */
internal fun <T> CoroutineScope.runBusy(
    busy: MutableState<Boolean>,
    setError: (String?) -> kotlin.Unit,
    call: () -> T,
    after: () -> kotlin.Unit = {},
    done: (T) -> kotlin.Unit,
) {
    if (busy.value) return
    busy.value = true
    setError(null)
    launch {
        withContext(Dispatchers.IO) { runCatching(call) }
            .onSuccess(done)
            .onFailure { setError(it.message ?: it.javaClass.simpleName) }
        busy.value = false
        after()
    }
}
