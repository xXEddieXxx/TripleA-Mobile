package org.triplea.mobile.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.activity.compose.BackHandler
import androidx.compose.ui.zIndex
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.produceState
import android.graphics.BitmapFactory
import java.nio.file.Path
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import games.strategy.engine.data.GamePlayer
import games.strategy.engine.data.ProductionRule
import games.strategy.engine.data.Resource
import games.strategy.engine.data.Territory
import games.strategy.engine.data.Unit
import games.strategy.engine.data.UnitType
import games.strategy.triplea.Constants
import games.strategy.triplea.attachments.AbstractUserActionAttachment
import games.strategy.triplea.attachments.UnitAttachment
import games.strategy.triplea.util.TuvUtils
import games.strategy.triplea.ui.PoliticsText
import games.strategy.triplea.ui.UserActionText
import org.triplea.mobile.app.game.GameController
import org.triplea.mobile.app.game.GameSession
import org.triplea.mobile.app.game.MadeMove
import org.triplea.mobile.app.game.PoliticsRequest
import org.triplea.mobile.app.game.UserActionRequest
import org.triplea.mobile.app.game.amountsText
import games.strategy.triplea.delegate.Matches
import games.strategy.triplea.delegate.battle.IBattle
import games.strategy.triplea.delegate.data.CasualtyDetails
import games.strategy.triplea.delegate.data.FightBattleDetails
import java.util.Optional
import java.util.Properties
import org.triplea.java.collections.IntegerMap
import org.triplea.mobile.UnitImageNames
import org.triplea.mobile.app.game.BattleRequest
import org.triplea.mobile.app.game.CasualtyRequest
import org.triplea.mobile.app.game.ConfirmRequest
import org.triplea.mobile.app.game.PurchaseRequest
import org.triplea.mobile.app.game.RetreatRequest
import org.triplea.mobile.app.game.SelectTerritoryRequest
import org.triplea.mobile.app.render.ImageCache

/** Specification of a unit chooser dialog: which units, how many at most, what to do with them. */
class UnitPickerSpec(
    val title: String,
    val message: String,
    val units: List<Unit>,
    /** The most units that count towards the limit; see [countsTowardMax]. */
    val max: Int,
    val initialSelection: Map<UnitGroupKey, Int> = emptyMap(),
    val onConfirm: (List<Unit>) -> kotlin.Unit,
    val onCancel: () -> kotlin.Unit,
    /** Which units use up the limit; constructions (factories) are placed outside of it. */
    val countsTowardMax: (Unit) -> Boolean = { true },
    /**
     * Movement left per unit ("3"), read by the caller under the engine lock: one row per amount, like
     * the desktop move chooser, so the planes that reach are picked. Units not in the map get no split.
     */
    val movesLeft: Map<Unit, String> = emptyMap(),
)

data class UnitGroupKey(val type: String, val owner: String, val damaged: Boolean, val cargo: String = "", val movesLeft: String = "") {
    /** "Transport · 2 infantry", "Battleship (damaged)", "Fighter · 3 moves left". */
    fun title(): String = type + (if (damaged) " (damaged)" else "") + (if (cargo.isNotBlank()) "  ·  $cargo" else "") +
        (if (movesLeft.isNotBlank()) "  ·  $movesLeft ${if (movesLeft == "1") "move" else "moves"} left" else "")
}

/**
 * The group a unit is shown in: type, owner, damage, and for sea transports what they carry, so
 * loaded and empty transports can be told apart when choosing units; [movesLeft] also splits by
 * movement left (see [UnitPickerSpec.movesLeft]).
 */
internal fun unitGroupKey(unit: Unit, movesLeft: String = ""): UnitGroupKey {
    val cargo = runCatching {
        if (Matches.unitIsSeaTransport().test(unit)) {
            val carried = unit.transporting
            if (carried.isEmpty()) "empty" else carried.groupBy { it.type.name }.entries.joinToString(", ") { "${it.value.size} ${it.key}" }
        } else ""
    }.getOrDefault("")
    return UnitGroupKey(
        unit.type.name,
        unit.owner.name,
        Matches.unitHasTakenSomeBombingUnitDamage().test(unit) || unit.hits > 0,
        cargo,
        movesLeft,
    )
}

private fun groupKey(unit: Unit) = unitGroupKey(unit)

@Composable
fun UnitIcon(images: ImageCache?, type: UnitType, owner: GamePlayer, size: Int = 32) {
    val bitmap = remember(images, type, owner) {
        images?.getNow(
            "units/${owner.name}/${type.name}.png",
            UnitImageNames.candidatePaths(type, owner, false, false),
        )
    }
    if (bitmap != null) {
        Image(bitmap.asImageBitmap(), contentDescription = type.name, modifier = Modifier.size(size.dp))
    } else {
        Spacer(Modifier.size(size.dp))
    }
}

@Composable
fun UnitPickerDialog(spec: UnitPickerSpec, images: ImageCache?) {
    val groups = remember(spec) { spec.units.groupBy { unitGroupKey(it, spec.movesLeft[it].orEmpty()) } }
    val counts = remember(spec) {
        mutableStateMapOf<UnitGroupKey, Int>().also { map ->
            groups.keys.forEach { key -> map[key] = spec.initialSelection[key] ?: 0 }
        }
    }
    // groups whose units use up the limit (everything except constructions)
    val limited = remember(spec) { groups.mapValues { (_, units) -> spec.countsTowardMax(units.first()) } }
    val total = counts.entries.sumOf { (key, n) -> if (limited[key] == true) n else 0 }
    val totalAll = counts.values.sum()
    // "All" when nothing limits the choice (moving), "Max" when a production limit applies (placing)
    val unlimited = spec.max >= groups.entries.sumOf { (key, units) -> if (limited[key] == true) units.size else 0 }

    fun selectMax() {
        var room = spec.max
        groups.forEach { (key, units) ->
            if (limited[key] == true) {
                val take = minOf(units.size, room)
                counts[key] = take
                room -= take
            } else {
                counts[key] = units.size
            }
        }
    }

    AppDialog(
        title = spec.title,
        subtitle = spec.message.takeIf { it.isNotBlank() },
        onDismiss = spec.onCancel,
        mapPeek = true, // its X answers "none", so looking at the map needs its own button
        status = if (unlimited) "$total selected" else "$total of ${spec.max} selected",
        statusColor = if (total > 0) MaterialTheme.colorScheme.primary else null,
        buttons = {
            ConfirmButton(enabled = totalAll > 0) {
                val selected = ArrayList<Unit>()
                groups.forEach { (key, units) -> selected += units.take(counts[key] ?: 0) }
                spec.onConfirm(selected)
            }
        },
    ) {
        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = { groups.keys.forEach { counts[it] = 0 } }, enabled = totalAll > 0) { Text("None") }
            TextButton(onClick = { selectMax() }) { Text(if (unlimited) "All" else "Max") }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(groups.entries.toList()) { (key, units) ->
                val sample = units.first()
                val current = counts[key] ?: 0
                val allowed = if (limited[key] == true) minOf(units.size, current + (spec.max - total)) else units.size
                CountRow(
                    title = key.title(),
                    subtitle = "${units.size} available" + if (limited[key] == false) " · does not count" else "",
                    value = current,
                    max = allowed,
                    onChange = { counts[key] = it.coerceIn(0, units.size) },
                    leading = { UnitIcon(images, sample.type, sample.owner, size = 30) },
                )
            }
        }
    }
}

