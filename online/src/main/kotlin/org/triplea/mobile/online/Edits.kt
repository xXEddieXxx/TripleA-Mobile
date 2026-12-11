package org.triplea.mobile.online

import games.strategy.engine.data.GameData
import games.strategy.engine.data.GamePlayer
import games.strategy.triplea.delegate.TechAdvance
import games.strategy.triplea.delegate.TechTracker
import games.strategy.triplea.delegate.TechnologyDelegate
import games.strategy.triplea.delegate.remote.IEditDelegate
import org.triplea.java.collections.IntegerMap
import org.triplea.mobile.protocol.EditDto
import org.triplea.util.Triple

/** No board holds more; a bigger number only fills the host's memory. */
private const val MAX_NEW_UNITS = 1_000
private const val MAX_BOARD_UNITS = 20_000
private const val MAX_RESOURCE = 1_000_000
private const val PARTIAL = "Some changes were applied. "

/**
 * Edit-mode changes of a game through its edit delegate: the host applies an online player's, the app those of a
 * local game. The names and ids come from a device, so nothing reaches the engine unchecked; the engine validates the
 * change itself and refuses all of them outside edit mode.
 */
object Edits {
    /**
     * Applies [edits] in order and stops at the first that fails: its error, saying so when earlier ones were applied;
     * null when all went through. Call it without the game's read lock: the engine takes the write lock.
     */
    fun apply(delegate: IEditDelegate, data: GameData, edits: List<EditDto>): String? {
        val names = Names(data)
        edits.forEachIndexed { i, edit ->
            val error = runCatching { one(delegate, data, names, edit) }.getOrElse { it.message ?: it.toString() } ?: return@forEachIndexed
            return if (i > 0 && !error.startsWith(PARTIAL)) PARTIAL + error else error
        }
        return null
    }

    private fun one(delegate: IEditDelegate, data: GameData, names: Names, edit: EditDto): String? = when (edit) {
        is EditDto.AddUnits -> {
            if (edit.units.values.any { it !in 1..MAX_NEW_UNITS } || edit.units.values.sum() > MAX_NEW_UNITS) invalid("Add 1 to $MAX_NEW_UNITS units at a time")
            // edit after edit must not grow the game without end
            if (edit.units.values.sum() + data.map.territories.sumOf { it.unitCollection.size } > MAX_BOARD_UNITS) invalid("The map cannot hold more than $MAX_BOARD_UNITS units")
            val owner = player(data, edit.owner)
            val territory = names.territory(edit.territory)
            // not in the game's unit list (it never forgets a unit) until the engine has taken them
            val units = edit.units.flatMap { (type, count) ->
                (data.unitTypeList.getUnitType(type).orElse(null) ?: invalid("unknown unit type $type")).createTemp(count, owner)
            }
            delegate.addUnits(territory, units).also { error -> if (error == null) units.forEach(data.units::put) }
        }
        is EditDto.RemoveUnits -> {
            val territory = names.territory(edit.territory)
            val units = names.distinctUnits(edit.units, "the removal")
            requireOffered(units, territory.unitCollection, "units")
            delegate.removeUnits(territory, units)
        }
        is EditDto.Owner -> delegate.changeTerritoryOwner(names.territory(edit.territory), player(data, edit.owner))
        is EditDto.Damage -> {
            val territory = names.territory(edit.territory)
            // the engine rejects a map with units of several owners, so one call per owner
            fun perOwner(points: Map<String, Int>) = points.entries.groupBy({ names.unit(it.key).owner }) { names.unit(it.key) to it.value }.values.map { IntegerMap(it.toMap()) }
            perOwner(edit.hit).firstNotNullOfOrNull { delegate.changeUnitHitDamage(it, territory) }
                ?: perOwner(edit.bombing).firstNotNullOfOrNull { delegate.changeUnitBombingDamage(it, territory) }
        }
        is EditDto.Resource -> {
            if (edit.total !in 0..MAX_RESOURCE) invalid("0 to $MAX_RESOURCE ${edit.resource}")
            delegate.changeResource(names.player(edit.player), edit.resource, edit.total)
        }
        is EditDto.Techs -> {
            val player = names.player(edit.player)
            val add = techs(edit.add, TechnologyDelegate.getAvailableTechs(player, data.technologyFrontier))
            val remove = techs(edit.remove, TechTracker.getCurrentTechAdvances(player, data.technologyFrontier))
            val addError = if (add.isNotEmpty()) delegate.addTechAdvance(player, add) else null
            addError ?: (if (remove.isNotEmpty()) delegate.removeTechAdvance(player, remove) else null)?.let { if (add.isNotEmpty()) PARTIAL + it else it }
        }
        is EditDto.Relationship -> {
            val list = data.relationshipTypeList
            // the choices of the political overview: not the engine's internal null and self relations, and two nations
            val type = list.allRelationshipTypes.firstOrNull { it.name == edit.relation && it != list.nullRelation && it != list.selfRelation }
                ?: invalid("unknown relationship ${edit.relation}")
            if (edit.a == edit.b) invalid("a relationship needs two nations")
            delegate.changePoliticalRelationships(listOf(Triple.of(names.player(edit.a), names.player(edit.b), type)))
        }
    }

    /** A nation, or the null player by its name: neutral territories and units. */
    private fun player(data: GameData, name: String): GamePlayer =
        data.playerList.getPlayerId(name) ?: data.playerList.nullPlayer.takeIf { it.name == name } ?: invalid("unknown player $name")

    private fun techs(names: List<String>, among: Collection<TechAdvance>): List<TechAdvance> =
        names.map { name -> among.firstOrNull { it.name == name } ?: invalid("tech $name is not a choice") }
}
