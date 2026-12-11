package org.triplea.mobile.app.online

import android.content.Context
import java.io.File
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.triplea.mobile.protocol.FriendDto
import org.triplea.mobile.protocol.GameInfoDto
import org.triplea.mobile.protocol.ProtocolJson

/**
 * The Online screen's lists as the server last sent them, kept in the app's cache folder: the screen shows them at
 * once and loads the current ones behind them, instead of "No games yet" until the server has answered.
 */
object OnlineCache {
    class Lists(val games: List<GameInfoDto>, val lobby: List<GameInfoDto>, val friends: List<FriendDto>)

    private val gameList = ListSerializer(GameInfoDto.serializer())
    private val friendList = ListSerializer(FriendDto.serializer())

    private fun file(context: Context) = File(context.cacheDir, "online-lists.json")

    /** The lists stored for [account] (server and user); null when there are none, they are another account's or unreadable. */
    fun read(context: Context, account: String): Lists? = runCatching {
        val json = ProtocolJson.json
        val root = json.parseToJsonElement(file(context).readText()).jsonObject
        if (root.getValue("account").jsonPrimitive.content != account) return null
        Lists(
            json.decodeFromJsonElement(gameList, root.getValue("games")),
            json.decodeFromJsonElement(gameList, root.getValue("lobby")),
            json.decodeFromJsonElement(friendList, root.getValue("friends")),
        )
    }.getOrNull()

    /** A failure only costs the next visit its first picture. */
    fun write(context: Context, account: String, lists: Lists) {
        runCatching {
            val json = ProtocolJson.json
            val root = buildJsonObject {
                put("account", JsonPrimitive(account))
                put("games", json.encodeToJsonElement(gameList, lists.games))
                put("lobby", json.encodeToJsonElement(gameList, lists.lobby))
                put("friends", json.encodeToJsonElement(friendList, lists.friends))
            }
            file(context).writeText(root.toString())
        }
    }

    /** Logged out: the lists of that account leave the device. */
    fun clear(context: Context) {
        file(context).delete()
    }
}