@Composable
fun ConfirmDialog(request: ConfirmRequest) {
    AppDialog(
        title = request.title,
        // a yes/no question gets an explicit X (no) next to the check instead of the close X
        onDismiss = if (request.okOnly) ({ request.complete(true) }) else null,
        mapPeek = true, // a warning (aircraft that cannot land): where they stand is on the map
        buttons = {
            if (!request.okOnly) {
                IconButton(onClick = { request.complete(false) }) { Icon(Icons.Filled.Close, contentDescription = "no") }
            }
            ConfirmButton { request.complete(true) }
        },
    ) {
        Text(request.question, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.verticalScroll(rememberScrollState()))
    }
}

/** Asked before another game replaces the running one ([GameController.localGameRunning]); null [onLeave]: nothing to ask. */
@Composable
internal fun LeaveRunningGameDialog(onLeave: (() -> kotlin.Unit)?, onDismiss: () -> kotlin.Unit) {
    if (onLeave == null) return
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Leave your running game?") },
        text = { Text("This game takes its place. What you did there since the last save is lost.") },
        confirmButton = { TextButton(onClick = { onDismiss(); onLeave() }) { Text("Leave") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Stay") } },
    )
}

/**
 * The purchase screen: a full screen list of everything the player can build, grouped by land,
 * air and sea, with the remaining budget always visible. Rows expand to show the unit's abilities.
 */
@Composable
fun PurchaseDialog(
    request: PurchaseRequest,
    images: ImageCache?,
    capacity: Int? = null,
    /** The chosen amounts; owned by the caller so they survive hiding the screen. */
    counts: SnapshotStateMap<ProductionRule, Int> = remember(request) { mutableStateMapOf() },
    /** Hides the screen to look at the map; the phase stays open. */
    onShowMap: (() -> kotlin.Unit)? = null,
) {
    val player = request.player
    val frontier = player.productionFrontier
    val rules = remember(request) { frontier?.rules?.toList() ?: emptyList() }
    val resources = remember(request) { rules.flatMap { it.costs.keySet() }.distinct() }
    // a bid spends the "<nation> bid" game option, not the nation's PUs (as BidPurchaseDelegate.canAfford)
    val available = remember(request) {
        resources.associateWith {
            if (request.bid) (if (it.name == Constants.PUS) player.data.properties.get("${player.name} bid", 0) else 0)
            else player.resources.getQuantity(it)
        }
    }
    val spent: Map<Resource, Int> = resources.associateWith { resource ->
        rules.sumOf { rule -> (counts[rule] ?: 0) * rule.costs.getInt(resource) }
    }
    val affordable = resources.all { (spent[it] ?: 0) <= (available[it] ?: 0) }
    var warnings by remember(request) { mutableStateOf<List<String>?>(null) }
    var showHint by rememberSaveable { mutableStateOf(false) }
    var tab by rememberSaveable(request) { mutableIntStateOf(0) }
    val tooltips = remember { GameController.session?.let(::mapTooltips) ?: Properties() }
    val expanded = remember(request) { mutableStateMapOf<ProductionRule, Boolean>() }

    fun unitTypeOf(rule: ProductionRule): UnitType? {
        val resultName = rule.results.keySet().firstOrNull()?.name ?: return null
        return player.data.unitTypeList.getUnitType(resultName).orElse(null)
    }

    fun unitsIn(rule: ProductionRule): Int = rule.results.keySet().filterIsInstance<UnitType>().sumOf { rule.results.getInt(it) }

    val sections = remember(rules) {
        val grouped = rules.groupBy { unitKind(unitTypeOf(it)) }
        UNIT_KINDS.mapNotNull { name -> grouped[name]?.let { name to it } }
    }

    fun finish() {
        val map = IntegerMap<ProductionRule>()
        counts.forEach { (rule, n) -> if (n > 0) map.put(rule, n) }
        request.complete(Optional.of(map))
    }

    /** Collects what the desktop client would warn about before the purchase is final. */
    fun checkAndFinish() {
        val unitsBought = rules.sumOf { rule ->
            val construction = runCatching { unitTypeOf(rule)?.unitAttachment?.isConstruction }.getOrNull() ?: false
            if (construction) 0 else (counts[rule] ?: 0) * unitsIn(rule)
        }
        val problems = ArrayList<String>()
        if (counts.values.sum() == 0) problems += "Nothing bought."
        val remaining = resources.associateWith { (available[it] ?: 0) - (spent[it] ?: 0) }
        val couldBuyMore = rules.any { rule ->
            rule.costs.keySet().isNotEmpty() && resources.all { (remaining[it] ?: 0) >= rule.costs.getInt(it) }
        }
        if (couldBuyMore && remaining.values.any { it > 0 }) {
            problems += "Unspent: " + remaining.filterValues { it > 0 }.entries.joinToString(", ") { "${it.value} ${it.key.name}" }
        }
        if (!request.bid && capacity != null && unitsBought > capacity) {
            problems += "$unitsBought units bought, factories place $capacity."
        }
        if (problems.isEmpty()) finish() else warnings = problems
    }

    warnings?.let { problems ->
        AppDialog(
            title = "Finish purchase?",
            onDismiss = { warnings = null },
            buttons = { ConfirmButton { warnings = null; finish() } },
        ) {
            problems.forEach { Text(it, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(vertical = 2.dp)) }
        }
    }

    val totalUnits = rules.sumOf { (counts[it] ?: 0) * unitsIn(it) }
    // a page over the game rather than a dialog window: it covers the whole screen in every
    // orientation, and the back gesture only puts it away to look at the map
    BackHandler { onShowMap?.invoke() }
    run {
        Surface(Modifier.fillMaxSize().zIndex(10f)) {
            Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                // header: title and the budget
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onShowMap != null) {
                        IconButton(onClick = onShowMap, modifier = Modifier.padding(end = 4.dp)) {
                            Icon(Icons.Filled.Map, contentDescription = "show map")
                        }
                    }
                    Text(
                        if (request.bid) "Bid: ${player.name}" else player.name,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    // what is left of what: "12 / 20 PUs"
                    Column(horizontalAlignment = Alignment.End) {
                        resources.forEach { resource ->
                            val left = (available[resource] ?: 0) - (spent[resource] ?: 0)
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    "$left",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = if (left < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    " / ${available[resource] ?: 0} ${resource.name}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 4.dp),
                                )
                            }
                        }
                    }
                    TextButton(onClick = { showHint = !showHint }, contentPadding = PaddingValues(horizontal = 10.dp)) {
                        Text(
                            "?",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (showHint) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (showHint) {
                    InfoNote(
                        buildString {
                            if (capacity != null && !request.bid) append("Your factories can place $capacity unit(s) this turn; what you buy beyond that is lost. ")
                            append("Att and Def: a die at or below the number is a hit. Move: territories per turn. ")
                            append("Tap ? on a unit for its abilities.")
                        },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }
                // one tab per group: land, air, sea, other; a count of what is chosen in each
                if (sections.size > 1) {
                    if (tab >= sections.size) tab = 0
                    PrimaryTabRow(selectedTabIndex = tab) {
                        sections.forEachIndexed { index, (name, sectionRules) ->
                            val chosen = sectionRules.sumOf { (counts[it] ?: 0) * unitsIn(it) }
                            Tab(
                                selected = tab == index,
                                onClick = { tab = index },
                                text = { Text(if (chosen > 0) "$name ($chosen)" else name, style = MaterialTheme.typography.labelLarge, maxLines = 1) },
                            )
                        }
                    }
                } else {
                    HorizontalDivider()
                }

                val shown = sections.getOrNull(tab.coerceIn(0, (sections.size - 1).coerceAtLeast(0)))?.second.orEmpty()
                LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                    run {
                        val sectionRules = shown
                        items(sectionRules, key = { it.name }) { rule ->
                            val unitType = unitTypeOf(rule)
                            val current = counts[rule] ?: 0
                            val extra = resources.filter { rule.costs.getInt(it) > 0 }.minOfOrNull { resource ->
                                ((available[resource] ?: 0) - (spent[resource] ?: 0)) / rule.costs.getInt(resource)
                            } ?: 99
                            PurchaseRow(
                                rule = rule,
                                unitType = unitType,
                                player = player,
                                tooltips = tooltips,
                                images = images,
                                count = current,
                                max = current + extra.coerceAtLeast(0),
                                expanded = expanded[rule] == true,
                                onToggle = { expanded[rule] = !(expanded[rule] ?: false) },
                                onCount = { counts[rule] = it.coerceAtLeast(0) },
                            )
                        }
                    }
                }

                // footer: summary and the two ways out
                HorizontalDivider()
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        if (totalUnits == 0) "Nothing chosen"
                        else "$totalUnits units " + resources.filter { (spent[it] ?: 0) > 0 }.joinToString(", ") { "${spent[it]} ${it.name}" },
                        style = MaterialTheme.typography.titleSmall,
                        color = if (affordable) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { counts.clear(); checkAndFinish() }) { Text("Buy nothing") }
                    Spacer(Modifier.width(4.dp))
                    ConfirmButton(enabled = affordable) { checkAndFinish() }
                }
            }
        }
    }
}

