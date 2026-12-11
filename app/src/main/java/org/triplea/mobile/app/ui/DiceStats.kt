package org.triplea.mobile.app.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import games.strategy.engine.data.GameData
import games.strategy.engine.history.Renderable
import games.strategy.triplea.delegate.DiceRoll
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.triplea.mobile.app.game.GameSession
import org.triplea.mobile.app.render.ImageCache
import org.triplea.tree.DefaultMutableTreeNode

private const val TOTAL = "Total"

/** One player's dice so far: how often each value fell, the hits they gave and the hits that were to expect. */
internal class PlayerDice(val player: String, val counts: Map<Int, Int>, val hits: Int, val expectedHits: Double) {
    val rolls: Int get() = counts.values.sum()
    val average: Double get() = if (rolls == 0) 0.0 else counts.entries.sumOf { it.key * it.value }.toDouble() / rolls
}

/**
 * The dice of the game by player, the total first, as the desktop's "Show Dice Stats". They are read from the dice
 * rolls the history keeps, so every device of an online game and a loaded save show the same; random numbers the
 * history does not keep as a roll (the desktop's "other" pile) are not counted.
 */
internal fun diceStats(data: GameData): List<PlayerDice> = data.acquireReadLock().use {
    val rolls = LinkedHashMap<String, MutableList<DiceRoll>>()
    fun walk(node: DefaultMutableTreeNode) {
        ((node as? Renderable)?.renderingData as? DiceRoll)?.let { rolls.getOrPut(it.playerName ?: "Unknown") { ArrayList() } += it }
        node.childList().forEach(::walk)
    }
    walk(data.history.root)
    fun sum(player: String, of: List<DiceRoll>) = PlayerDice(
        player,
        // engine dice are 0 based
        of.flatMap { roll -> (0 until roll.size()).map { roll.getDie(it).value + 1 } }.groupingBy { it }.eachCount(),
        of.sumOf { it.hits },
        of.sumOf { it.expectedHits },
    )
    if (rolls.isEmpty()) emptyList() else listOf(sum(TOTAL, rolls.values.flatten())) + rolls.map { (player, of) -> sum(player, of) }
}

/** Game info's "Dice" tab: per player the number of dice, their average, hits against expected hits and every value's count. */
@Composable
internal fun DiceStatsView(session: GameSession, images: ImageCache?, modifier: Modifier = Modifier) {
    val stats by produceState<List<PlayerDice>?>(null, session) {
        value = withContext(Dispatchers.Default) { runCatching { diceStats(session.gameData) }.getOrDefault(emptyList()) }
    }
    Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val all = stats
        when {
            all == null -> LinearProgressIndicator(Modifier.fillMaxWidth())
            all.isEmpty() -> Text("No dice rolled yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            else -> {
                val values = 1..maxOf(session.gameData.diceSides, all.first().counts.keys.maxOrNull() ?: 0)
                all.forEach { PlayerDiceRows(it, values, images) }
            }
        }
    }
}

@Composable
private fun PlayerDiceRows(dice: PlayerDice, values: IntRange, images: ImageCache?) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (dice.player != TOTAL) {
                NationFlag(images, dice.player, 24.dp)
                Spacer(Modifier.width(8.dp))
            }
            Text(displayName(dice.player), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
        Text(
            String.format(Locale.US, "%d dice · average %.2f · %d hits, %.1f expected", dice.rolls, dice.average, dice.hits, dice.expectedHits),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            values.forEach { value ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Die(value, hit = false, size = 20)
                    Text("${dice.counts[value] ?: 0}", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
