package org.triplea.mobile.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri

/** The chat rules, in order; a warning quotes one as "Rule N: <text>" (N is the index plus one). */
val CHAT_RULES: List<String> = listOf(
    "Be respectful: no insults, harassment, threats or hate speech.",
    "No spam or advertising.",
    "No sexual or violent content, nothing illegal.",
    "No sharing other people's personal data.",
    "Inappropriate names are treated like chat messages.",
    "Play fair: no abuse of bugs, no deliberately abandoning games to harm others.",
    "Follow the moderators' instructions; appeals by e-mail.",
)

/** Opens the rules screen; provided by the navigation so the chat panels and the registration form need no callback. */
val LocalOpenRules = staticCompositionLocalOf<() -> Unit> { {} }

/** Opens the terms of use; like [LocalOpenRules]. */
val LocalOpenTerms = staticCompositionLocalOf<() -> Unit> { {} }

private const val SANCTIONS =
    "Breaking a rule leads to a warning, then a mute (1 hour, 24 hours), then a ban (7 days, then permanent); serious cases can skip steps."
internal const val SUPPORT_EMAIL = "support@triplea-mobile.de"

/** The rules of the online chat and game. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RulesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Rules") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "back") } },
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CHAT_RULES.forEachIndexed { i, rule -> Row { Text("${i + 1}.  "); Text(rule) } }
            Text(SANCTIONS, modifier = Modifier.padding(top = 8.dp))
            Row {
                Text("Appeals: ")
                Text(
                    SUPPORT_EMAIL,
                    color = MaterialTheme.colorScheme.primary,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier.clickable {
                        runCatching { context.startActivity(Intent(Intent.ACTION_SENDTO, "mailto:$SUPPORT_EMAIL".toUri())) }.onFailure {
                            // no mail app: hand the address over through the clipboard
                            context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("E-mail", SUPPORT_EMAIL))
                            Toast.makeText(context, "Address copied", Toast.LENGTH_SHORT).show()
                        }
                    },
                )
            }
        }
    }
}
