package org.triplea.mobile.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.triplea.mobile.app.online.Social

/** Shown instead of the Online tabs while a moderator's name reset is pending; [onSubmit] gets the new name. */
@Composable
fun RenameScreen(enabled: Boolean, onSubmit: (String) -> kotlin.Unit) {
    var name by remember { mutableStateOf("") }
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 16.dp)) {
        Text("A moderator reset your name. Please choose a new one.", style = MaterialTheme.typography.bodyLarge)
        OutlinedTextField(
            name,
            // the server's rule for names: letters, digits and _, 3 to 20
            { name = it.filter { c -> c.isLetterOrDigit() || c == '_' }.take(20) },
            label = { Text("New username") },
            singleLine = true,
            keyboardOptions = usernameKeyboard,
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        )
        Button(enabled = enabled && name.length >= 3, onClick = { onSubmit(name) }) { Text("Continue") }
    }
}

/** The latest warning or mute notice, once: the rule it names, the moderator's note and for a mute its end. */
@Composable
fun ModerationDialog() {
    val notice by Social.moderation.collectAsState()
    val n = notice ?: return
    AppDialog(
        title = if (n.kind == "mute") "You are muted" else "Warning",
        onDismiss = Social::dismissNotice,
        buttons = { TextButton(onClick = Social::dismissNotice) { Text("OK") } },
    ) {
        Column(Modifier.padding(horizontal = 20.dp)) {
            n.rule?.let { Text("Rule $it: ${CHAT_RULES.getOrElse(it - 1) { "" }}") }
            n.note?.takeIf { it.isNotBlank() }?.let { Text(it, Modifier.padding(top = 8.dp)) }
            if (n.kind == "mute") n.until?.let { Text("until ${formatLocal(it)}", Modifier.padding(top = 8.dp)) }
        }
    }
}
