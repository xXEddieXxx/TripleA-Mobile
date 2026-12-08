package org.triplea.mobile.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.nio.file.Path
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.triplea.map.game.notes.GameNotes
import org.triplea.mobile.MobileEngine
import org.triplea.mobile.app.game.ReplaySession
import org.triplea.mobile.app.render.ImageCache

/** A parsed game for the details page: the engine data (as a session without a running game), notes and unit stats. */
class GameDetails(val session: ReplaySession, val notes: String, val notesBaseUrl: String?, val units: Map<games.strategy.engine.data.GamePlayer, List<UnitStatsEntry>>)

/** Parses [xml] off the main thread; throws when the game or its map cannot be read. */
suspend fun loadGameDetails(xml: Path): GameDetails = withContext(Dispatchers.IO) {
    val data = MobileEngine.parseGame(xml).orElse(null) ?: throw IllegalStateException("Could not read $xml")
    val session = ReplaySession(data)
    val notes = runCatching { GameNotes.loadGameNotes(xml) }.getOrNull().orEmpty()
    // the desktop resolves notes <img> against <content root>/doc/images, the root being the polygons folder
    val base = session.resourceLoader.optionalResource("polygons.txt")
        .map { it.parent.resolve("doc").resolve("images").toUri().toString().trimEnd('/') + "/" }.orElse(null)
    // unitStatsByPlayer takes the engine read lock itself
    GameDetails(session, notes, base, unitStatsByPlayer(session))
}

/** What the lobby shows of a game before it starts: the map's notes, its rules (read-only) and the unit overview. */
@Composable
fun GameDetailsPage(details: GameDetails, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val images = remember(details) { ImageCache(details.session.resourceLoader) }
    DisposableEffect(images) { onDispose { images.close() } }
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            Row(Modifier.fillMaxWidth().padding(start = 4.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "back") }
                Text(details.session.gameData.gameName, style = MaterialTheme.typography.titleMedium)
            }
            val tabs = listOf("Notes", "Rules", "Units")
            var tab by rememberSaveable { mutableStateOf(if (details.notes.isBlank()) "Rules" else "Notes") }
            PrimaryTabRow(selectedTabIndex = tabs.indexOf(tab)) {
                tabs.forEach { label -> Tab(selected = tab == label, onClick = { tab = label }, text = { Text(label, maxLines = 1) }) }
            }
            when (tab) {
                "Notes" -> if (details.notes.isBlank()) {
                    Text("This map has no game notes.", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(16.dp))
                } else {
                    GameNotesView(details.notes, details.notesBaseUrl, Modifier.fillMaxWidth().weight(1f))
                }
                "Rules" -> GameOptionsList(details.session.gameData, readOnly = true)
                else -> UnitStatsList(details.units, images, "")
            }
        }
    }
}