/** One purchasable unit: icon, name, a clear stat strip, the stepper, and expandable abilities. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PurchaseRow(
    rule: ProductionRule,
    unitType: UnitType?,
    player: GamePlayer,
    tooltips: Properties,
    images: ImageCache?,
    count: Int,
    max: Int,
    expanded: Boolean,
    onToggle: () -> kotlin.Unit,
    onCount: (Int) -> kotlin.Unit,
) {
    val name = rule.results.keySet().firstOrNull()?.name ?: rule.name
    val ua = unitType?.unitAttachment
    val produced = rule.results.keySet().filterIsInstance<UnitType>().sumOf { rule.results.getInt(it) }
    val info = remember(unitType, player) {
        if (ua == null) emptyList()
        else runCatching { parseUnitInfo(ua.toStringShortAndOnlyImportantDifferences(player)) }.getOrDefault(emptyList())
    }
    val mapText = remember(unitType, player) { unitType?.let { mapUnitText(tooltips, it, player) } }
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (count > 0) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        ),
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    if (unitType != null) UnitIcon(images, unitType, player, size = 44) else Spacer(Modifier.size(44.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            if (produced > 1) "$name ×$produced" else name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        // wraps instead of running off the card when a unit has many values (HP, multi-resource cost)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(top = 4.dp)) {
                            if (ua != null) UnitStatCells(ua, player)
                            StatCell("Cost", rule.costs.keySet().joinToString(" ") { "${rule.costs.getInt(it)}" } + if (rule.costs.keySet().size == 1) "" else " (${rule.costs.keySet().joinToString("/") { it.name }})")
                        }
                    }
                }
                if (info.isNotEmpty() || mapText != null) HelpToggle(expanded, onToggle)
                Stepper(count, max, onCount)
            }
            if (expanded) {
                DetailsBox(onClose = onToggle, modifier = Modifier.padding(top = 8.dp)) { UnitDetails(info, mapText) }
            }
        }
    }
}

/** The small "?" that opens a row's details; 48dp, the minimum touch target, and named for TalkBack. */
@Composable
private fun HelpToggle(expanded: Boolean, onToggle: () -> kotlin.Unit) {
    TextButton(
        onClick = onToggle,
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier.size(48.dp).semantics { contentDescription = if (expanded) "Hide details" else "Show details" },
    ) {
        Text(
            "?",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = if (expanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

/** A map name (nation, technology) as players read it: "UK_Pacific" -> "UK Pacific". */
internal fun displayName(name: String) = name.replace('_', ' ')

/**
 * The nation tab row under a page's own tabs (game info: units, tech, diplomacy): secondary tabs,
 * so the two rows read as two levels.
 */
@Composable
internal fun NationTabs(nations: List<String>, selected: Int, onSelect: (Int) -> kotlin.Unit) {
    SecondaryScrollableTabRow(selectedTabIndex = selected, edgePadding = 8.dp) {
        nations.forEachIndexed { index, nation ->
            Tab(selected = index == selected, onClick = { onSelect(index) }, text = { Text(displayName(nation), maxLines = 1) })
        }
    }
}

/** The details a "?" or a tap opens under a row, framed so they stand out from the card or dialog behind. */
@Composable
private fun DetailsBox(onClose: () -> kotlin.Unit, modifier: Modifier = Modifier, content: @Composable () -> kotlin.Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth().clickable(onClick = onClose),
    ) {
        Box(Modifier.padding(10.dp)) { content() }
    }
}

@Composable
private fun StatCell(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleSmall)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Attack, defense, movement and hit points of a unit type for [player]. */
@Composable
private fun UnitStatCells(ua: UnitAttachment, player: GamePlayer) {
    val attackRolls = ua.getAttackRolls(player)
    val defenseRolls = ua.getDefenseRolls(player)
    StatCell("Att", (if (attackRolls > 1) "${attackRolls}×" else "") + ua.getAttack(player))
    StatCell("Def", (if (defenseRolls > 1) "${defenseRolls}×" else "") + ua.getDefense(player))
    StatCell("Move", ua.getMovement(player).toString())
    if (ua.hitPoints > 1) StatCell("HP", ua.hitPoints.toString())
}

/** The unit groups of the purchase dialog and the unit overview, in display order. */
internal val UNIT_KINDS = listOf("Land", "Air", "Sea", "Other")

internal fun unitKind(type: UnitType?): String {
    val ua = type?.unitAttachment
    return when {
        ua == null -> "Other"
        ua.isAir -> "Air"
        ua.isSea -> "Sea"
        else -> "Land"
    }
}

/** A unit type in the unit overview, with its cost per unit ("3 PUs") when the map gives one. */
class UnitStatsEntry(val type: UnitType, val cost: String?, val mapText: MapUnitText?)

/** A unit's own text from the map's tooltips.properties, HTML stripped: [replace] stands in for the rules text on desktop, [append] follows it. */
class MapUnitText(val replace: String?, val append: String?)

internal fun mapTooltips(session: GameSession): Properties =
    runCatching { session.resourceLoader.loadPropertyFile("tooltips.properties") }.getOrDefault(Properties())

/** The keys desktop TooltipProperties reads: "tooltip.unit.<type>.<nation>" before "tooltip.unit.<type>", each also with ".append". */
internal fun mapUnitText(tooltips: Properties, type: UnitType, player: GamePlayer): MapUnitText? {
    fun lookup(suffix: String) = listOf("tooltip.unit.${type.name}.${player.name}$suffix", "tooltip.unit.${type.name}$suffix")
        .firstNotNullOfOrNull { key -> tooltips.getProperty(key)?.let(::mapHtmlToText)?.takeIf { it.isNotEmpty() } }
    val replace = lookup("")
    val append = lookup(".append")
    return if (replace == null && append == null) null else MapUnitText(replace, append)
}

/**
 * Map tooltips are Swing HTML: list items become bullet lines with a blank line after the list,
 * a bare "&nbsp" (Swing accepts it without the semicolon) a space, and the tab runs some maps align with collapse.
 */
private fun mapHtmlToText(html: String): String =
    GameController.stripHtml(
        html.replace(Regex("(?i)&nbsp;?"), " ")
            .replace(Regex("(?i)<li[^>]*>"), "<br>• ")
            .replace(Regex("(?i)</(ul|ol)>"), "<br><br>")
            .replace(Regex("(?i)<(ul|ol)[^>]*>"), "")
            .replace(Regex("(?i)</?(div|tr)[^>]*>"), "<br>"),
    )
        .lines().joinToString("\n") { it.replace(Regex("""[ \t]+"""), " ").trim() }
        .replace(Regex("\n{3,}"), "\n\n").trim()

/**
 * The unit types of every nation like the desktop "Unit Help": what it can build plus what it owns
 * on the map; nations without units are left out.
 */
fun unitStatsByPlayer(session: GameSession): Map<GamePlayer, List<UnitStatsEntry>> {
    val data = session.gameData
    val tooltips = mapTooltips(session)
    data.acquireReadLock().use {
        val costs = runCatching { TuvUtils.getResourceCostsForTuv(data, true) }.getOrDefault(emptyMap())
        return (data.playerList.players + data.playerList.nullPlayer).associateWith { player ->
            val types = HashSet<UnitType>()
            player.productionFrontier?.rules?.forEach { rule -> types += rule.results.keySet().filterIsInstance<UnitType>() }
            data.map.territories.forEach { t -> t.unitCollection.filter { it.owner == player }.mapTo(types) { it.type } }
            types.filter { session.mapData.shouldDrawUnit(it.name) }
                .sortedBy { it.name }
                .map { type ->
                    UnitStatsEntry(type, costs[player]?.get(type)?.let { runCatching { it.toString() }.getOrNull() }, mapUnitText(tooltips, type, player))
                }
        }.filterValues { it.isNotEmpty() }
    }
}

/** The unit overview: one tab per nation, each unit with its stats and expandable abilities. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UnitStatsList(units: Map<GamePlayer, List<UnitStatsEntry>>, images: ImageCache?, initialPlayer: String) {
    val players = units.keys.toList()
    if (players.isEmpty()) {
        Text("This map has no units.", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(16.dp))
        return
    }
    var selected by rememberSaveable { mutableIntStateOf(players.indexOfFirst { it.name == initialPlayer }.coerceAtLeast(0)) }
    val player = players[selected.coerceIn(players.indices)]
    val expanded = remember(player) { mutableStateMapOf<UnitType, Boolean>() }
    Column(Modifier.fillMaxSize()) {
        NationTabs(players.map { it.name }, players.indexOf(player)) { selected = it }
        val grouped = remember(units, player) { units.getValue(player).groupBy { unitKind(it.type) } }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
            UNIT_KINDS.forEach { kind ->
                val entries = grouped[kind] ?: return@forEach
                item(key = "kind:$kind") { SectionLabel(kind) }
                items(entries, key = { it.type.name }) { entry ->
                    val ua: UnitAttachment? = entry.type.unitAttachment
                    val open = expanded[entry.type] == true
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp).clickable { expanded[entry.type] = !open },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    ) {
                        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                UnitIcon(images, entry.type, player, size = 44)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(entry.type.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(top = 4.dp)) {
                                        if (ua != null) UnitStatCells(ua, player)
                                        entry.cost?.let { StatCell("Cost", it) }
                                    }
                                }
                            }
                            if (open) {
                                val info = remember(entry.type, player) {
                                    ua?.let { runCatching { parseUnitInfo(it.toStringShortAndOnlyImportantDifferences(player)) }.getOrNull() }.orEmpty()
                                }
                                DetailsBox(onClose = { expanded[entry.type] = false }, modifier = Modifier.padding(top = 8.dp)) { UnitDetails(info, entry.mapText) }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** One property of a unit type: a flag ("Can Blitz") or a labeled value ("Transport capacity" = "2"). */
class UnitInfoEntry(val label: String, val value: String?)

/**
 * Turns the engine's unit tooltip (HTML, one "Label: <b>value</b>" per line) into entries and drops
 * what the purchase list already shows: the type line and the attack/defense/movement line.
 */
fun parseUnitInfo(html: String): List<UnitInfoEntry> {
    val entries = ArrayList<UnitInfoEntry>()
    // one tooltip line: "Label<br />" or "Label: <b>value</b><br />" (values may contain breaks)
    val line = Regex("""(?is)([^<]*?)(?::\s*<b>(.*?)</b>)?\s*<br\s*/?>""")
    for (match in line.findAll(html)) {
        val label = GameController.stripHtml(match.groupValues[1]).replace(Regex("""\s+"""), " ").trim().trimEnd(',').trim()
        val rawValue = match.groups[2]?.value
        if (label.isEmpty() || label.startsWith("Att | Def | Mov") || label == "Type") continue
        val value = rawValue?.let { GameController.stripHtml(it).replace(Regex("""\s+"""), " ").trim().trimEnd(',').trim() }
        entries += friendlyEntry(label, value?.takeIf { it.isNotEmpty() })
    }
    return entries
}

private val SUPPORT_VALUE = Regex("""^(-?\d+)\s+(?:(\S+)\s+)?(Roll & Power|Power & Roll|Targeted Roll|Targeted Power|Power|Roll)\s+to\s+(\d+)\s+(Allied & Enemy|Allied|Enemy)\s+(.+)$""")
private val AA_VALUE = Regex("""^(\d+)/(\d+)\s+(\S+)\s+with\s+(\S+)\s+Attacks\s+for\s+(\S+)\s+Rounds.*$""")

/**
 * Rewrites the engine's tooltip wording into plain language, e.g. "Support on Attack: 1 Power to 1
 * Allied infantry" becomes "Supports: +1 attack for 1 infantry".
 */
private fun friendlyEntry(label: String, value: String?): UnitInfoEntry {
    // artillery style support lines
    if (label.startsWith("Support on ")) {
        val match = value?.let { SUPPORT_VALUE.find(it) }
        if (match != null) {
            val bonus = match.groupValues[1].toInt()
            val kind = match.groupValues[3]
            val number = match.groupValues[4]
            val side = match.groupValues[5]
            val units = match.groupValues[6].trim().let { if (it.equals("Units", true)) "units" else it }
            val what = when {
                kind.contains("Targeted") -> "anti-aircraft " + if (kind.endsWith("Power")) "strength" else "shots"
                kind == "Power" -> label.removePrefix("Support on ").lowercase().replace("&", "and")
                kind == "Roll" -> "extra die on " + label.removePrefix("Support on ").lowercase().replace("&", "and")
                else -> "attack and extra die"
            }
            val sign = if (bonus >= 0) "+" else "−"
            val whom = when (side) {
                "Enemy" -> "$number enemy $units"
                "Allied & Enemy" -> "$number $units of either side"
                else -> "$number $units"
            }
            val verb = if (side == "Enemy" || bonus < 0) "Weakens" else "Supports"
            return UnitInfoEntry(verb, "$sign${kotlin.math.abs(bonus)} $what for $whom")
        }
        return UnitInfoEntry("Supports", value)
    }
    // anti-aircraft fire
    if (label == "Targeted Defense" || label == "Targeted Attack") {
        val match = value?.let { AA_VALUE.find(it) }
        val name = if (label == "Targeted Defense") "Anti-aircraft fire" else "Targeted fire on attack"
        if (match != null) {
            val hit = match.groupValues[1]
            val sides = match.groupValues[2]
            val shots = match.groupValues[4].let { if (it.equals("Unlimited", true)) "unlimited shots" else "$it shot(s)" }
            val rounds = match.groupValues[5].let { if (it.equals("Unlimited", true)) "" else ", $it round(s)" }
            return UnitInfoEntry(name, "hits on $hit of $sides, $shots$rounds")
        }
        return UnitInfoEntry(name, value)
    }
    val renamed: Pair<String, String?> = when (label) {
        "HP" -> "Hit points" to value
        "Transporting Capacity" -> "Transport capacity" to value
        "Transporting Cost" -> "Space needed on a transport" to value
        "Carrier Capacity" -> "Carrier capacity (aircraft)" to value
        "Carrier Cost" -> "Space needed on a carrier" to value
        "Can Blitz" -> "Blitz: rolls through empty enemy territory" to null
        "Can Evade" -> "Can submerge and evade" to null
        "Is First Strike" -> "First strike: fires before the enemy" to null
        "Is Anti-Stealth" -> "Destroyer: cancels submarine abilities" to null
        "Can Perform Raids" -> "Strategic bombing of factories" to null
        "Bombard" -> "Shore bombardment strength" to value
        "Is a Sea Transport" -> "Sea transport" to null
        "Is an Air Transport" -> "Air transport" to null
        "Is a Land Transport" -> "Land transport" to null
        "Is a Combat Transport" -> "Combat transport" to null
        "Can be Air Transported" -> "Can be airlifted (paratrooper)" to null
        "Can be Land Transported" -> "Can ride on land transports" to null
        "Can Produce Units" -> "Factory: produces up to" to (value?.let { "$it units" })
        "Can Produce Units up to Territory Value" -> "Factory: produces up to the territory value" to null
        "Can be Captured" -> "Infrastructure: captured, not destroyed" to null
        "Can be Damaged by Raids" -> "Can be damaged by bombing" to null
        "Can be Placed Without Factory" -> "Placed without a factory" to null
        "Cannot Combat Move" -> "No combat move" to null
        "Amphibious Attack Modifier" -> "Amphibious assault bonus" to value
        "Max Built Allowed" -> "Maximum that can be built" to value
        "Allows Scrambling" -> "Airbase: allows scrambling" to null
        "Scramble Range" -> "Scramble range" to value
        "Suicide on Attack Unit" -> "Dies after attacking" to null
        "Suicide on Defense Unit" -> "Dies after defending" to null
        "Suicide on Hit Unit" -> "Dies when it hits" to null
        "Is Kamikaze" -> "Kamikaze" to null
        "Can't Target" -> "Cannot hit" to value
        "Can't Be Targeted By" -> "Cannot be hit by" to value
        "Fuel Cost per Movement" -> "Fuel per move" to value
        "Fuel Cost each Turn if Moved" -> "Fuel per turn when moved" to value
        "Creates Units each Turn" -> "Creates each turn" to value
        "Produces Resources each Turn" -> "Produces each turn" to value
        "Blockade Loss" -> "Blockade: enemy loses" to value
        "Can Move Through Enemies" -> "Can move through enemy units" to null
        "Can Be Moved Through By Enemies" -> "Enemies can move through it" to null
        "Receives Ability", "Receives Abilities when Paired with Other Units" -> "Gains abilities when paired with" to value
        "Unit Consumes Other Units on Placement" -> "Built from (consumes)" to value
        "When Hit Loses Certain Abilities" -> "Loses abilities when hit" to null
        "Has Placement Requirements", "Placement Requirements" -> "Placement requires" to value
        "Has Placement Restrictions", "Placement Restrictions" -> "Cannot be placed in" to value
        "Has Movement Requirements", "Movement Requirements" -> "Movement requires" to value
        "Can Modify Unit Movement" -> "Changes the movement of other units" to value
        "Can Repair some Units" -> "Repairs" to value
        "Can Provide Support to Units" -> "Supports other units" to null
        "Can Rocket Attack" -> "Rocket attack on factories" to null
        else -> label.trimEnd(',').trim() to value
    }
    return UnitInfoEntry(renamed.first, renamed.second)
}

/**
 * A unit's details, each part headed by where it comes from: the map maker's own text, which the app
 * shows as written, and the abilities the app reads from the game rules. Both are shown so a player
 * can tell them apart when they disagree.
 */
@Composable
private fun UnitDetails(info: List<UnitInfoEntry>, mapText: MapUnitText?) {
    Column {
        mapText?.replace?.let { MapMakerText("Description by the map maker", it) }
        SourceLabel("From the game rules", top = if (mapText?.replace != null) 12.dp else 0.dp)
        UnitInfoView(info)
        mapText?.append?.let { MapMakerText("Note by the map maker", it, top = 12.dp) }
    }
}

@Composable
private fun MapMakerText(label: String, text: String, top: Dp = 0.dp) {
    SourceLabel(label, top)
    Text(text, style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun SourceLabel(text: String, top: Dp) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = top, bottom = 4.dp),
    )
}

/** Abilities: plain ones as chips, everything with a number as a two column list. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UnitInfoView(entries: List<UnitInfoEntry>, modifier: Modifier = Modifier) {
    if (entries.isEmpty()) {
        Text("No special abilities.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = modifier)
        return
    }
    Column(modifier) {
        val flags = entries.filter { it.value == null }
        val valued = entries.filter { it.value != null }
        if (flags.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                flags.forEach { entry ->
                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.small) {
                        Text(
                            entry.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }
        if (valued.isNotEmpty()) {
            Column(Modifier.padding(top = if (flags.isEmpty()) 0.dp else 8.dp)) {
                valued.forEach { entry ->
                    // label left, value right; a value too long for the rest of the line moves under
                    // the label instead of squeezing it into a narrow column
                    FlowRow(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            entry.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(end = 12.dp),
                        )
                        Text(
                            entry.value.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

/**
 * The moves (or placements) of this phase like the desktop undo panel: one row per move with the
 * route and the units; tapping a row shows the route on the map, Undo takes that move back.
 */
@Composable
fun MovesList(
    moves: List<MadeMove>,
    images: ImageCache?,
    onShowRoute: (MadeMove) -> kotlin.Unit,
    onUndo: (MadeMove) -> kotlin.Unit,
    compact: Boolean = false,
) {
    if (moves.isEmpty()) {
        Text("No moves yet in this phase.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    moves.forEach { move ->
        val groups = remember(move) { move.units.groupBy { it.type to it.owner } }
        Card(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), onClick = { onShowRoute(move) }) {
            Row(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    val route = move.routeTerritories
                    Text(
                        if (route.size >= 2) "${route.first()} → ${route.last()}" + (if (route.size > 2) "  (${route.size - 1})" else "") else route.joinToString(),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 2,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 2.dp),
                    ) {
                        groups.entries.take(if (compact) 4 else 6).forEach { (key, units) ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                UnitIcon(images, key.first, key.second, size = if (compact) 20 else 24)
                                Text("×${units.size}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        if (groups.size > (if (compact) 4 else 6)) Text("…", style = MaterialTheme.typography.labelSmall)
                    }
                    if (!move.canUndo && move.reasonCantUndo != null) {
                        Text(move.reasonCantUndo, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }
                }
                OutlinedButton(
                    onClick = { onUndo(move) },
                    enabled = move.canUndo,
                    contentPadding = PaddingValues(horizontal = 10.dp),
                ) { Text("Undo") }
            }
        }
    }
}

@Composable
fun MovesDialog(
    title: String,
    moves: List<MadeMove>,
    images: ImageCache?,
    onShowRoute: (MadeMove) -> kotlin.Unit,
    onUndo: (MadeMove) -> kotlin.Unit,
    /** Null hides "Undo all" (online, where moves are undone one at a time). */
    onUndoAll: (() -> kotlin.Unit)?,
    onClose: () -> kotlin.Unit,
) {
    AppDialog(
        title = title,
        onDismiss = onClose,
        buttons = {
            if (onUndoAll != null && moves.any { it.canUndo }) TextButton(onClick = onUndoAll) { Text("Undo all") }
        },
    ) {
        LazyColumn { item { MovesList(moves, images, onShowRoute, onUndo) } }
    }
}

@Composable
private fun <T : AbstractUserActionAttachment> ActionChoiceDialog(
    title: String,
    /** Who acts: the costs are paid from this nation's resources. */
    player: GamePlayer,
    actions: List<T>,
    buttonText: (T) -> String?,
    description: (T) -> String?,
    onChoose: (T) -> kotlin.Unit,
    onDone: () -> kotlin.Unit,
    /** The X, back and a tap outside put the dialog away to look at the map; the phase stays open. */
    onShowMap: () -> kotlin.Unit,
    /** Opens the current relations (the game info's diplomacy); no button when null. */
    onShowRelations: (() -> kotlin.Unit)? = null,
) {
    val data = player.data
    // the desktop draws the cost on each button and the chance before the description; a new request follows
    // every action, so what the nation has left is read again; the edit mode can change it while the dialog is put away
    val version by GameController.dataVersion.collectAsState()
    val terms = remember(actions, version) {
        data.acquireReadLock().use {
            actions.associateWith { action ->
                val cost = action.costResources
                ActionTerms(
                    cost = cost.amountsText().ifEmpty { null }?.let { "Costs $it" },
                    affordable = player.resources.has(cost),
                    chance = if (action.chanceToHit >= action.chanceDiceSides) null else "Chance ${action.chanceToHit} in ${action.chanceDiceSides}",
                )
            }
        }
    }
    /** What the nation has of the resources these actions take ("You have 1 Diplomacy"); null when all are free. */
    val stock = remember(actions, version) {
        data.acquireReadLock().use {
            actions.flatMap { it.costResources.keySet() }.distinct().joinToString(", ") { "${player.resources.getQuantity(it)} ${it.name}" }
        }.ifEmpty { null }?.let { "You have $it" }
    }
    /** The action waiting for its confirmation, with the name it is shown under. */
    var confirming by remember { mutableStateOf<Pair<T, String>?>(null) }
    confirming?.let { (action, name) ->
        // declaring war and the like cannot be undone: ask once more
        AppDialog(
            title = name,
            // the cost is paid for every attempt, also one that fails
            subtitle = listOfNotNull(terms[action]?.cost, terms[action]?.chance, "This cannot be undone").joinToString(". ") + ".",
            onDismiss = { confirming = null },
            buttons = {
                TextButton(onClick = { confirming = null }) { Text("Cancel") }
                ConfirmButton { confirming = null; onChoose(action) }
            },
        ) {}
        return
    }
    AppDialog(
        title = title,
        onDismiss = onShowMap,
        subtitle = stock,
        buttons = {
            if (onShowRelations != null) TextButton(onClick = onShowRelations) { Text("Current relations") }
            Button(onClick = onDone) { Text("Done") }
        },
    ) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(actions) { action ->
                val label = runCatching { buttonText(action) }.getOrNull()?.takeIf { it.isNotBlank() }
                    ?: (action.name ?: "").removePrefix("politicalActionAttachment_").removePrefix("userActionAttachment_").replace('_', ' ')
                val text = runCatching { description(action) }.getOrNull()?.let { GameController.stripHtml(it).trim() }.orEmpty()
                // the description says what the action does ("Declare War on China"); the button
                // text is often the same for many actions ("Declare War!")
                val name = text.ifEmpty { label }
                val term = terms[action]
                val affordable = term?.affordable != false
                OptionRow(
                    title = name,
                    subtitle = listOfNotNull(term?.cost?.let { if (affordable) it else "$it: you cannot pay this" }, term?.chance).joinToString(" · "),
                    // the desktop's action panel greys these out; its politics panel answers "You don't have enough money"
                    enabled = affordable,
                    onClick = { confirming = action to name },
                    trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
                )
            }
        }
    }
}

/** What an action takes: its [cost] ("Costs 5 PUs, 2 Mithril"; null: free), whether the nation can pay it, its [chance] (null: certain). */
private class ActionTerms(val cost: String?, val affordable: Boolean, val chance: String?)

/** The politics phase: the desktop client's politics panel with the map's own texts. */
@Composable
fun PoliticsDialog(request: PoliticsRequest, session: GameSession, onShowRelations: (() -> kotlin.Unit)?, onShowMap: () -> kotlin.Unit) {
    val texts = remember(session) { runCatching { PoliticsText(session.resourceLoader) }.getOrNull() }
    ActionChoiceDialog(
        title = "Politics: ${request.player.name}",
        player = request.player,
        actions = request.actions,
        buttonText = { texts?.getButtonText(it.text) },
        description = { texts?.getDescription(it.text) },
        onChoose = { request.complete(Optional.of(it)) },
        onDone = { request.complete(Optional.empty()) },
        onShowMap = onShowMap,
        onShowRelations = onShowRelations,
    )
}

/** The user actions phase (map specific actions such as lend-lease or mobilisation). */
@Composable
fun UserActionDialog(request: UserActionRequest, session: GameSession, onShowMap: () -> kotlin.Unit) {
    val texts = remember(session) { runCatching { UserActionText(session.resourceLoader) }.getOrNull() }
    ActionChoiceDialog(
        title = "Actions: ${request.player.name}",
        player = request.player,
        actions = request.actions,
        buttonText = { texts?.getButtonText(it.text) },
        description = { texts?.getDescription(it.text) },
        onChoose = { request.complete(Optional.of(it)) },
        onDone = { request.complete(Optional.empty()) },
        onShowMap = onShowMap,
    )
}

@Composable
fun BattleListDialog(request: BattleRequest) {
    val entries = remember(request) {
        request.battles.battlesMap.entries.flatMap { (type, territories) ->
            territories.sortedBy { it.name }.map { type to it }
        }
    }
    AppDialog(
        title = "Choose the next battle",
        onDismiss = null,
        buttons = {},
    ) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(entries) { (type, territory) ->
                OptionRow(
                    title = territory.name,
                    subtitle = type.toDisplayText(),
                    onClick = {
                        request.complete(
                            Optional.of(
                                FightBattleDetails.builder()
                                    .where(territory)
                                    .bombingRaid(type.isBombingRun)
                                    .battleType(type)
                                    .build()
                            )
                        )
                    },
                )
            }
        }
    }
}

