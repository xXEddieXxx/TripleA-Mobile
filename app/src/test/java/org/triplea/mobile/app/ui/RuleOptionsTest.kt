package org.triplea.mobile.app.ui

import games.strategy.engine.data.GameData
import games.strategy.engine.data.properties.BooleanProperty
import games.strategy.engine.data.properties.NumberProperty
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class RuleOptionsTest {
    private fun game(lowLuck: Boolean, bid: Int = 0) = GameData().also {
        it.properties.addEditableProperty(BooleanProperty("Low Luck", "", lowLuck))
        it.properties.addEditableProperty(NumberProperty("Russians bid", "", 100, 0, bid))
    }

    private fun lowLuck(data: GameData) = data.properties.editableProperties.first { it.name == "Low Luck" }.value

    @Test
    fun defaultsAreKeptPerGameNotPerPropertyName() {
        val a = game(lowLuck = false)
        val b = game(lowLuck = true)
        applyRules(a, mapOf("Low Luck" to "true"))
        applyRules(b, emptyMap())
        assertEquals(true, lowLuck(a))
        assertEquals(true, lowLuck(b))
        assertEquals(mapOf("Low Luck" to "true"), changedRules(a))
        // b's own default is true: nothing differs, although a's default for the same name is false
        assertEquals(emptyMap<String, String>(), changedRules(b))
        applyRules(a, emptyMap())
        assertEquals(false, lowLuck(a))
        assertEquals(emptyMap<String, String>(), changedRules(a))
    }

    @Test
    fun invalidValuesAreIgnoredAndChangesAreReported() {
        val data = game(lowLuck = false)
        applyRules(data, mapOf("Russians bid" to "500", "Low Luck" to "maybe", "Unknown" to "1"))
        assertEquals(emptyMap<String, String>(), changedRules(data))
        data.properties.editableProperties.first { it.name == "Russians bid" }.let { (it as NumberProperty).value = 12 }
        assertEquals(mapOf("Russians bid" to "12"), changedRules(data))
        assertEquals(mapOf("Russians bid" to "12"), validRules(data, mapOf("Russians bid" to "12", "Low Luck" to "x", "Gone" to "1", "Russians bid2" to "1")))
    }
}
