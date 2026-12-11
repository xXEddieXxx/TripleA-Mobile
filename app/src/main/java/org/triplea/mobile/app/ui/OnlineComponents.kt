package org.triplea.mobile.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.TextButton
import androidx.compose.ui.semantics.contentDescription
import org.triplea.mobile.app.online.UserIcons
import org.triplea.mobile.online.client.ServerApi
import org.triplea.mobile.protocol.ActivePlayersDto
import org.triplea.mobile.protocol.GameInfoDto
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.triplea.mobile.MobileEngine
import java.nio.file.Path

// The online screens' shared look, built from the friends list: round avatars with a status dot,
// small upper-case section headings, and icons with a number instead of sentences.

internal val ONLINE_DOT = Color(0xFF3EC46D)
internal val PLAYING_DOT = Color(0xFFF0B429)
internal val OFFLINE_DOT = Color(0xFF6B6873)
private val AVATAR_COLORS = listOf(Color(0xFF5B4B8A), Color(0xFF2F6F8F), Color(0xFF8A5A2F), Color(0xFF3B5A3B), Color(0xFF8F2F5A), Color(0xFF2F7F75))

/** A map's folder name for display: "the_pact_of_steel" becomes "The Pact Of Steel", "world_war_ii_classic" "World War II Classic". */
internal fun mapTitle(mapName: String) = displayName(mapName).split(' ').joinToString(" ") { word ->
    if (ROMAN_NUMERAL.matches(word)) word.uppercase() else word.replaceFirstChar(Char::uppercaseChar)
}

private val ROMAN_NUMERAL = Regex("[ivx]+", RegexOption.IGNORE_CASE)

/** Whether two map names mean the same map, as the engine and the map listing match them (case, spaces, `_` and `-` ignored). */
internal fun sameMap(a: String, b: String) =
    org.triplea.mobile.app.maps.MapEntry.normalizeName(a) == org.triplea.mobile.app.maps.MapEntry.normalizeName(b)

internal fun avatarColor(username: String) = AVATAR_COLORS[Math.floorMod(username.hashCode(), AVATAR_COLORS.size)]

/** The user's initial on a colour picked from the name. */
@Composable
internal fun Initial(username: String, size: Dp, modifier: Modifier = Modifier) {
    Box(modifier.size(size).background(avatarColor(username), CircleShape), contentAlignment = Alignment.Center) {
        Text(
            username.take(1).uppercase(),
            color = Color.White,
            style = if (size >= 32.dp) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelSmall,
        )
    }
}

/** The icon every account has until it picks one (the server's column default). */
private const val DEFAULT_ICON = "emblem:default"

/**
 * The account's [icon]; null where the server sent only the name: [UserIcons] then asks for it. The default emblem, or an
 * icon not known (yet), keeps the coloured initial.
 */
@Composable
internal fun UserIcon(username: String, icon: String?, size: Dp, modifier: Modifier = Modifier) {
    val known by UserIcons.icons.collectAsState()
    if (icon == null) LaunchedEffect(username) { UserIcons.want(username) }
    val shown = icon ?: known[username.lowercase()]
    if (shown != null && shown != DEFAULT_ICON) Box(modifier) { ProfileIcon(shown, username, size) } else Initial(username, size, modifier)
}

/** The initial with the status dot at the bottom right (none for a null [dot]); a tap runs [onClick] (the profile). */
@Composable
internal fun Avatar(username: String, dot: Color?, onClick: () -> kotlin.Unit, size: Dp = 40.dp, icon: String? = null) {
    Box(Modifier.size(size).clickable(onClickLabel = "profile of $username", onClick = onClick)) {
        UserIcon(username, icon, size)
        if (dot != null) {
            Box(
                Modifier.align(Alignment.BottomEnd).size(13.dp)
                    .border(2.dp, MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape)
                    .padding(2.dp).background(dot, CircleShape),
            )
        }
    }
}

