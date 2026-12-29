package org.triplea.mobile.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.triplea.mobile.app.online.Social
import org.triplea.mobile.app.render.ImageCache
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.IconButton
import androidx.compose.runtime.produceState
import games.strategy.engine.data.GameData
import games.strategy.engine.data.GamePlayer
import games.strategy.engine.data.UnitType
import games.strategy.triplea.util.TuvCostsCalculator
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
import org.triplea.mobile.app.online.LobbyLists
import org.triplea.mobile.app.online.OnlineSession
import org.triplea.mobile.protocol.EndOfferDto
import org.triplea.mobile.protocol.GameInfoDto
import org.triplea.mobile.protocol.StandingOrdersDto

/**
 * The server's info on [session]'s game (seats, who waits since when), fetched again after a new step, after a change
 * of the game (in a battle the server may now wait for the defender, with no step in between), when [reload]
 * changes (after a take-over) and every 10 minutes while somebody waits (a take-over entry may come due).
 */
@Composable
internal fun rememberGameInfo(session: OnlineSession, reload: Int = 0): GameInfoDto? {
    val status by GameController.status.collectAsState()
    val dataVersion by GameController.dataVersion.collectAsState()
    var info by remember(session) { mutableStateOf<GameInfoDto?>(null) }
    LaunchedEffect(session, status, dataVersion, reload) {
        // a burst of changes (an AI turn) fetches once; the first fetch at once
        if (info != null) delay(INFO_DEBOUNCE_MS)
        withContext(Dispatchers.IO) { runCatching { session.api.game(session.gameId) } }.onSuccess { info = it }
    }
    // the server pushes the game when an offer to end it changes (#105); fetched, as the pushed info is not this player's view
    LaunchedEffect(session) {
        Social.gameUpdates.collect { update ->
            if (update.game.id == session.gameId) withContext(Dispatchers.IO) { runCatching { session.api.game(session.gameId) } }.onSuccess { info = it }
        }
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

/**
 * The unit types [nations] can lose in [data], each with a nation that has it (for the icon): what they can buy and
 * what they own on the map, without infrastructure, cheapest first.
 */
private fun casualtyTypes(data: GameData, nations: List<String>): List<Pair<UnitType, GamePlayer>> = data.acquireReadLock().use {
    val owners = LinkedHashMap<UnitType, GamePlayer>()
    val players = nations.mapNotNull { data.playerList.getPlayerId(it) }
    players.forEach { player ->
        player.productionFrontier?.rules?.forEach { rule -> rule.results.keySet().filterIsInstance<UnitType>().forEach { owners.putIfAbsent(it, player) } }
    }
    data.map.territories.forEach { territory -> territory.units.forEach { if (it.owner in players) owners.putIfAbsent(it.type, it.owner) } }
    val costs = TuvCostsCalculator()
    owners.entries.filterNot { it.key.unitAttachment.isInfrastructure }
        .sortedBy { (type, owner) -> costs.getCostsForTuv(owner).getInt(type) }
        .map { it.key to it.value }
}

/** The custom casualty order: every unit type of the player's nations, the first dies first; the arrows move a type. */
@Composable
private fun CasualtyOrderList(types: List<Pair<UnitType, GamePlayer>>, order: List<String>, images: ImageCache?, onChange: (List<String>) -> kotlin.Unit) {
    val byName = types.associateBy { it.first.name }
    // the stored order first, then the types it does not name yet (new in the game), as the server does
    val names = order.filter { it in byName } + byName.keys.filterNot { it in order }
    fun move(from: Int, to: Int) = onChange(names.toMutableList().apply { add(to, removeAt(from)) })
    Text("First in the list dies first.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
    names.forEachIndexed { index, name ->
        val (type, owner) = byName.getValue(name)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("${index + 1}.", style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(28.dp))
            UnitIcon(images, type, owner, size = 30)
            Text(displayName(name), modifier = Modifier.weight(1f).padding(horizontal = 8.dp), maxLines = 1)
            IconButton(enabled = index > 0, onClick = { move(index, index - 1) }) { Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "$name dies earlier") }
            IconButton(enabled = index < names.lastIndex, onClick = { move(index, index + 1) }) { Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "$name dies later") }
        }
    }
}

