package org.triplea.mobile.app.ui

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.animation.core.animate
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.abs
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.triplea.mobile.app.AppSettings
import org.triplea.mobile.app.online.Social
import org.triplea.mobile.protocol.ChatMessage

/**
 * The chat of [channel] (online mode): history, live messages, a text field and optional [quick]
 * messages. Long-pressing someone else's message offers Block and Report, and their profile with [onOpenProfile].
 * Without [rulesButton] the caller links the rules.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatPanel(
    channel: String,
    me: String,
    modifier: Modifier = Modifier,
    quick: List<String> = emptyList(),
    rulesButton: Boolean = true,
    onOpenProfile: ((String) -> kotlin.Unit)? = null,
) {
    val chats by Social.chat.collectAsState()
    val blocked by Social.blocked.collectAsState()
    val chatError by Social.chatError.collectAsState()
    val messages = chats[channel].orEmpty().filter { it.username !in blocked }
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var info by remember { mutableStateOf<String?>(null) }
    var chosen by remember { mutableStateOf<ChatMessage?>(null) }
    var reported by remember { mutableStateOf<ChatMessage?>(null) }
    val listState = rememberLazyListState()
    // muted: the input is off until the time passes; no server call needed to lift it
    val mutedUntil by Social.mutedUntil.collectAsState()
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    // a token refresh may have changed the mute: take it again
    val tokenChanges by AppSettings.tokens.changes.collectAsState()
    LaunchedEffect(tokenChanges) { Social.syncMute() }
    LaunchedEffect(mutedUntil) {
        mutedUntil?.let { delay((it - System.currentTimeMillis()).coerceAtLeast(0)) }
        now = System.currentTimeMillis()
    }
    val mutedText = mutedUntil?.takeIf { it > now }?.let { "You are muted until ${formatLocal(it)}" }

    /** Runs a blocking server call off the main thread; a failure becomes the error line, success shows [done] if given. */
    fun call(done: String? = null, block: () -> kotlin.Unit) {
        info = null
        scope.launch {
            error = withContext(Dispatchers.IO) { runCatching(block).exceptionOrNull()?.let { it.message ?: it.javaClass.simpleName } }
            if (error == null) info = done
        }
    }

    fun send(message: String) {
        val trimmed = message.trim()
        if (trimmed.isEmpty()) return
        if (Social.send(channel, trimmed.take(MAX_CHAT_CHARS))) text = "" else error = "Not connected to the chat"
    }

    LaunchedEffect(channel) { call { Social.loadHistory(channel); Social.loadBlocks() } }
    // the newest message, not the count: a capped list keeps its size when a new one arrives
    LaunchedEffect(messages.lastOrNull()?.id) { if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex) }

    Column(modifier) {
        if (messages.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("No messages yet – say hi", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else LazyColumn(state = listState, modifier = Modifier.weight(1f).fillMaxWidth()) {
            itemsIndexed(messages, key = { _, it -> it.id }) { index, message ->
                val previous = messages.getOrNull(index - 1)
                val newDay = previous == null || dayOf(previous.sentAt) != dayOf(message.sentAt)
                Column {
                    if (newDay) DaySeparator(message.sentAt)
                    ChatBubble(
                        message,
                        mine = message.username == me,
                        first = newDay || previous?.username != message.username,
                        onAvatar = onOpenProfile?.takeIf { message.username != DELETED_USER }?.let { open -> { open(message.username) } },
                    ) {
                        if (message.username != me && message.username != DELETED_USER) chosen = message
                    }
                }
            }
        }
        // a refused send belongs to its own channel; channel "" means the chat socket stopped
        (error ?: chatError?.takeIf { it.channel == channel || it.channel.isEmpty() }?.reason)?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        info?.let { Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall) }
        if (quick.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                quick.forEach { line -> AssistChip(onClick = { send(line) }, enabled = mutedText == null, label = { Text(line) }) }
            }
        }
        if (rulesButton) TextButton(onClick = LocalOpenRules.current, modifier = Modifier.align(Alignment.End).semantics { contentDescription = "chat rules" }) {
            Text("Rules", style = MaterialTheme.typography.labelMedium)
        }
        TextField(
            text,
            { text = it.take(MAX_CHAT_CHARS) },
            placeholder = { Text(mutedText ?: "Message") },
            enabled = mutedText == null,
            singleLine = true,
            shape = RoundedCornerShape(24.dp),
            colors = TextFieldDefaults.colors(
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
            ),
            trailingIcon = {
                IconButton(onClick = { send(text) }, enabled = text.isNotBlank() && mutedText == null) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "send")
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { send(text) }),
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        )
    }

    chosen?.let { message ->
        AppDialog(
            title = message.username,
            subtitle = message.text,
            onDismiss = { chosen = null },
            buttons = { TextButton(onClick = { chosen = null }) { Text("Cancel") } },
        ) {
            Column(Modifier.padding(horizontal = 20.dp)) {
                onOpenProfile?.let { open -> TextButton(onClick = { chosen = null; open(message.username) }) { Text("Profile") } }
                TextButton(onClick = {
                    chosen = null
                    call { Social.requireApi().block(message.username); Social.loadBlocks() }
                }) { Text("Block user") }
                TextButton(onClick = { reported = message; chosen = null }) { Text("Report") }
            }
        }
    }
    reported?.let { message ->
        ReportDialog(message.username, "message", chatMessageId = message.id, onDismiss = { reported = null })
    }
}

