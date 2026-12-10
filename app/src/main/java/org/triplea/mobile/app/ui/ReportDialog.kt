package org.triplea.mobile.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.triplea.mobile.app.online.Social

private val CATEGORIES = listOf(
    "harassment" to "Insult or harassment",
    "spam" to "Spam",
    "name" to "Inappropriate name",
    "cheating" to "Cheating or unfair play",
    "other" to "Other",
)

/**
 * Report [username]: a category, optional text and Send. [target] is `message` (with [chatMessageId]), `name` or `status`
 * (the dialog offers both, [target] is the one preselected) or `game` (with [gameId]). The server's refusal, such as
 * "already reported", stays in the dialog; [onDismiss] runs on cancel and after a sent report.
 */
@Composable
fun ReportDialog(username: String, target: String, chatMessageId: Long? = null, gameId: String? = null, onDismiss: () -> kotlin.Unit) {
    val scope = rememberCoroutineScope()
    var category by remember { mutableStateOf(if (target == "name") "name" else "harassment") }
    var what by remember { mutableStateOf(target) }
    var reason by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var sending by remember { mutableStateOf(false) }
    AppDialog(
        title = "Report $username",
        onDismiss = onDismiss,
        buttons = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
            Button(enabled = !sending, onClick = {
                sending = true
                error = null
                scope.launch {
                    val failure = withContext(Dispatchers.IO) {
                        runCatching {
                            Social.requireApi().report(username, reason.trim().take(1000), chatMessageId, category, what, gameId)
                        }.exceptionOrNull()
                    }
                    sending = false
                    if (failure == null) onDismiss() else error = failure.message ?: failure.javaClass.simpleName
                }
            }) { Text("Send report") }
        },
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            if (target == "name" || target == "status") {
                Row {
                    listOf("name" to "Name", "status" to "Status").forEach { (value, label) ->
                        FilterChip(what == value, { what = value }, label = { Text(label) }, modifier = Modifier.padding(end = 8.dp))
                    }
                }
            }
            CATEGORIES.forEach { (value, label) ->
                Row(
                    Modifier.fillMaxWidth().selectable(category == value, role = Role.RadioButton) { category = value },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(category == value, onClick = null)
                    Text(label, Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp))
                }
            }
            OutlinedTextField(
                reason,
                { reason = it.take(1000) },
                label = { Text("Details (optional)") },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        }
    }
}