/**
 * The player's standing orders and defender mode in [session]'s game, loaded from and saved to the server. [autoCasualties]:
 * the game's lobby option, which answers the casualty choices out of turn whatever the mode. [nations]: the player's,
 * whose unit types the custom casualty order lists.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StandingOrdersSheet(session: OnlineSession, autoCasualties: Boolean, nations: List<String>, images: ImageCache?, onDismiss: () -> kotlin.Unit) {
    val types by produceState(emptyList<Pair<UnitType, GamePlayer>>(), session, nations) {
        value = withContext(Dispatchers.Default) { runCatching { casualtyTypes(session.gameData, nations) }.getOrDefault(emptyList()) }
    }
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
            OrderRow(
                Icons.Filled.PersonRemove, "Casualties",
                listOf(null to "Default", "cheapest_first" to "Cheapest first", "weakest_first" to "Weakest first", "aircraft_last" to "Aircraft last", "custom" to "My order"),
                o.casualties,
            ) {
                orders = o.copy(casualties = it)
            }
            if (o.casualties == "custom") CasualtyOrderList(types, o.casualtyOrder, images) { orders = o.copy(casualtyOrder = it) }
            if (autoCasualties) {
                Text(
                    "Casualties are picked automatically in this game, by your casualty order (cheapest first if none).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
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
                                // "My order" untouched: the list as shown (cheapest first) is the order
                                val custom = o.casualties == "custom" && o.casualtyOrder.isEmpty()
                                session.api.setOrders(session.gameId, if (custom) o.copy(casualtyOrder = types.map { it.first.name }) else o)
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

/** What accepting an offer to end the game does, for the dialogs of the player who offers and of those who are asked. */
internal fun endOfferEffect(draw: Boolean): String =
    if (draw) "The game ends without a winner and counts as a draw" else "The game ends without a result"

/**
 * Offers the other players to end the game: as a [draw], or cancelled without a result. They can answer for three days,
 * also when it is not their turn. [alone]: no other player is left in the game, so the server ends it at once.
 * [onDone] gets the game as the server has it afterwards.
 */
@Composable
internal fun OfferEndDialog(session: OnlineSession, draw: Boolean, alone: Boolean, onDismiss: () -> kotlin.Unit, onDone: (GameInfoDto) -> kotlin.Unit) {
    EndOfferDialog(
        title = when {
            !draw -> "Cancel the game?"
            alone -> "End the game as a draw?"
            else -> "Offer a draw?"
        },
        subtitle = endOfferEffect(draw) + if (alone) {
            " now: no other player is left in it. This cannot be undone."
        } else {
            " once every other player has accepted. They have three days to answer; the game goes on meanwhile."
        },
        yes = when {
            alone -> "End game"
            draw -> "Offer draw"
            else -> "Ask to cancel"
        },
        no = "Back",
        onDismiss = onDismiss,
        onDone = onDone,
    ) { accept -> if (accept) session.api.offerEnd(session.gameId, draw) else null }
}

/** What the players of a game agree on with a request for edit mode (#118), for the same two dialogs. */
private const val EDIT_OFFER_EFFECT = "In edit mode a player changes units, owners, resources and more by hand on their own move. The game allows it from then on"

/**
 * Asks the other players to allow edit mode in the game for good; they answer like an offer to end it ([OfferEndDialog]).
 * [alone]: no other player is left to ask, so the server allows it at once (not in a rated game: its refusal shows).
 */
@Composable
internal fun OfferEditDialog(session: OnlineSession, alone: Boolean, onDismiss: () -> kotlin.Unit, onDone: (GameInfoDto) -> kotlin.Unit) {
    EndOfferDialog(
        title = if (alone) "Allow edit mode?" else "Ask for edit mode?",
        subtitle = EDIT_OFFER_EFFECT + if (alone) {
            ": no other player is left to ask."
        } else {
            " once every other player has accepted. They have three days to answer; the game goes on meanwhile."
        },
        yes = if (alone) "Allow" else "Ask",
        no = "Back",
        onDismiss = onDismiss,
        onDone = onDone,
    ) { accept -> if (accept) session.api.offerEdit(session.gameId) else null }
}

