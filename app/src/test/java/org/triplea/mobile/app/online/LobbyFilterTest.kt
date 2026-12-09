package org.triplea.mobile.app.online

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.triplea.mobile.protocol.GameInfoDto
import org.triplea.mobile.protocol.SeatDto
import org.triplea.mobile.protocol.TimeControlDto

class LobbyFilterTest {
    private fun game(id: String, status: String, openSeat: Boolean, visibility: String = "public", pace: String? = null) = GameInfoDto(
        id, "world_war_ii_classic", "Classic", status,
        listOf(SeatDto("Russians", "HUMAN", "alice"), if (openSeat) SeatDto("Germans", "OPEN") else SeatDto("Germans", "HUMAN", "bob")),
        0, 0, null, null, visibility = visibility, timeControl = pace?.let { TimeControlDto(it) },
    )

    private val open = game("open", "lobby", openSeat = true, pace = "daily")
    private val full = game("full", "lobby", openSeat = false, visibility = "password").copy(creator = "bob")
    private val running = game("running", "running", openSeat = false, pace = "live")
    private val oldDaily = game("old", "lobby", openSeat = true, pace = "correspondence")
    private val all = listOf(open, full, running, game("done", "finished", openSeat = false), oldDaily)

    private fun shown(filter: LobbyFilter) = all.filter(filter::matches).map { it.id }

    @Test
    fun kindsPaceSearchAndPasswordCombine() {
        assertEquals(listOf("open", "full", "running", "old"), shown(LobbyFilter()))
        assertEquals(listOf("full", "running"), shown(LobbyFilter(open = false)))
        // an older app's correspondence game is a daily one
        assertEquals(listOf("open", "old"), shown(LobbyFilter(pace = "daily")))
        assertEquals(listOf("open", "running", "old"), shown(LobbyFilter(hidePassword = true)))
        // the map name is searched with spaces for its underscores, any case
        assertEquals(listOf("open", "full", "running", "old"), shown(LobbyFilter(query = " war ii ")))
        assertEquals(emptyList<String>(), shown(LobbyFilter(query = "napoleon")))
        // the creator and the players are searched too ("alice" sits in every game), and the game's name
        // bob created "full" and sits in "full" and "running"
        assertEquals(listOf("full", "running"), shown(LobbyFilter(query = "BOB")))
        assertEquals(listOf("open", "full", "running", "old"), shown(LobbyFilter(query = "alice")))
        assertEquals(listOf("titled"), listOf(game("titled", "lobby", openSeat = true).copy(title = "Beginners welcome")).filter(LobbyFilter(query = "beginners")::matches).map { it.id })
        assertEquals(0, LobbyFilter(query = "x").active)
        assertEquals(2, LobbyFilter(open = false, pace = "live").active)
    }
}
