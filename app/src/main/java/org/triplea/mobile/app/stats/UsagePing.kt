package org.triplea.mobile.app.stats

import android.content.Context
import androidx.core.content.edit
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.json.JSONObject
import org.triplea.mobile.app.AppSettings

/** The opt-out daily "the app was used" ping: platform and app version only, no identifier. */
object UsagePing {
    const val URL = "https://play.triplea-mobile.de/stats/ping"
    private const val PREFS = "usage"
    private const val TIMEOUT_MS = 10_000

    private val inFlight = AtomicBoolean(false)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    internal fun due(enabled: Boolean, lastDay: String?, today: String): Boolean = enabled && lastDay != today

    /** Sends at most one ping per local day, only while the setting is on; failures are silent and retried at the next start. */
    fun maybeSend(context: Context) {
        // a restart or rotation while a request is still running must not send a second ping
        if (!inFlight.compareAndSet(false, true)) return
        val app = context.applicationContext
        scope.launch {
            try {
                runCatching { send(app) }
            } finally {
                inFlight.set(false)
            }
        }
    }

    private fun send(app: Context) {
        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val today = LocalDate.now().toString()
        if (!due(AppSettings.current.usageStats, prefs.getString("usagePingDay", null), today)) return
        val version = app.packageManager.getPackageInfo(app.packageName, 0).versionName ?: "?"
        val body = JSONObject().put("platform", "android").put("appVersion", version).toString()
        val conn = URL(URL).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.connectTimeout = TIMEOUT_MS
            conn.readTimeout = TIMEOUT_MS
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json")
            // no device model or build in the default agent string
            conn.setRequestProperty("User-Agent", "TripleAMobile")
            // the user may have switched it off while the connection was being set up
            if (!AppSettings.current.usageStats) return
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            if (conn.responseCode in 200..299) prefs.edit { putString("usagePingDay", today) }
        } finally {
            conn.disconnect()
        }
    }
}