/** The height the game's chat opens with, and how much of the screen it takes pulled all the way up. */
private val CHAT_SHEET_HEIGHT = 400.dp
private const val CHAT_SHEET_FULL = 0.9f

/** With less room than this the title and the quick messages would squeeze out the text field. */
private val CHAT_SHEET_TIGHT = 280.dp

/** A flick of the handle faster than this goes on to the next height, however short it was. */
private val CHAT_SHEET_FLICK = 400.dp

/**
 * The drag of a chat's handle, for the game's chat and the lobby's alike: [height] follows the finger and on
 * release settles on the nearest of closed, [half] and [full]; a flick goes on to the next one in its direction.
 */
@Composable
internal fun Modifier.chatHandleDrag(height: MutableFloatState, half: Float, full: Float, onClosed: () -> kotlin.Unit = {}): Modifier {
    val flick = with(LocalDensity.current) { CHAT_SHEET_FLICK.toPx() }
    return draggable(
        rememberDraggableState { delta -> height.floatValue = (height.floatValue.coerceAtMost(full) - delta).coerceIn(0f, full) },
        Orientation.Vertical,
        onDragStopped = { velocity ->
            val stops = listOf(0f, half, full)
            val from = height.floatValue
            val target = when {
                velocity > flick -> stops.lastOrNull { it < from } ?: 0f
                velocity < -flick -> stops.firstOrNull { it > from } ?: full
                else -> stops.minBy { abs(it - from) }
            }
            animate(from, target) { value, _ -> height.floatValue = value }
            if (target == 0f) onClosed()
        },
    )
}

/**
 * The chat over the running game: the handle drags it taller, shorter or away, a tap on the handle or the arrow closes
 * it. The map around it stays in sight and in use.
 * Drawn in the game's own window, not a ModalBottomSheet: a sheet's window got no keyboard insets in the fullscreen
 * game, so its text field sat behind the keyboard; here imePadding lifts it above the keyboard.
 */