/** The player's running choice of losses for a [CasualtyRequest]: counts per unit group. */
class CasualtyChoice(val request: CasualtyRequest) {
    val groups: Map<UnitGroupKey, List<Unit>> = request.selectFrom.groupBy { groupKey(it) }
    /**
     * Every hit must be assigned: as damage to a unit that can take it, or as a loss. In edit mode
     * the most that can be chosen: every unit lost and every damage taken (any amount up to it confirms).
     */
    val hitsNeeded: Int =
        if (request.editMode) groups.entries.sumOf { (key, units) -> units.size + damageCapacity(key) } else request.count
    /** Hits marked as damage per group (a battleship's first hit) and as losses per group. */
    val damaged: SnapshotStateMap<UnitGroupKey, Int> = mutableStateMapOf()
    val killed: SnapshotStateMap<UnitGroupKey, Int> = mutableStateMapOf()

    init {
        groups.keys.forEach { damaged[it] = 0; killed[it] = 0 }
        request.defaults.damaged.forEach { unit -> val key = groupKey(unit); damaged[key] = (damaged[key] ?: 0) + 1 }
        request.defaults.killed.forEach { unit -> val key = groupKey(unit); killed[key] = (killed[key] ?: 0) + 1 }
    }

    /** How many hits the units of a group can still absorb as damage instead of dying. */
    fun damageCapacity(key: UnitGroupKey): Int =
        if (!request.allowMultipleHitsPerUnit) 0
        else groups.getValue(key).sumOf { (it.unitAttachment.hitPoints - 1 - it.hits).coerceAtLeast(0) }

