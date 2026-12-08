package org.triplea.mobile.app.ui

import games.strategy.engine.data.GameData
import games.strategy.engine.data.properties.BooleanProperty
import games.strategy.engine.data.properties.DoubleProperty
import games.strategy.engine.data.properties.IEditableProperty
import games.strategy.engine.data.properties.NumberProperty
import games.strategy.engine.data.properties.StringProperty

// Per game (GameData has identity equality): the value each editable property had when it was first touched. The
// properties themselves are compared by name only, so they cannot be the key.
private val ruleDefaults = java.util.Collections.synchronizedMap(java.util.WeakHashMap<GameData, Map<String, Any?>>())

private fun defaultsOf(data: GameData): Map<String, Any?> =
    ruleDefaults.getOrPut(data) { data.properties.editableProperties.distinct().associate { it.name to it.value } }

/** [text] as a value of [property] when it has its type and is in range, else null. */
fun ruleValue(property: IEditableProperty<*>, text: String): Any? = when (property) {
    is BooleanProperty -> text.toBooleanStrictOrNull()
    is NumberProperty -> text.toIntOrNull()
    is DoubleProperty -> text.toDoubleOrNull()
    is StringProperty -> text
    else -> null
}?.takeIf { property.validate(it) }

/** Sets every editable property of [data] to its default, except those in [options] (an online game's rules). */
fun applyRules(data: GameData, options: Map<String, String>) {
    val defaults = defaultsOf(data)
    for (property in data.properties.editableProperties.distinct()) {
        val value = options[property.name]?.let { ruleValue(property, it) } ?: defaults[property.name]
        @Suppress("UNCHECKED_CAST")
        (property as IEditableProperty<Any?>).value = value
    }
}

/** The options of [data] that differ from its defaults, as the online options map. */
fun changedRules(data: GameData): Map<String, String> {
    val defaults = defaultsOf(data)
    return data.properties.editableProperties.distinct()
        .filter { it is BooleanProperty || it is NumberProperty || it is DoubleProperty || it is StringProperty }
        .filter { it.value != defaults[it.name] }
        .associate { it.name to it.value.toString() }
}

/** The entries of [options] that [data] (the game of a map change) has as editable properties with a valid value. */
fun validRules(data: GameData, options: Map<String, String>): Map<String, String> {
    val properties = data.properties.editableProperties.distinct().associateBy { it.name }
    return options.filter { (name, text) -> properties[name]?.let { ruleValue(it, text) } != null }
}