@Composable
internal fun RowScope.NameAndStatus(name: String, status: String) {
    Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
        Text(name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** A section heading in small capitals, as in the friends list ("ONLINE · 3"). */
@Composable
internal fun Heading(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(start = 4.dp, top = 10.dp, bottom = 2.dp),
    )
}

/** An icon and a short value on a soft pill: a clock, "3/5" players, a round. [strong] marks what needs the user, [free] (green) a free or ready seat. */
@Composable
internal fun StatusPill(text: String, icon: ImageVector?, modifier: Modifier = Modifier, strong: Boolean = false, warning: Boolean = false, free: Boolean = false) {
    val container = when {
        free -> FREE_SEAT.copy(alpha = 0.22f)
        warning -> MaterialTheme.colorScheme.errorContainer
        strong -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val content = when {
        free -> MaterialTheme.colorScheme.onSurface
        warning -> MaterialTheme.colorScheme.onErrorContainer
        strong -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(color = container, contentColor = content, shape = RoundedCornerShape(50), modifier = modifier) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) Icon(icon, contentDescription = null, modifier = Modifier.size(15.dp).padding(end = 3.dp))
            Text(text, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}

/** An (i) button that shows [text] in a dialog: the explanation stays one tap away instead of on the screen. */
@Composable
internal fun InfoButton(title: String, text: String) = InfoButton(title, AnnotatedString(text))

/** [text] may carry headings: several things explained in one dialog. */
@Composable
internal fun InfoButton(title: String, text: AnnotatedString) {
    var open by remember { mutableStateOf(false) }
    IconButton(onClick = { open = true }) {
        Icon(Icons.Outlined.Info, contentDescription = "about $title", tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (open) {
        AppDialog(title = title, onDismiss = { open = false }, buttons = { Button(onClick = { open = false }) { Text("OK") } }) {
            Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 20.dp))
        }
    }
}

/** An empty list: a big icon, one line and at most one button. */
@Composable
internal fun EmptyState(icon: ImageVector, text: String, modifier: Modifier = Modifier, action: String? = null, onAction: () -> kotlin.Unit = {}) {
    Column(modifier.fillMaxWidth().padding(vertical = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(56.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp, bottom = 12.dp),
        )
        if (action != null) FilledTonalButton(onClick = onAction) { Text(action) }
    }
}

/** A big number with an icon and a one-word label: the profile's stats. */
@Composable
internal fun StatTile(icon: ImageVector, value: String, label: String, modifier: Modifier = Modifier, hint: String? = null) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = RoundedCornerShape(12.dp), modifier = modifier.semantics(mergeDescendants = true) {}) {
        Column(Modifier.padding(vertical = 10.dp, horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            hint?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1) }
        }
    }
}

/** A rating change as the profile and the result dialog show it: "+12", "−8" (a real minus sign). */
internal fun ratingDelta(change: Int): String = if (change < 0) "−${-change}" else "+$change"

/** Under this many rated games a rating is provisional (K is 40 for them). */
internal const val PROVISIONAL_GAMES = 20

/** Rated games a player needs to appear on the leaderboard. */
internal const val LEADERBOARD_MIN_GAMES = 5

/** The preview picture of every map installed here, by map name; empty while loading. */
@Composable
internal fun rememberMapPreviews(): Map<String, Path?> {
    val previews by produceState(emptyMap<String, Path?>()) {
        value = withContext(Dispatchers.IO) {
            runCatching { groupByMap(MobileEngine.listInstalledGames()).associate { it.mapName to it.previewFile } }.getOrDefault(emptyMap())
        }
    }
    return previews
}

/** The map's preview picture, or a map icon when the map is not installed here. */
@Composable
internal fun MapThumb(preview: Path?, size: Dp = 56.dp) {
    PreviewImage(rememberPreview(preview, 160), Modifier.size(size))
}

/** The top bar's active players: a person with a green dot and the count; a tap opens the list. */
@Composable
internal fun ActivePlayersIndicator(total: Int, onClick: () -> kotlin.Unit) {
    Row(
        Modifier.clickable(onClickLabel = "show active players", onClick = onClick).padding(horizontal = 8.dp, vertical = 6.dp)
            .semantics { contentDescription = "$total active players" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            Icon(Icons.Filled.Person, contentDescription = null, Modifier.size(22.dp))
            Box(Modifier.align(Alignment.BottomEnd).size(9.dp).background(ONLINE_DOT, CircleShape))
        }
        Text("$total", Modifier.padding(start = 4.dp), style = MaterialTheme.typography.labelLarge)
    }
}