    val total: Int get() = damaged.values.sum() + killed.values.sum()
    val complete: Boolean get() = request.editMode || total == hitsNeeded

    fun confirm() {
        val killedUnits = ArrayList<Unit>()
        val damagedUnits = ArrayList<Unit>()
        groups.forEach { (key, units) ->
            // damage goes to the first units that can take it, losses are taken from the other end
            var left = damaged[key] ?: 0
            for (unit in units) {
                if (left == 0) break
                val take = minOf((unit.unitAttachment.hitPoints - 1 - unit.hits).coerceAtLeast(0), left)
                repeat(take) { damagedUnits += unit }
                left -= take
            }
            killedUnits += units.asReversed().take(killed[key] ?: 0)
        }
        request.complete(CasualtyDetails(killedUnits, damagedUnits, false))
    }

    fun useSuggested() = request.complete(CasualtyDetails(request.defaults, true))

    private fun keysOf(type: String, owner: String) = groups.keys.filter { it.type == type && it.owner == owner }

    /** How many units of this type and owner are marked as lost. */
    fun chosen(type: String, owner: String): Int = keysOf(type, owner).sumOf { killed[it] ?: 0 }

    /** How many hits units of this type and owner absorb as damage. */
    fun damagedOf(type: String, owner: String): Int = keysOf(type, owner).sumOf { damaged[it] ?: 0 }

