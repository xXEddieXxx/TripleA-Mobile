package org.triplea.mobile.app.online

import org.triplea.mobile.protocol.GameInfoDto

/**
 * What the lobby list shows: games with a free seat ([open]), full ones waiting to start ([full]), [running] ones,
 * those whose name, scenario, map, creator or a player contains [query], of pace [pace] (a time control type; null: any), and
 * with [hidePassword] no password games.
 */
data class LobbyFilter(
    val open: Boolean = true,
    val full: Boolean = true,
    val running: Boolean = true,
    val query: String = "",
    val pace: String? = null,
    val hidePassword: Boolean = false,
) {
    /** How many filters differ from showing everything (the search not counted: it has its own field). */
    val active: Int get() = listOf(!open, !full, !running, pace != null, hidePassword).count { it }

    fun matches(game: GameInfoDto): Boolean {
        val kind = when {
            game.status == "running" -> running
            game.status != "lobby" -> false
            game.seats.any { it.kind == "OPEN" } -> open
            else -> full
        }
        val text = query.trim()
        return kind &&
            (text.isEmpty() || (listOfNotNull(game.title, game.gameName, game.mapName.replace('_', ' '), game.creator) + game.seats.mapNotNull { it.username }).any { it.contains(text, ignoreCase = true) }) &&
            (pace == null || game.timeControl?.type?.let { OLD_PACES[it] ?: it } == pace) &&
            !(hidePassword && game.visibility == "password")
    }

    private companion object {
        /** Older apps' pace types, which act as the new ones (see TimeControlDto). */
        val OLD_PACES = mapOf("blitz" to "live", "rapid" to "hours", "correspondence" to "daily")
    }
}
