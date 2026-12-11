package org.triplea.mobile.app.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.launch
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import games.strategy.triplea.Constants
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import games.strategy.engine.data.Territory
import games.strategy.engine.data.Unit
import org.triplea.mobile.app.game.BattleState
import org.triplea.mobile.app.game.EffectMarker
import org.triplea.mobile.app.game.RESOURCE_SEPARATOR
import org.triplea.mobile.app.game.GameStatus
import org.triplea.mobile.app.game.HistoryBlock
import org.triplea.mobile.app.game.ObjectiveLine
import org.triplea.mobile.app.game.HistoryEvent
import org.triplea.mobile.app.game.HistoryKind
import org.triplea.mobile.app.game.UnitRef
import org.triplea.mobile.app.game.PlayerStats
import org.triplea.mobile.app.game.RelationshipLine
import org.triplea.mobile.app.game.TerritorySnapshot
import org.triplea.mobile.app.render.ImageCache

/*
 * The side panel content of the game screen: the collapsible details panel and the pieces it is
 * built from.
 */

/** A territory effect's image, null without one. */
@Composable
internal fun rememberEffectImage(effect: EffectMarker, images: ImageCache): Bitmap? =
    remember(effect.name, images) { images.getNow(effect.imagePaths.last(), effect.imagePaths) }

/** Some maps draw an effect as a wide strip with its rules as text (about 256x32): unreadable at icon size. */
internal fun isStrip(image: Bitmap) = image.width > image.height * 2

/**
 * Terrain and weather effects of a territory with what they do, as the desktop's territory panel shows them: an icon
 * beside the text, a strip (see [isStrip]) above it at full width. With [foldRules] the rules are folded where a strip
 * already tells them or where they are long, so they do not push the units off the panel: a tap on the name opens them.
 */