    /**
     * A tap on a unit tile of the front line: one more hit on that type, as damage while a unit
     * can take it, then as a loss. When every hit is already assigned, one is taken away from
     * another type instead; when this type cannot take more, its marks are cleared.
     */
    fun tap(type: String, owner: String) {
        val keys = keysOf(type, owner)
        val key = keys.firstOrNull { (damaged[it] ?: 0) < damageCapacity(it) }
            ?: keys.firstOrNull { (killed[it] ?: 0) < groups.getValue(it).size }
        if (key == null) {
            keys.forEach { damaged[it] = 0; killed[it] = 0 }
            return
        }
        if (total >= hitsNeeded) {
            val other = groups.keys.firstOrNull { it !in keys && (killed[it] ?: 0) > 0 }
                ?: groups.keys.firstOrNull { it !in keys && (damaged[it] ?: 0) > 0 }
            if (other == null) {
                keys.forEach { damaged[it] = 0; killed[it] = 0 }
                return
            }
            if ((killed[other] ?: 0) > 0) killed[other] = (killed[other] ?: 0) - 1 else damaged[other] = (damaged[other] ?: 0) - 1
        }
        if ((damaged[key] ?: 0) < damageCapacity(key)) damaged[key] = (damaged[key] ?: 0) + 1 else killed[key] = (killed[key] ?: 0) + 1
    }
}