/** Another player's [offer] to end the game or to allow edit mode: accept or decline; closing it leaves the offer open ([onDismiss]). */
@Composable
internal fun AnswerEndOfferDialog(session: OnlineSession, offer: EndOfferDto, me: String, onDismiss: () -> kotlin.Unit, onDone: (GameInfoDto) -> kotlin.Unit) {
    EndOfferDialog(
        title = LobbyLists.endOfferText(offer, me),
        subtitle = (if (offer.edit) EDIT_OFFER_EFFECT else endOfferEffect(offer.draw)) + " once every other player has accepted." +
            if (me in offer.accepted) " You have accepted." else "",
        yes = "Accept",
        no = "Decline",
        onDismiss = onDismiss,
        onDone = onDone,
    ) { accept -> session.api.answerEndOffer(session.gameId, accept, offer.edit) }
}

/** The dialogs above: [send] runs off the main thread with the button's answer; null closes without a call, an error is shown. */
@Composable
private fun EndOfferDialog(
    title: String,
    subtitle: String,
    yes: String,
    no: String,
    onDismiss: () -> kotlin.Unit,
    onDone: (GameInfoDto) -> kotlin.Unit,
    send: (Boolean) -> GameInfoDto?,
) {
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun answer(accept: Boolean) {
        busy = true
        scope.launch {
            withContext(Dispatchers.IO) { runCatching { send(accept) } }
                .onSuccess { if (it == null) onDismiss() else onDone(it) }.onFailure { error = it.message ?: it.javaClass.simpleName }
            busy = false
        }
    }
    AppDialog(
        title = title,
        subtitle = subtitle,
        onDismiss = onDismiss,
        buttons = {
            TextButton(enabled = !busy, onClick = { answer(false) }) { Text(no) }
            Button(enabled = !busy, onClick = { answer(true) }) { Text(yes) }
        },
    ) {
        // in the text, not the status line beside the buttons: the server's reasons are longer than its two lines
        error?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error) }
    }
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

/**
 * Runs [onOpenGame] for a [session] that just started. If the screen of this scope was left meanwhile, the game is closed
 * again: nobody would see it, but the server would count the player as online in it. Any thread.
 */
internal fun CoroutineScope.showOnline(session: OnlineSession, onOpenGame: () -> kotlin.Unit) {
    launch { onOpenGame() }.invokeOnCompletion { left ->
        if (left != null && GameController.session === session) GameController.quit()
    }
}

/** " · mino" / " · AI" for the player of [nation] in an online game; empty when the seat is open or unknown. */
internal fun playerSuffix(info: GameInfoDto?, nation: String): String {
    val seat = info?.seats?.firstOrNull { it.nation == nation } ?: return ""
    return when {
        seat.username != null -> " · ${seat.username}"
        seat.kind != "OPEN" -> " · AI"
        else -> ""
    }
}

internal fun waitingText(since: Long, now: Long): String {
    val min = ((now - since) / 60_000).coerceAtLeast(0)
    return when {
        min < 60 -> "${min}m"
        min < 48 * 60 -> "${min / 60}h"
        else -> "${min / 1440}d"
    }
}

/** Every nation of an online game with its player; the nation to move [current] is highlighted. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlayersSheet(info: GameInfoDto, current: String, images: ImageCache?, onDismiss: () -> kotlin.Unit) {
    val presence by Social.presence.collectAsState()
    val now = System.currentTimeMillis()
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 32.dp)) {
            Text("Players", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 8.dp))
            info.seats.forEach { seat ->
                val human = seat.kind == "HUMAN" && !seat.resigned && seat.username != null
                val wait = seat.username?.let { info.waitingSince[it] }
                val detail = listOfNotNull(
                    seat.username ?: if (seat.kind == "OPEN") "open" else "AI",
                    "resigned".takeIf { seat.resigned },
                    wait?.let { "waiting ${waitingText(it, now)}" },
                ).joinToString(" · ")
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 2.dp)
                        .then(if (seat.nation == current) Modifier.background(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.shapes.small) else Modifier)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NationFlag(images, seat.nation, 24.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(displayName(seat.nation), modifier = Modifier.weight(1f), maxLines = 1)
                    // the dot only where Social knows: friends
                    presence[seat.username]?.takeIf { human }?.let { online ->
                        Box(Modifier.size(8.dp).background(if (online) Color(0xFF2E9E4F) else Color.Gray, CircleShape).semantics { contentDescription = if (online) "online" else "offline" })
                        Spacer(Modifier.width(6.dp))
                    }
                    seat.username?.takeIf { human }?.let {
                        UserIcon(it, null, 20.dp)
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(detail, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                }
            }
        }
    }
}
