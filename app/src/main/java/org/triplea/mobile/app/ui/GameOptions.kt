package org.triplea.mobile.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import games.strategy.engine.data.GameData
import games.strategy.engine.data.properties.BooleanProperty
import games.strategy.engine.data.properties.IEditableProperty
import games.strategy.engine.data.properties.NumberProperty
import games.strategy.engine.data.properties.StringProperty

/**
 * The game options of the desktop "Game Options" dialog: every editable property of the game
 * XML (bids, Low Luck, tech, victory conditions, ...) with a control matching its type. Values
 * are written straight into the game data, so the engine starts with them.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameOptionsScreen(data: GameData, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Game options") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "back") }
                },
            )
        },
    ) { padding ->
        GameOptionsList(data, readOnly = false, Modifier.padding(padding))
    }
}

/**
 * The options of [data]; [readOnly] shows them without controls (the lobby: only the host changes them).
 * [header] scrolls along above them.
 */
@Composable
fun GameOptionsList(
    data: GameData,
    readOnly: Boolean,
    modifier: Modifier = Modifier,
    hint: String? = if (readOnly) null else "The rules of this game as the desktop client offers them. The map's defaults are set; changes apply to the new game only.",
    header: (@Composable () -> Unit)? = null,
) {
    // A map that declares an option twice (Suez Crisis, NWO Eastern Front) lists it twice; the LazyColumn keys must be unique.
    val properties = remember(data) { data.properties.editableProperties.distinct() }
    val bids = remember(properties) { properties.filter { it.name.endsWith(" bid", ignoreCase = true) } }
    val others = remember(properties) { properties.filterNot { it.name.endsWith(" bid", ignoreCase = true) } }
    run {
        LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
            if (header != null) item { header() }
            if (hint != null) item {
                Text(
                    hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }
            if (properties.isEmpty()) {
                item { Text("This game has no adjustable options.", style = MaterialTheme.typography.bodyMedium) }
            }
            if (bids.isNotEmpty()) {
                item { SectionTitle("Bids (PUs a nation may spend before round 1; 0 = no bid)") }
                items(bids, key = { it.name }) { PropertyRow(it, readOnly) }
                item { HorizontalDivider(Modifier.padding(vertical = 8.dp)) }
            }
            if (others.isNotEmpty()) {
                item { SectionTitle("Rules") }
                items(others, key = { it.name }) { PropertyRow(it, readOnly) }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 6.dp, bottom = 2.dp))
}

@Composable
private fun PropertyRow(property: IEditableProperty<*>, readOnly: Boolean) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(property.name, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            val description = property.description?.takeIf { it.isNotBlank() && it != property.name }
            if (description != null) {
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
        }
        when (property) {
            is BooleanProperty -> {
                var value by remember(property) { mutableStateOf(property.value) }
                Switch(checked = value, enabled = !readOnly, onCheckedChange = { value = it; property.value = it })
            }
            is NumberProperty -> {
                var value by remember(property) { mutableIntStateOf(property.value) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { if (value > property.min) { value -= 1; property.value = value } }, enabled = !readOnly && value > property.min) {
                        Icon(Icons.Filled.Remove, contentDescription = "less")
                    }
                    Text(value.toString(), style = MaterialTheme.typography.titleMedium, modifier = Modifier.width(36.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    IconButton(onClick = { if (value < property.max) { value += 1; property.value = value } }, enabled = !readOnly && value < property.max) {
                        Icon(Icons.Filled.Add, contentDescription = "more")
                    }
                    if (!readOnly && property.max - property.min >= 20) {
                        TextButton(onClick = {
                            value = (value + 10).coerceAtMost(property.max)
                            property.value = value
                        }) { Text("+10") }
                    }
                }
            }
            is StringProperty -> {
                var value by remember(property) { mutableStateOf(property.value ?: "") }
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it; if (property.validate(it)) property.value = it },
                    singleLine = true,
                    readOnly = readOnly,
                    modifier = Modifier.width(150.dp),
                )
            }
            else -> Text(property.value?.toString() ?: "", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Suppress("unused")
private val unusedArrangement = Arrangement.Top

/** The rules of an online game: the host edits and applies them ([applyBlocked]: why that is not possible now), everyone else sees them. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnlineRulesPage(data: GameData, editable: Boolean, applyBlocked: String?, onBack: () -> Unit, onApply: (Map<String, String>) -> Unit) {
    BackHandler(onBack = onBack)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Rules") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "back") } },
                actions = { if (editable) TextButton(onClick = { onApply(changedRules(data)) }, enabled = applyBlocked == null) { Text("Apply") } },
            )
        },
    ) { padding ->
        GameOptionsList(
            data, readOnly = !editable, Modifier.padding(padding),
            hint = if (editable) applyBlocked ?: "Apply saves them for everyone; everyone's Ready is reset." else null,
        )
    }
}