/** Fallback when the battle window is not on screen: the same choice as a dialog. */
@Composable
fun CasualtyDialog(request: CasualtyRequest, images: ImageCache?) {
    val choice = remember(request) { CasualtyChoice(request) }
    AppDialog(
        title = "Choose your losses",
        onDismiss = null,
        status = "${choice.total} of ${choice.hitsNeeded}",
        statusColor = if (choice.complete) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
        buttons = { ConfirmButton(enabled = choice.complete) { choice.confirm() } },
    ) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(choice.groups.entries.toList()) { (key, units) ->
                val sample = units.first()
                val room = choice.hitsNeeded - choice.total
                val capacity = choice.damageCapacity(key)
                if (capacity > 0) {
                    val current = choice.damaged[key] ?: 0
                    CountRow(
                        title = key.title() + "  ·  damage",
                        subtitle = "absorbs a hit, stays in the fight",
                        value = current,
                        max = minOf(capacity, current + room),
                        onChange = { choice.damaged[key] = it.coerceIn(0, capacity) },
                        leading = { UnitIcon(images, sample.type, sample.owner, size = 30) },
                    )
                }
                val current = choice.killed[key] ?: 0
                CountRow(
                    title = key.title(),
                    subtitle = "${units.size} in battle",
                    value = current,
                    max = minOf(units.size, current + room),
                    onChange = { choice.killed[key] = it.coerceIn(0, units.size) },
                    leading = { UnitIcon(images, sample.type, sample.owner, size = 30) },
                )
            }
        }
    }
}