/** "Active players": who was seen in the last hour or is online; [onAdd] is offered for players who are no friends and have no request yet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ActivePlayersSheet(
    active: ActivePlayersDto,
    known: Set<String>,
    enabled: Boolean,
    onAdd: (String) -> kotlin.Unit,
    onProfile: (String) -> kotlin.Unit,
    onDismiss: () -> kotlin.Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Text("Active players", Modifier.padding(horizontal = 16.dp, vertical = 4.dp), style = MaterialTheme.typography.titleMedium)
        if (active.total > active.players.size) {
            Text("${active.players.size} of ${active.total} shown", Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        LazyColumn(Modifier.padding(bottom = 16.dp)) {
            items(active.players, key = { it.username }) { player ->
                Row(Modifier.fillMaxWidth().clickable { onProfile(player.username) }.padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Avatar(player.username, if (player.online) ONLINE_DOT else OFFLINE_DOT, { onProfile(player.username) }, icon = player.icon)
                    NameAndStatus(player.username, if (player.online) "online" else "active in the last hour")
                    if (player.username !in known) TextButton(onClick = { onAdd(player.username) }, enabled = enabled) { Text("Add friend") }
                }
            }
        }
    }
}

/** A free seat's green: readable on the light and the dark theme. */
internal val FREE_SEAT = Color(0xFF2E9E5B)

/**
 * Whether another human to move has closed the app: live [Social.presence] once a Presence came, else what the
 * server knew when it sent [turn].
 */
internal fun isAway(turn: org.triplea.mobile.protocol.TurnInfoDto, me: String, presence: Map<String, Boolean>): Boolean {
    val name = turn.username?.takeIf { !turn.ai && it != me } ?: return false
    return presence[name]?.not() ?: turn.away
}

/** The password lengths the server accepts for a password game. */
internal val GAME_PASSWORD_LENGTH = 4..64

// shortcut: in memory, so after a restart the password is asked once more (the server still knows the unlock); fine for a lobby
/** Password games this app unlocked: joining and watching them asks no more. */
internal val unlockedGames: MutableSet<String> = java.util.concurrent.ConcurrentHashMap.newKeySet()

/**
 * Runs [call] on password game [id]; a failure forgets its unlock (the creator may have set a new password, which
 * drops every unlock), so the next try asks for the password again.
 */
internal fun <T> forgettingUnlock(id: String, call: () -> T): T =
    try {
        call()
    } catch (e: Exception) {
        unlockedGames -= id
        throw e
    }

/** Takes seat [nation] of [game]; for a password game see [forgettingUnlock]. */
internal fun joinOrForget(server: ServerApi, game: GameInfoDto, nation: String): GameInfoDto =
    if (game.visibility == "password") forgettingUnlock(game.id) { server.join(game.id, nation) } else server.join(game.id, nation, game.inviteCode)

/**
 * Asks for a game password: [title] and [action] say what it is for (unlocking a game or setting its password); a
 * new one ([checkLength]) must have [GAME_PASSWORD_LENGTH] characters.
 */
@Composable
internal fun GamePasswordDialog(title: String, action: String, checkLength: Boolean, onDismiss: () -> kotlin.Unit, onSubmit: (String) -> kotlin.Unit) {
    var password by remember { mutableStateOf("") }
    val ok = if (checkLength) password.length in GAME_PASSWORD_LENGTH else password.isNotEmpty()
    AppDialog(
        title = title,
        subtitle = if (checkLength) "${GAME_PASSWORD_LENGTH.first} to ${GAME_PASSWORD_LENGTH.last} characters" else null,
        onDismiss = onDismiss,
        buttons = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
            Button(enabled = ok, onClick = { onSubmit(password) }) { Text(action) }
        },
    ) {
        Column(Modifier.padding(horizontal = 20.dp)) { PasswordField("Password", password) { password = it.take(GAME_PASSWORD_LENGTH.last) } }
    }
}
