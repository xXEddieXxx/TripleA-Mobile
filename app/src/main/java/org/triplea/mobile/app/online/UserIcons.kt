package org.triplea.mobile.app.online

import android.os.SystemClock
import kotlin.concurrent.thread
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.triplea.mobile.app.AppSettings
import org.triplea.mobile.online.client.ServerException

/**
 * The profile icons of users by name (lower case), for every place that shows a name the server sent without its icon:
 * chat, seats, the account screen. Icons are public, so the cache outlives a logout.
 */
object UserIcons {
    private val _icons = MutableStateFlow<Map<String, String>>(emptyMap())
    val icons = _icons.asStateFlow()

    /** When each name was last asked for (elapsed ms). */
    private val asked = HashMap<String, Long>()

    /** The names of the request that is still collecting; null: none. */
    private var collecting: MutableSet<String>? = null

    /** Icons by username as the server just sent them: a profile, the friends, the active players or [want]'s answer. */
    fun put(icons: Map<String, String>) = _icons.update { it + icons.mapKeys { (name, _) -> name.lowercase() } }

    /**
     * Asks the server for [username]'s icon unless that was done in the last [FRESH_MS]. Names wanted within [COLLECT_MS]
     * (a chat that opens) go into one request.
     */
    @Synchronized
    fun want(username: String) {
        val name = username.lowercase()
        val now = SystemClock.elapsedRealtime()
        if (asked[name]?.let { now - it < FRESH_MS } == true) return
        asked[name] = now
        collecting?.let { it += name; return }
        val batch = hashSetOf(name).also { collecting = it }
        thread(isDaemon = true, name = "user-icons") {
            Thread.sleep(COLLECT_MS)
            val names = synchronized(this) { collecting = null; batch.toList() }
            names.chunked(NAMES_PER_REQUEST).forEach(::load)
        }
    }

    private fun load(names: List<String>) {
        runCatching { OnlineApi.forUrl(AppSettings.current.serverUrl).icons(names) }
            .onSuccess(::put)
            // no network or no login: the next showing asks again; a server without the route (404) is left alone
            .onFailure { e -> if ((e as? ServerException)?.status != 404) synchronized(this) { names.forEach(asked::remove) } }
    }

    private const val FRESH_MS = 5 * 60_000L
    private const val COLLECT_MS = 100L

    /** The server answers this many names per request. */
    private const val NAMES_PER_REQUEST = 50
}
