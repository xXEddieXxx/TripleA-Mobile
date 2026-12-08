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
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun ChatPanel(
    channel: String,
    me: String,
    modifier: Modifier = Modifier,
    quick: List<String> = emptyList(),
    title: String? = null,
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
        val openRules = LocalOpenRules.current
        val rulesButton = @Composable { modifier: Modifier ->
            TextButton(onClick = openRules, modifier = modifier.semantics { contentDescription = "chat rules" }) {
                Text("Rules", style = MaterialTheme.typography.labelMedium)
            }
        }
        if (title != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f).padding(start = 4.dp))
                rulesButton(Modifier)
            }
        }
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
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                quick.forEach { line -> AssistChip(onClick = { send(line) }, enabled = mutedText == null, label = { Text(line) }) }
            }
        }
        if (title == null) rulesButton(Modifier.align(Alignment.End))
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
            if (first) (if (onAvatar != null) Avatar(message.username, null, onAvatar, 28.dp) else Initial(message.username, 28.dp)) else Spacer(Modifier.width(28.dp))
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
