package org.triplea.mobile.online

import games.strategy.engine.message.IRemote
import games.strategy.triplea.delegate.remote.IEditDelegate
import org.triplea.mobile.protocol.Answer
import org.triplea.mobile.protocol.Ask
import org.triplea.mobile.protocol.Note
import org.triplea.mobile.protocol.Reply

/**
 * How the host reaches the players. The server implements it on its connections; tests in one
 * process. Called on the game thread.
 */
interface HostLink {
    /**
     * Sends [ask] to the player of [seat] and blocks until they answer. The link adds the question
     * id, game id, version and deadline, and returns only the answer to this question.
     */
    fun ask(seat: String, ask: Ask): Answer

    /** Tells the player why their answer to [questionId] was not accepted; the question follows again. */
    fun reject(questionId: Long, reason: String)

    /** Information for the player of [seat] that needs no answer. */
    fun notify(seat: String, note: Note)

    /**
     * The player of [seat] wants edit mode on. Null when nothing stands against it: the game needs no consent, or its
     * players have agreed on edit mode (the server's stored request, #118: nobody is asked here, the game goes on). Else
     * the reason, for the player; a link that does not say otherwise refuses.
     */
    fun editConsent(seat: String): String? = "Edit mode is not available in this game"
}

/** The game's delegates as the engine's messengers hand them out: for undo and queries while a question is open, and for edits. */
interface DelegateAccess {
    /** The delegate of the running step. */
    fun current(): IRemote

    /** The edit delegate, which the engine gives every game. */
    fun edit(): IEditDelegate
}

/**
 * Thrown by a device-side HumanPlayerUi from getMove or getPlacement to send [reply] (edit mode on or off, or edits)
 * instead of answering; OnlineClient sends it as it is.
 */
class EditRequest(val reply: Reply) : RuntimeException("edit")

/**
 * Thrown by a device-side HumanPlayerUi from getMove or getPlacement to undo the move or placement
 * at [index] instead of answering; OnlineClient turns it into Reply.Undo.
 */
class UndoRequest(val index: Int) : RuntimeException("undo $index")