@Composable
internal fun TerritoryEffects(effects: List<EffectMarker>, images: ImageCache, iconSize: Dp, foldRules: Boolean = false) {
    effects.forEach { effect ->
        val image = rememberEffectImage(effect, images)
        val strip = image != null && isStrip(image)
        // a strip tells the rules itself, and a long list (60 unit names on Battle for Arda) buries the units below it
        val foldable = foldRules && effect.summary.isNotBlank() && (strip || effect.summary.length > 150)
        var open by rememberSaveable(effect.name) { mutableStateOf(false) }
        Column(Modifier.padding(top = 4.dp)) {
            if (image != null && strip) {
                Image(image.asImageBitmap(), contentDescription = effect.name, contentScale = ContentScale.FillWidth, modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth())
            }
            // the icon stays at the name when the rules below it run over many lines
            Row(verticalAlignment = Alignment.Top) {
                if (image != null && !strip) {
                    Image(image.asImageBitmap(), contentDescription = effect.name, modifier = Modifier.size(iconSize))
                    Spacer(Modifier.width(8.dp))
                }
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = if (foldable) Modifier.clickable(onClickLabel = if (open) "hide the rules" else "show the rules") { open = !open } else Modifier,
                    ) {
                        Text(effect.name, style = MaterialTheme.typography.labelLarge)
                        if (foldable) Icon(if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    // one block a rule ("Attack +1: infantry, artillery"): its name as a heading, the units below it
                    if (!foldable || open) effect.summary.lines().filter { it.isNotBlank() }.forEach { rule ->
                        Text(
                            buildAnnotatedString {
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)) { append(rule.substringBefore(": ")) }
                                if (": " in rule) append("\n" + displayName(rule.substringAfter(": ")))
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

/** The units of the selected territory with icons, or a hint when nothing is selected. */
@Composable
internal fun TerritoryDetails(territory: TerritorySnapshot?, images: ImageCache) {
    Column(Modifier.fillMaxWidth()) {
        if (territory != null) {
            Text(
                if (territory.isWater) territory.name else "${territory.name} (${territory.ownerName})",
                style = MaterialTheme.typography.labelLarge,
            )
            TerritoryEffects(territory.effects, images, iconSize = 24.dp, foldRules = true)
            if (territory.stacks.isEmpty()) {
                Text("No units", style = MaterialTheme.typography.bodySmall)
            } else {
                territory.stacks.forEach { stack ->
                    val sample = stack.units.firstOrNull()
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 1.dp)) {
                        if (sample != null) UnitIcon(images, sample.type, sample.owner, size = 24)
                        Text(
                            "  ${stack.count} ${stack.typeName} (${stack.ownerName})",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        } else {
            Text("Tap a territory to see its units.", style = MaterialTheme.typography.bodySmall)
        }
    }
}

/**
 * The national objectives, grouped by nation with the current nation first: a check for met ones,
 * the PU value on the right, and what the objective asks for underneath.
 */
@Composable
internal fun ObjectivesList(objectives: List<ObjectiveLine>, images: ImageCache, currentPlayer: String) {
    val byPlayer = remember(objectives, currentPlayer) {
        objectives.groupBy { it.player }.entries.sortedBy { if (it.key == currentPlayer) 0 else 1 }
    }
    byPlayer.forEach { (player, lines) ->
        val flag = remember(player, images) { images.getNow("flags/$player.png", listOf("flags/$player.png", "flags/${player}_small.png")) }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)) {
            if (flag != null) {
                Image(flag.asImageBitmap(), contentDescription = player, modifier = Modifier.height(16.dp).widthIn(max = 28.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(player, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            val met = lines.count { it.achieved }
            Text("$met / ${lines.size}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        lines.forEach { line ->
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.Top) {
                Text(
                    if (line.achieved) "\u2713" else "\u25cb",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (line.achieved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(18.dp),
                )
                Column(Modifier.weight(1f)) {
                    Text(line.title, style = MaterialTheme.typography.labelLarge, color = if (line.achieved) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
                    if (line.description.isNotBlank()) {
                        Text(line.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (line.value != 0) {
                    Text(
                        (if (line.value > 0) "+" else "") + "${line.value} PU",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (line.achieved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        }
    }
}

private val MATRIX_NAME_WIDTH = 44.dp
private val MATRIX_CELL = 34.dp

private fun relationOrder(line: RelationshipLine) = if (line.war) 0 else if (line.allied) 1 else 2

/** "Unfriendly_Neutral" -> "Unfriendly Neutral" */
private fun relationName(type: String) = type.replace('_', ' ')

/** A nation without a flag in the matrix: "Germans" -> "Ger", "Neutral_Allies" -> "NAl", "UK_Pacific" -> "UPa". */
private fun shortName(name: String): String {
    val parts = name.split('_', ' ').filter { it.isNotEmpty() }
    return if (parts.size < 2) name.take(3) else parts.first().take(1) + parts.drop(1).joinToString("") { it.take(2) }
}

/**
 * The matrix cell codes: the initials of each relation ("War" -> "W", "Friendly_Neutral" -> "FN"),
 * or its first letters when another relation already has those ("Custodianship" "Cu", "Concordant" "Co").
 */
private fun relationCodes(types: List<String>): Map<String, String> {
    val codes = LinkedHashMap<String, String>()
    types.forEach { type ->
        val initials = type.split('_', ' ').filter { it.isNotEmpty() }.joinToString("") { it.take(1) }.uppercase()
        codes[type] = (listOf(initials) + (2..type.length).map { type.take(it) }).firstOrNull { it !in codes.values } ?: type
    }
    return codes
}

/**
 * A nation's flag fitted into a [size] box, when the map has one (the neutral pseudo nations usually have none).
 * Decoded off the main thread into [images]' cache; the box keeps its size while loading, so rows do not shift
 * then. A nation known to have no flag gets no box at all.
 */
@Composable
internal fun NationFlag(images: ImageCache?, nation: String, size: Dp = 16.dp, modifier: Modifier = Modifier) {
    val (flag, missing) = rememberFlag(images, nation)
    if (flag == null && missing) return
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        flag?.let { Image(it.asImageBitmap(), contentDescription = displayName(nation), contentScale = ContentScale.Fit, modifier = Modifier.size(size)) }
    }
}

/** The nation's flag, decoded off the main thread, and whether it is known to be missing (the flag is null while loading too). */
@Composable
internal fun rememberFlag(images: ImageCache?, nation: String): Pair<Bitmap?, Boolean> {
    val path = "flags/$nation.png"
    val candidates = listOf(path, "flags/${nation}_small.png")
    // key(nation): a new nation starts from its own cached flag, never the previous nation's
    val flag by key(nation, images) {
        produceState(images?.getCachedOrNull(path) to (images == null || images.isMissing(path, candidates)), nation, images) {
            value = images?.load(path, candidates).let { it to (it == null) }
        }
    }
    return flag
}

/**
 * A matrix row or column head: only the nation's flag (the short name when it has none), the name
 * as a tooltip on a tap or long press.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NationBadge(images: ImageCache?, nation: String) {
    val tooltip = rememberTooltipState()
    val scope = rememberCoroutineScope()
    val (flag) = rememberFlag(images, nation)
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Right),
        tooltip = { PlainTooltip { Text(displayName(nation)) } },
        state = tooltip,
    ) {
        Box(
            Modifier
                .size(MATRIX_CELL)
                .clip(CircleShape)
                .clickable { scope.launch { tooltip.show() } },
            contentAlignment = Alignment.Center,
        ) {
            if (flag != null) {
                // a box, not only a height: with a free width the image keeps its own pixel width (32px)
                Image(flag.asImageBitmap(), contentDescription = displayName(nation), contentScale = ContentScale.Fit, modifier = Modifier.size(26.dp))
            } else {
                Text(shortName(nation), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

/**
 * Every relation of the game as the desktop politics panel's matrix. With [onCellTap] the cells of
 * two different nations can be tapped (the edit mode politics tool); [marked] cells get an outline.
 */
@Composable
internal fun DiplomacyView(
    relationships: List<RelationshipLine>,
    images: ImageCache?,
    onCellTap: ((String, String) -> kotlin.Unit)? = null,
    marked: Set<Pair<String, String>> = emptySet(),
) {
    val nations = remember(relationships) { (relationships.map { it.player1 } + relationships.map { it.player2 }).distinct() }
    RelationMatrix(relationships, nations, images, onCellTap, marked)
}

/**
 * Every nation against every other in coloured cells, with a legend of the relation codes. The
 * name column stays in place while the cells scroll sideways, so every row keeps its nation.
 */
@Composable
private fun RelationMatrix(
    relationships: List<RelationshipLine>,
    nations: List<String>,
    images: ImageCache?,
    onCellTap: ((String, String) -> kotlin.Unit)?,
    marked: Set<Pair<String, String>>,
) {
    val byPair = remember(relationships) {
        relationships.flatMap { listOf((it.player1 to it.player2) to it, (it.player2 to it.player1) to it) }.toMap()
    }
    val types = remember(relationships) { relationships.distinctBy { it.type }.sortedBy { relationOrder(it) } }
    val codes = remember(types) { relationCodes(types.map { it.type }) }
    Column {
        Row {
            Column(Modifier.width(MATRIX_NAME_WIDTH)) {
                Spacer(Modifier.height(MATRIX_CELL))
                nations.forEach { row -> NationBadge(images, row) }
            }
            Column(Modifier.horizontalScroll(rememberScrollState())) {
                // column heads: the same flag badges as the rows, in the same order
                Row { nations.forEach { NationBadge(images, it) } }
                nations.forEach { row ->
                    Row {
                        nations.forEach { column ->
                            val line = byPair[row to column]
                            var cell = Modifier.size(MATRIX_CELL).padding(1.dp)
                            if (row to column in marked || column to row in marked) {
                                cell = cell.border(2.dp, MaterialTheme.colorScheme.onSurface, MaterialTheme.shapes.extraSmall)
                            }
                            cell = cell.background(line?.let { relationCellColor(it) } ?: Color.Transparent, MaterialTheme.shapes.extraSmall)
                            if (onCellTap != null && line != null) cell = cell.clickable { onCellTap(row, column) }
                            Box(cell, contentAlignment = Alignment.Center) {
                                Text(line?.let { codes[it.type] } ?: "–", style = MaterialTheme.typography.labelSmall, color = line?.let { relationCellText(it) } ?: Color.Unspecified)
                            }
                        }
                    }
                }
            }
        }
        RelationLegend(types, codes)
    }
}

/** The legend of the matrix as its own card: every code on a chip in its cell colour, then its name, in two columns. */
@Composable
private fun RelationLegend(types: List<RelationshipLine>, codes: Map<String, String>) {
    // collapsed: only the heading, a tap opens the codes
    var open by rememberSaveable { mutableStateOf(false) }
    Card(
        onClick = { open = !open },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Legend", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                Icon(
                    if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (open) "Hide legend" else "Show legend",
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            if (open) types.chunked(2).forEach { pair ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    pair.forEach { line ->
                        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(MATRIX_CELL, 26.dp).background(relationCellColor(line), MaterialTheme.shapes.extraSmall),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(codes[line.type].orEmpty(), style = MaterialTheme.typography.labelSmall, color = relationCellText(line))
                            }
                            Text(relationName(line.type), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 8.dp, end = 4.dp))
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun relationCellColor(line: RelationshipLine): Color = when {
    line.war -> MaterialTheme.colorScheme.errorContainer
    line.allied -> MaterialTheme.colorScheme.primaryContainer
    else -> MaterialTheme.colorScheme.surfaceVariant
}

/** The text on a matrix cell: the "on" colour of its container, readable in light and dark theme. */
@Composable
private fun relationCellText(line: RelationshipLine): Color = when {
    line.war -> MaterialTheme.colorScheme.onErrorContainer
    line.allied -> MaterialTheme.colorScheme.onPrimaryContainer
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}

@Composable
private fun relationColor(line: RelationshipLine): Color = when {
    line.war -> MaterialTheme.colorScheme.error
    line.allied -> MaterialTheme.colorScheme.primary
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}

/** The tabs of the side panel; each shows one thing at a time. */
private enum class PanelTab(val label: String) {
    TURN("Turn"),
    ZONE("Zone"),
    STATS("Stats"),
    HISTORY("History"),
    GOALS("Goals"),
}

/**
 * The details panel, one tab at a time. "Turn" is the nation whose turn it is with round, phase
 * and PUs plus the moves of the phase; "Zone" the tapped territory and the current selection;
 * then statistics, the history and (when the map has them) objectives. Diplomacy is in the game info.
 */
@Composable
internal fun SidePanel(
    status: GameStatus,
    gameName: String,
    resourceLine: String,
    images: ImageCache,
    playerColor: Color?,
    territory: TerritorySnapshot?,
    moveFrom: Territory?,
    moveUnits: List<Unit>,
    battle: BattleState?,
    stats: List<PlayerStats>,
    showVictoryCities: Boolean,
    history: List<HistoryBlock>,
    objectives: List<ObjectiveLine> = emptyList(),
    movesThisPhase: @Composable ColumnScope.() -> kotlin.Unit = {},
    onFlagTap: (() -> kotlin.Unit)? = null,
    /** A tap on a history event shows it on the map. */
    onShowEvent: ((HistoryEvent) -> kotlin.Unit)? = null,
    /** Replays what happened since the player's last turn. */
    onReplay: (() -> kotlin.Unit)? = null,
) {
    var tabIndex by rememberSaveable { mutableIntStateOf(0) }
    val tabs = remember(objectives.isEmpty()) {
        PanelTab.entries.filter { tab -> tab != PanelTab.GOALS || objectives.isNotEmpty() }
    }
    if (tabIndex >= tabs.size) tabIndex = 0
    val tab = tabs[tabIndex]
    Column(Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = tabIndex) {
            tabs.forEachIndexed { index, t ->
                Tab(
                    selected = tabIndex == index,
                    onClick = { tabIndex = index },
                    text = { Text(t.label, style = MaterialTheme.typography.labelMedium, maxLines = 1) },
                )
            }
        }
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 8.dp)) {
            when (tab) {
                PanelTab.TURN -> {
                    PlayerHeader(status, gameName, resourceLine, images, playerColor, " · ", large = true, onFlagTap = onFlagTap)
                    HorizontalDivider(Modifier.padding(vertical = 6.dp))
                    Column(Modifier.fillMaxWidth()) { movesThisPhase() }
                    if (battle != null && battle.log.isNotEmpty()) {
                        HorizontalDivider(Modifier.padding(vertical = 6.dp))
                        Text("Battle: ${battle.territory}", style = MaterialTheme.typography.labelLarge)
                        battle.log.takeLast(8).forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
                    }
                }
                PanelTab.ZONE -> {
                    TerritoryDetails(territory, images)
                    if (territory != null && !territory.isWater) {
                        Text(
                            (if (territory.isVictoryCity) "Victory city · " else "") + territory.yieldText("PU"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    if (moveFrom != null && moveUnits.isNotEmpty()) {
                        HorizontalDivider(Modifier.padding(vertical = 6.dp))
                        Text("Selected in ${moveFrom.name}", style = MaterialTheme.typography.labelLarge)
                        Text(summarizeUnits(moveUnits), style = MaterialTheme.typography.bodySmall)
                    }
                }
                PanelTab.STATS -> if (stats.isEmpty()) Text("No statistics yet.", style = MaterialTheme.typography.bodySmall) else StatsTable(stats, showVictoryCities, status.playerName)
                PanelTab.HISTORY -> if (history.isEmpty()) Text("Nothing happened yet.", style = MaterialTheme.typography.bodySmall) else HistoryList(history, images, onShowEvent, onReplay)
                PanelTab.GOALS -> ObjectivesList(objectives, images, status.playerName)
            }
        }
    }
}

/** The desktop client's stats tab: one row per player. */
@Composable
internal fun StatsTable(stats: List<PlayerStats>, showVictoryCities: Boolean, currentPlayer: String) {
    val cell = MaterialTheme.typography.labelSmall
    val columnWidth = 34.dp
    @Composable
    fun Cell(text: String, bold: Boolean = false) {
        Text(
            text,
            style = cell,
            fontWeight = if (bold) FontWeight.Bold else null,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier.width(columnWidth),
        )
    }
    Row(Modifier.fillMaxWidth().padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Player", style = cell, modifier = Modifier.weight(1f))
        Cell("PUs")
        Cell("Prod")
        Cell("Terr")
        Cell("Units")
        Cell("TUV")
        if (showVictoryCities) Cell("VC")
    }
    HorizontalDivider()
    stats.forEachIndexed { i, row ->
        val bold = row.name == currentPlayer
        if (row.alliance && (i == 0 || !stats[i - 1].alliance)) HorizontalDivider()
        Row(Modifier.fillMaxWidth().padding(vertical = 1.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                row.name,
                style = cell,
                fontWeight = if (bold) FontWeight.Bold else null,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Cell(row.pus.toString(), bold)
            Cell(row.production.toString(), bold)
            Cell(row.territories.toString(), bold)
            Cell(row.units.toString(), bold)
            Cell(row.tuv.toString(), bold)
            if (showVictoryCities) Cell(row.victoryCities.toString(), bold)
        }
    }
    // every nation's stock on maps with more than PUs (oil, fuel, ...): too many for columns
    val stocks = stats.filter { !it.alliance && it.resources.isNotBlank() }
    if (stocks.isNotEmpty()) {
        Text(
            "Resources",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 12.dp, bottom = 2.dp),
        )
        HorizontalDivider()
        stocks.forEach { row ->
            val bold = row.name == currentPlayer
            Column(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                Text(row.name, style = cell, fontWeight = if (bold) FontWeight.Bold else null)
                Text(row.resources, style = MaterialTheme.typography.bodySmall, fontWeight = if (bold) FontWeight.Bold else null)
            }
        }
    }
    // the technologies each nation has researched, as the desktop's tech panel shows them
    val researched = stats.filter { it.technologies.isNotEmpty() }
    if (researched.isNotEmpty()) {
        Text(
            "Technology",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 12.dp, bottom = 2.dp),
        )
        HorizontalDivider()
        researched.forEach { row ->
            val bold = row.name == currentPlayer
            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.Top) {
                Text(
                    row.name,
                    style = cell,
                    fontWeight = if (bold) FontWeight.Bold else null,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.width(88.dp),
                )
                Text(
                    row.technologies.joinToString(", "),
                    style = cell,
                    fontWeight = if (bold) FontWeight.Bold else null,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** What the history list shows. */
private enum class HistoryFilter(val label: String) { ALL("All"), BATTLES("Battles"), MOVES("Moves"), BUYS("Buys & places") }

/**
 * The game history of all nations as a collapsible tree like the desktop history panel:
 * rounds (newest first) > steps > events > details. Events show the units they are about as
 * icons; battles open into their dice rolls (hits red) and casualties. A filter row narrows the
 * list to battles, moves, or purchases and placements. The latest round and step start open.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HistoryList(
    history: List<HistoryBlock>,
    images: ImageCache?,
    onShowEvent: ((HistoryEvent) -> kotlin.Unit)? = null,
    onReplay: (() -> kotlin.Unit)? = null,
) {
    val open = remember { mutableStateMapOf<String, Boolean>() }
    if (onReplay != null) {
        // what the other players did since my last turn, step by step on the map
        TextButton(onClick = onReplay, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Replay since my last turn", style = MaterialTheme.typography.labelMedium)
        }
    }
    var filter by rememberSaveable { mutableStateOf(HistoryFilter.ALL) }
    val filtered = remember(history, filter) {
        if (filter == HistoryFilter.ALL) history
        else history.mapNotNull { block ->
            val events = block.events.filter { event ->
                when (filter) {
                    HistoryFilter.BATTLES -> event.kind == HistoryKind.BATTLE
                    HistoryFilter.MOVES -> event.kind == HistoryKind.MOVE
                    HistoryFilter.BUYS -> event.kind == HistoryKind.PURCHASE || event.kind == HistoryKind.PLACE
                    HistoryFilter.ALL -> true
                }
            }
            if (events.isEmpty()) null else HistoryBlock(block.round, block.title, block.player, events)
        }
    }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        HistoryFilter.entries.forEach { f ->
            FilterChip(selected = filter == f, onClick = { filter = f }, label = { Text(f.label, style = MaterialTheme.typography.labelSmall) })
        }
    }
    val rounds = remember(filtered) { filtered.groupBy { it.round }.entries.sortedByDescending { it.key } }
    if (rounds.isEmpty()) {
        Text("Nothing of that kind yet.", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
        return
    }
    val latestRound = rounds.first().key
    val latestStep = filtered.lastOrNull()
    rounds.forEach { (round, blocks) ->
        val roundKey = "r$round"
        val roundOpen = open[roundKey] ?: (round == latestRound)
        TreeRow(
            title = "Round $round",
            subtitle = "${blocks.size} step(s) · ${blocks.sumOf { it.events.size }} event(s)",
            expanded = roundOpen,
            level = 0,
            color = MaterialTheme.colorScheme.primary,
            onToggle = { open[roundKey] = !roundOpen },
        )
        if (!roundOpen) return@forEach
        blocks.forEachIndexed { stepIndex, block ->
            val stepKey = "$roundKey/s$stepIndex/${block.title}"
            val stepOpen = open[stepKey] ?: (block === latestStep)
            val battles = block.events.count { it.kind == HistoryKind.BATTLE }
            TreeRow(
                title = block.title,
                subtitle = listOfNotNull(
                    "${block.events.size} event(s)",
                    if (battles > 0) "$battles battle(s)" else null,
                ).joinToString(" · "),
                expanded = stepOpen,
                level = 1,
                color = MaterialTheme.colorScheme.onSurface,
                flag = block.player.takeIf { it.isNotBlank() }?.let { images?.getNow("flags/$it.png", listOf("flags/$it.png", "flags/${it}_small.png")) },
                onToggle = { open[stepKey] = !stepOpen },
            )
            if (!stepOpen) return@forEachIndexed
            block.events.forEachIndexed { eventIndex, event ->
                val eventKey = "$stepKey/e$eventIndex"
                val eventOpen = open[eventKey] ?: false
                HistoryEventRow(
                    event,
                    eventOpen,
                    images,
                    // every event has a moment on the map, as in the desktop history tree
                    onShow = onShowEvent?.let { show -> { show(event) } },
                ) { open[eventKey] = !eventOpen }
            }
        }
    }
}

/** One event: its text, the units as icons; opens into its detail lines with dice and units. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HistoryEventRow(
    event: HistoryEvent,
    expanded: Boolean,
    images: ImageCache?,
    /** Shows the event on the map; null when it has no place there. */
    onShow: (() -> kotlin.Unit)? = null,
    onToggle: () -> kotlin.Unit,
) {
    val expandable = event.details.isNotEmpty()
    // a tap shows the event on the map and opens its details; either alone when only one applies
    val onClick: (() -> kotlin.Unit)? = when {
        onShow != null && expandable -> ({ onShow(); onToggle() })
        onShow != null -> onShow
        expandable -> onToggle
        else -> null
    }
    Column(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(start = 24.dp, top = 3.dp, bottom = 3.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                // a move is "from -> to" (with the number of steps when it went further), a
                // placement its territory, a purchase only its units; battles stand out by color
                val headline = when {
                    event.kind == HistoryKind.MOVE && event.route.size >= 2 ->
                        "${event.route.first()} → ${event.route.last()}" + if (event.route.size > 2) "  (${event.route.size - 1})" else ""
                    event.kind == HistoryKind.PLACE && event.route.isNotEmpty() -> event.route.first()
                    event.kind == HistoryKind.PURCHASE && event.units.isNotEmpty() -> ""
                    event.kind == HistoryKind.BATTLE -> event.text.removePrefix("Battle in ").removePrefix("Air Battle in ")
                    else -> event.text
                }
                if (headline.isNotBlank()) {
                    Text(
                        headline,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (event.kind == HistoryKind.BATTLE) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (event.units.isNotEmpty()) UnitRefRow(event.units, images)
                if (event.kind == HistoryKind.BATTLE && event.diceCount > 0 && !expanded) {
                    Text(
                        "${event.diceCount} dice, ${event.hitCount} hits",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (expandable) {
                Text(if (expanded) "▾" else "▸", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (expanded) {
            event.details.forEach { detail ->
                Column(Modifier.padding(start = 20.dp, top = 2.dp)) {
                    Text(
                        // the engine repeats the dice as text; the dice below say the same
                        if (detail.dice.isNotEmpty()) detail.text.substringBefore(" : ") else detail.text,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (detail.dice.isNotEmpty()) {
                        val hits = detail.dice.count { it.second }
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                                detail.dice.forEach { (value, hit) -> Die(value, hit, size = 16) }
                            }
                            Text(
                                "$hits/${detail.dice.size}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (hits > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 6.dp),
                            )
                        }
                    }
                    if (detail.units.isNotEmpty()) UnitRefRow(detail.units, images)
                }
            }
        }
    }
}

/** Unit icons with counts, wrapping; up to twelve types. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UnitRefRow(units: List<UnitRef>, images: ImageCache?) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.padding(top = 2.dp)) {
        units.take(12).forEach { ref ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                UnitIcon(images, ref.sample.type, ref.sample.owner, size = 20)
                Text("×${ref.count}", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(start = 2.dp))
            }
        }
        if (units.size > 12) Text("…", style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
internal fun TreeRow(
    title: String,
    subtitle: String?,
    expanded: Boolean,
    level: Int,
    color: androidx.compose.ui.graphics.Color,
    onToggle: () -> kotlin.Unit,
    bold: Boolean = true,
    flag: android.graphics.Bitmap? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(start = (level * 12).dp, top = 3.dp, bottom = 3.dp),
    ) {
        Text(
            if (expanded) "▾" else "▸",
            style = MaterialTheme.typography.labelMedium,
            color = color,
            modifier = Modifier.width(14.dp),
        )
        if (flag != null) {
            Image(flag.asImageBitmap(), contentDescription = null, modifier = Modifier.height(14.dp).widthIn(max = 24.dp))
            Spacer(Modifier.width(6.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (bold) FontWeight.Bold else null,
                color = color,
            )
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** Flag, round, player and step of the nation whose turn it is; a colored bar shows its map color. */
@Composable
internal fun PlayerHeader(
    status: GameStatus,
    gameName: String,
    resourceLine: String,
    images: ImageCache,
    playerColor: androidx.compose.ui.graphics.Color?,
    separator: String,
    large: Boolean = false,
    /** Flag and nation, then round and resources sharing one line; the step lives elsewhere on the phone layout. */
    compact: Boolean = false,
    onFlagTap: (() -> kotlin.Unit)? = null,
    /** The online player of the nation to move, e.g. " · mino". */
    playerSuffix: String = "",
    /** [compact]: how many pixels the round and resources take beyond their first line, for a bar of fixed height. */
    onWrap: ((Int) -> kotlin.Unit)? = null,
) {
    val flag = remember(status.playerName, images) {
        if (status.playerName.isBlank()) null
        else images.getNow(
            "flags/${status.playerName}.png",
            listOf("flags/${status.playerName}.png", "flags/${status.playerName}_small.png", "flags/${status.playerName}_large.png"),
        )
    }
    // maps with many resources (13 on Feudal Japan Warlords) would fill the header: the PUs stay, the rest is a tap away (#103)
    val resources = remember(resourceLine) { resourceLine.split(RESOURCE_SEPARATOR).filter { it.isNotBlank() } }
    val folded = resources.size > 3
    // the string below starts with the no-break space resourceSummary puts between an amount and its name
    val line = if (folded) resources.filter { it.endsWith(" " + Constants.PUS) }.joinToString(RESOURCE_SEPARATOR) else resourceLine
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (playerColor != null) {
            Box(Modifier.width(5.dp).height(if (large) 36.dp else 30.dp).background(playerColor, MaterialTheme.shapes.extraSmall))
            Spacer(Modifier.width(8.dp))
        }
        val flagModifier = Modifier
            .height(if (large || compact) 28.dp else 20.dp)
            .widthIn(max = 48.dp)
            .then(if (onFlagTap != null) Modifier.clickable(onClick = onFlagTap) else Modifier)
        if (flag != null) {
            Image(flag.asImageBitmap(), contentDescription = status.playerName, modifier = flagModifier)
            Spacer(Modifier.width(8.dp))
        }
        Column {
            Text(
                if (compact) status.playerName.ifBlank { gameName } + playerSuffix
                else if (status.round > 0) "Round ${status.round}$separator${status.playerName}$playerSuffix" else gameName,
                style = if (large || compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (compact) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (status.round > 0) {
                        // the resources ride along, as on desktop's resource bar: maps with many (mana, diplomacy, ...) wrap
                        Text(
                            listOf("Round ${status.round}", line).filter { it.isNotBlank() }.joinToString(separator),
                            style = MaterialTheme.typography.labelMedium,
                            color = androidx.compose.material3.LocalContentColor.current.copy(alpha = 0.75f),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            onTextLayout = { onWrap?.invoke((it.getLineBottom(it.lineCount - 1) - it.getLineBottom(0)).toInt()) },
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                    if (folded) AllResources(status.playerName, resources)
                }
            } else Row(verticalAlignment = Alignment.CenterVertically) {
                if (status.stepName.isNotBlank()) {
                    Icon(stepIcon(status.stepName), contentDescription = status.stepDisplayName, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    status.stepDisplayName,
                    style = if (large) MaterialTheme.typography.bodySmall else MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            // a line of its own that may wrap: maps with oil, fuel, ... list several resources
            if (!compact && (line.isNotBlank() || folded)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (line.isNotBlank()) Text(line, style = if (large) MaterialTheme.typography.bodySmall else MaterialTheme.typography.labelMedium)
                    if (folded) AllResources(status.playerName, resources)
                }
            }
        }
    }
}

/** The mark in the header of a map with many resources: a tap lists them all, one a line. */
@Composable
private fun AllResources(player: String, resources: List<String>) {
    var open by remember { mutableStateOf(false) }
    Row(Modifier.clickable(onClickLabel = "show all resources") { open = true }, verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(16.dp))
        Text("Resources", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(start = 4.dp))
    }
    if (open) {
        AppDialog(title = "Resources of $player", onDismiss = { open = false }, buttons = { Button(onClick = { open = false }) { Text("OK") } }) {
            Text(resources.joinToString("\n"), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.verticalScroll(rememberScrollState()))
        }
    }
}