@Composable
internal fun GameChatSheet(channel: String, me: String, onClose: () -> kotlin.Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().imePadding()) {
        val density = LocalDensity.current
        // landscape with the keyboard open: every line but the messages and the text field makes room for them
        val tight = maxHeight < CHAT_SHEET_TIGHT
        val full = constraints.maxHeight * if (tight) 1f else CHAT_SHEET_FULL
        val half = with(density) { CHAT_SHEET_HEIGHT.toPx() }.coerceAtMost(full)
        val heightState = remember { mutableFloatStateOf(half) }
        val height by heightState
        // the keyboard or a rotation leaves less room; what was chosen comes back with the room
        val shown = height.coerceAtMost(full)
        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shadowElevation = 8.dp,
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(with(density) { shown.toDp() })
                // takes its own taps: none may reach the map under it
                .pointerInput(Unit) { detectTapGestures { } },
        ) {
            Column {
                Box(
                    Modifier.fillMaxWidth().height(32.dp)
                        .chatHandleDrag(heightState, half, full, onClose)
                        .clickable(interactionSource = null, indication = null, onClickLabel = "close chat", onClick = onClose)
                        .semantics { contentDescription = "chat handle, drag to resize" },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.size(width = 40.dp, height = 5.dp).background(MaterialTheme.colorScheme.outline, CircleShape))
                }
                if (!tight) Row(Modifier.padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Chat", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    IconButton(onClick = LocalOpenRules.current) {
                        Icon(Icons.Outlined.Info, contentDescription = "chat rules", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onClose) { Icon(Icons.Filled.ExpandMore, contentDescription = "close chat") }
                }
                ChatPanel(
                    channel = channel,
                    me = me,
                    // the game hides the system bars: a fixed bottom margin keeps the field clear of the gesture area
                    modifier = Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, bottom = if (tight) 4.dp else 24.dp),
                    quick = if (tight) emptyList() else listOf("Good luck", "Well played", "Thanks", "One moment"),
                    rulesButton = false,
                )
            }
        }
    }
}

/**
 * Others' messages in [channel] the user has not seen: newer than what was there when the screen opened, or than the
 * newest one while the chat is [open]. 0 until the history is loaded.
 */
@Composable
internal fun rememberUnread(channel: String, me: String, open: Boolean): Int {
    val chats by Social.chat.collectAsState()
    val blocked by Social.blocked.collectAsState()
    val messages = chats[channel].orEmpty().filter { it.username !in blocked }
    val last = messages.lastOrNull()?.id
    var readUpTo by remember(channel) { mutableStateOf<Long?>(null) }
    LaunchedEffect(channel) {
        withContext(Dispatchers.IO) { runCatching { Social.loadHistory(channel) } }
        readUpTo = Social.chat.value[channel]?.lastOrNull()?.id ?: 0L
    }
    LaunchedEffect(open, last) { if (open) readUpTo = last ?: 0L }
    return readUpTo?.let { read -> messages.count { it.id > read && it.username != me } } ?: 0
}

/**
 * One message as a bubble: the user's own on the right, others' on the left with their initial and name on the [first]
 * of a run from the same sender. A long press runs [onLongPress].
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatBubble(message: ChatMessage, mine: Boolean, first: Boolean, onAvatar: (() -> kotlin.Unit)?, onLongPress: () -> kotlin.Unit) {
    Row(
        Modifier.fillMaxWidth().padding(top = if (first) 6.dp else 2.dp),
        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom,
    ) {
        if (!mine) {
            when {
                !first -> Spacer(Modifier.width(28.dp))
                onAvatar != null -> Avatar(message.username, null, onAvatar, 28.dp)
                // no account behind that name
                message.username == DELETED_USER -> Initial(message.username, 28.dp)
                else -> UserIcon(message.username, null, 28.dp)
            }
            Spacer(Modifier.width(6.dp))
        }
        Column(Modifier.fillMaxWidth(0.8f), horizontalAlignment = if (mine) Alignment.End else Alignment.Start) {
            if (first && !mine) {
                Text(message.username, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp))
            }
            Surface(
                color = if (mine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.combinedClickable(onClick = {}, onLongClick = onLongPress),
            ) {
                Column(Modifier.padding(horizontal = 10.dp, vertical = 5.dp), horizontalAlignment = Alignment.End) {
                    Text(message.text, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        DateFormat.format("HH:mm", message.sentAt).toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    )
                }
            }
        }
    }
}

private fun dayOf(epochMs: Long) = Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).toLocalDate()

/** "Today", "Yesterday" or the date, centred between the messages of different days. */
@Composable
private fun DaySeparator(epochMs: Long) {
    val today = LocalDate.now()
    val label = when (dayOf(epochMs)) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> DateFormat.format("d MMM yyyy", epochMs).toString()
    }
    Text(
        label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
    )
}

internal fun formatLocal(epochMs: Long): String = DateFormat.format("d MMM yyyy HH:mm", epochMs).toString()

private const val MAX_CHAT_CHARS = 500

/** The server's author name for messages of deleted accounts: nobody left to block or report. */
private const val DELETED_USER = "deleted user"
