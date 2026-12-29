package org.triplea.mobile.app.online

import org.triplea.mobile.protocol.EndOfferDto
import org.triplea.mobile.protocol.GameInfoDto
import org.triplea.mobile.protocol.LobbyUpdate

/**
 * How a [LobbyUpdate] changes the Online screen's two lists without asking the server again: the same games as the
 * next GET /games and GET /lobby would show. A new game goes where the server sorts it (running games first, then
 * lobby games, newest first); a game whose status changes keeps its place until the next reload.
 */
internal object LobbyLists {
    /** "My games" (GET /games): every game [me] holds a seat in, whatever its status. */
    fun mine(list: List<GameInfoDto>, update: LobbyUpdate, me: String): List<GameInfoDto> {
        val game = update.game
        return upsert(list, game, keep = !update.deleted && game.holds(me), insert = true)
    }

    /**
     * The lobby tab (GET /lobby): lobby games [me] may see, and running games [me] may watch, which are never
     * [me]'s own. A link game shows only to its seat holders (a leaver still gets its update). A running game is only
     * replaced: whether [me] may watch one not listed yet only the server knows.
     */
    fun lobby(list: List<GameInfoDto>, update: LobbyUpdate, me: String): List<GameInfoDto> {
        val game = update.game
        val keep = !update.deleted && when (game.status) {
            "lobby" -> game.visibility != "link" || game.holds(me)
            "running" -> !game.holds(me)
            else -> false
        }
        return upsert(list, game, keep, insert = game.status == "lobby")
    }

    /** The nations the creator gave [me] in this lobby game, until [me] presses Ready; not the seats [me] took. */
    fun invitedSeats(game: GameInfoDto, me: String) =
        if (game.status == "lobby") game.seats.filter { it.username == me && it.invited }.map { it.nation } else emptyList()

    fun invites(game: GameInfoDto, me: String) = invitedSeats(game, me).isNotEmpty()

    /** One line on an open offer to end a game by agreement (#105) or to allow edit mode in it (#118): who offers what. */
    fun endOfferText(offer: EndOfferDto, me: String): String = when {
        offer.edit -> if (offer.by == me) "You asked for edit mode" else "${offer.by} asks for edit mode"
        offer.by == me -> if (offer.draw) "You offered a draw" else "You asked to cancel the game"
        offer.draw -> "${offer.by} offers a draw"
        else -> "${offer.by} wants to cancel the game"
    }

    /** The open offers of [game]: to end it, and to allow edit mode. */
    fun offers(game: GameInfoDto): List<EndOfferDto> = listOfNotNull(game.endOffer, game.editOffer)

    /** The open offers of [game] that [me], still playing it, has not answered. */
    fun offersToAnswer(game: GameInfoDto, me: String): List<EndOfferDto> =
        offers(game).filter { it.by != me && me !in it.accepted && game.seats.any { seat -> seat.username == me && !seat.resigned } }

    private fun GameInfoDto.holds(me: String) = seats.any { it.username == me }

    private fun upsert(list: List<GameInfoDto>, game: GameInfoDto, keep: Boolean, insert: Boolean): List<GameInfoDto> {
        val at = list.indexOfFirst { it.id == game.id }
        return when {
            !keep -> if (at < 0) list else list.filterIndexed { i, _ -> i != at }
            at >= 0 -> list.toMutableList().also { it[at] = game }
            // first of its group, as the server orders (running, lobby, the rest; newest first in each)
            insert -> list.toMutableList().also { mutable ->
                val at = list.indexOfFirst { rank(it) >= rank(game) }.takeIf { it >= 0 } ?: list.size
                mutable.add(at, game)
            }
            else -> list
        }
    }

    private fun rank(game: GameInfoDto) = when (game.status) {
        "running" -> 0
        "lobby" -> 1
        else -> 2
    }
}