@Composable
fun TerritoryPickerDialog(request: SelectTerritoryRequest) {
    AppDialog(
        title = request.title,
        subtitle = request.message.takeIf { it.isNotBlank() },
        onDismiss = null,
        buttons = {
            if (request.noneAllowed) TextButton(onClick = { request.complete(Optional.empty()) }) { Text("None") }
        },
    ) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(request.candidates) { territory: Territory ->
                OptionRow(title = territory.name, onClick = { request.complete(Optional.of(territory)) })
            }
        }
    }
}

@Composable
fun RetreatDialog(request: RetreatRequest) {
    AppDialog(
        title = if (request.submerge) "Submerge or retreat?" else "Retreat?",
        subtitle = request.message.takeIf { it.isNotBlank() },
        onDismiss = null,
        buttons = { Button(onClick = { request.complete(Optional.empty()) }) { Text("Keep fighting") } },
    ) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(request.possibleTerritories) { territory ->
                val submerge = territory == request.battleTerritory && request.submerge
                OptionRow(
                    title = if (submerge) "Submerge" else "Retreat to ${territory.name}",
                    onClick = { request.complete(Optional.of(territory)) },
                )
            }
        }
    }
}

@Composable
fun SaveGameDialog(defaultName: String, onSave: (String) -> kotlin.Unit, onCancel: () -> kotlin.Unit) {
    var name by remember { mutableStateOf(defaultName) }
    AppDialog(
        title = "Save game",
        onDismiss = onCancel,
        buttons = { ConfirmButton(enabled = name.isNotBlank()) { onSave(name.trim()) } },
    ) {
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
fun MessageDialog(title: String, text: String, images: List<Path> = emptyList(), onDismiss: () -> kotlin.Unit) {
    AppDialog(
        title = title,
        onDismiss = onDismiss,
        buttons = {},
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            images.forEach { MessagePicture(it) }
            // the engine's reports (end of turn) open with their title again and are a sentence a line,
            // which ran together as one block: there one paragraph a line, without that heading
            val lines = remember(title, text) { text.lines().map { it.trim() }.filter { it.isNotEmpty() } }
            if (lines.size > 1 && lines.first() == title) {
                val muted = MaterialTheme.colorScheme.onSurfaceVariant
                lines.drop(1).forEach { Text(reportLine(it, muted), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(bottom = 4.dp)) }
            } else {
                messageLines(lines).forEach { Text(it, style = MaterialTheme.typography.bodyLarge) }
            }
        }
    }
}

/**
 * A map's notification is broken by hand for the desktop's wide window ("their troops this / turn."),
 * which leaves ragged lines on a phone: a line that starts in lower case goes on the line before.
 */
internal fun messageLines(lines: List<String>): List<String> {
    val joined = ArrayList<String>()
    for (line in lines.map { it.replace(Regex("\\s+"), " ") }) {
        if (joined.isNotEmpty() && line.first().isLowerCase()) joined[joined.lastIndex] += " $line" else joined += line
    }
    return joined
}

// the engine's own sentence only (EndTurnDelegate, TriggerAttachment): a map's notification may start the same way
private val ATTACHMENT_LINE = Regex("^(?:Objective|Trigger) (.+?): (.+ met a national objective for an additional .+)$")

/**
 * A line of the engine's report in up to three: an objective's name in bold ("Objective Germans 1
 * Lebensraum: Germans met ..."), what happened, and what it leaves ("; end with 41 PUs") in [muted].
 */
internal fun reportLine(line: String, muted: Color): AnnotatedString {
    val match = ATTACHMENT_LINE.find(line)
    val sentence = match?.groupValues?.get(2) ?: line
    return buildAnnotatedString {
        if (match != null) withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(match.groupValues[1] + "\n") }
        append(sentence.substringBefore("; "))
        if ("; " in sentence) withStyle(SpanStyle(color = muted)) { append("\n" + sentence.substringAfter("; ")) }
    }
}

/** A picture of a map notification, as wide as the dialog; nothing while it loads or when it cannot be decoded. */
@Composable
private fun MessagePicture(path: Path) {
    val picture by produceState<ImageBitmap?>(null, path) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(path.toString(), bounds)
                var sample = 1
                // halve until the longer side fits, so a very tall picture cannot run out of memory
                while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 2048) sample *= 2
                BitmapFactory.decodeFile(path.toString(), BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
            }.getOrNull()
        }
    }
    // a small inline icon stays small, a large picture fills the dialog
    picture?.let { Image(it, contentDescription = null, modifier = Modifier.widthIn(max = it.width.dp).fillMaxWidth().aspectRatio(it.width.toFloat() / it.height), contentScale = ContentScale.Fit) }
}

fun IBattle.BattleType.label(): String = toDisplayText()
