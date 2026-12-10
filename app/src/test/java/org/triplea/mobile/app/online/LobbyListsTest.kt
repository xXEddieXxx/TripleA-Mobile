package org.triplea.mobile.app.online

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.triplea.mobile.protocol.GameInfoDto
import org.triplea.mobile.protocol.LobbyUpdate
import org.triplea.mobile.protocol.SeatDto

class LobbyListsTest {
    private fun game(id: String, status: String = "lobby", vararg holders: String, visibility: String = "public") = GameInfoDto(
        id, "minimap", "Minimap", status,
        holders.mapIndexed { i, name -> SeatDto("N$i", "HUMAN", name) } + SeatDto("Open", "OPEN"),
        0, 0, null, null, visibility = visibility,
    )

    @Test
    fun myGamesFollowTheSeatsAndDeletes() {
        val other = game("b", "lobby", "alice")
        // bob joins: the game comes into his list, newest lobby game first as the server sorts
        val joined = LobbyLists.mine(listOf(other), LobbyUpdate(game("a", "lobby", "alice", "bob")), "bob")
        assertEquals(listOf("a", "b"), joined.map { it.id })
        // it starts: replaced in place
        val started = LobbyLists.mine(joined, LobbyUpdate(game("a", "running", "alice", "bob")), "bob")
        assertEquals("running", started.first().status)
        // a running game he was not listed in yet goes on top, a finished one after the lobby games
        assertEquals(listOf("r", "a", "b"), LobbyLists.mine(joined, LobbyUpdate(game("r", "running", "bob")), "bob").map { it.id })
        assertEquals(listOf("a", "b", "f"), LobbyLists.mine(joined, LobbyUpdate(game("f", "finished", "bob")), "bob").map { it.id })
        // the creator gives his seat away: out of his list
        assertEquals(listOf("b"), LobbyLists.mine(started, LobbyUpdate(game("a", "running", "alice")), "bob").map { it.id })
        // deleted: out, also if the update still names him
        assertEquals(listOf("b"), LobbyLists.mine(joined, LobbyUpdate(game("a", "lobby", "alice", "bob"), deleted = true), "bob").map { it.id })
        // a game he is not in and does not list stays out
        assertEquals(listOf("b"), LobbyLists.mine(listOf(other), LobbyUpdate(game("c", "lobby", "carol")), "bob").map { it.id })
    }

    @Test
    fun theLobbyTabTakesLobbyGamesAndOnlyReplacesWatchableOnes() {
        val listed = listOf(game("w", "running", "carol"))
        // a new public lobby game comes in, after the running games
        val withNew = LobbyLists.lobby(listed, LobbyUpdate(game("a", "lobby", "alice")), "bob")
        assertEquals(listOf("w", "a"), withNew.map { it.id })
        // a watched game's turn passed: replaced; an unknown running game is not added (watching is the server's call)
        val turned = game("w", "running", "carol").copy(round = 2)
        assertEquals(2, LobbyLists.lobby(withNew, LobbyUpdate(turned), "bob").first().round)
        assertEquals(listOf("w", "a"), LobbyLists.lobby(withNew, LobbyUpdate(game("x", "running", "dave")), "bob").map { it.id })
        // bob's own game starts: GET /lobby never lists one's own running game
        val mineStarted = LobbyLists.lobby(withNew, LobbyUpdate(game("a", "running", "alice", "bob")), "bob")
        assertEquals(listOf("w"), mineStarted.map { it.id })
        // finished or deleted: gone
        assertEquals(listOf("a"), LobbyLists.lobby(withNew, LobbyUpdate(game("w", "finished", "carol")), "bob").map { it.id })
        assertEquals(listOf("w"), LobbyLists.lobby(withNew, LobbyUpdate(game("a"), deleted = true), "bob").map { it.id })
    }

    @Test
    fun onlyASeatGivenByTheCreatorIsAnInvitation() {
        val joined = game("a", "lobby", "alice", "bob")
        val invited = joined.copy(seats = joined.seats.map { if (it.username == "bob") it.copy(invited = true) else it })
        // a second seat bob took himself is not part of it: Decline keeps that one
        assertEquals(listOf("N1"), LobbyLists.invitedSeats(invited.copy(seats = invited.seats + SeatDto("Own", "HUMAN", "bob")), "bob"))
        assertEquals(true, LobbyLists.invites(invited, "bob"))
        assertEquals(false, LobbyLists.invites(invited, "alice"))
        assertEquals(false, LobbyLists.invites(joined, "bob"))
        assertEquals(false, LobbyLists.invites(invited.copy(status = "running"), "bob"))
    }

    @Test
    fun aLinkGameShowsInTheLobbyOnlyToItsSeatHolders() {
        // bob took a seat by code: listed
        val joined = LobbyLists.lobby(emptyList(), LobbyUpdate(game("l", "lobby", "alice", "bob", visibility = "link")), "bob")
        assertEquals(listOf("l"), joined.map { it.id })
        // he leaves: the server still sends him the update (without the code), the game goes from his lobby tab
        assertEquals(emptyList<String>(), LobbyLists.lobby(joined, LobbyUpdate(game("l", "lobby", "alice", visibility = "link")), "bob").map { it.id })
    }
}
