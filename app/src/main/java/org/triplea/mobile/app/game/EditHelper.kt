package org.triplea.mobile.app.game

import games.strategy.engine.data.GamePlayer
import games.strategy.engine.data.RelationshipType
import games.strategy.engine.data.Resource
import games.strategy.engine.data.Territory
import games.strategy.engine.data.Unit
import games.strategy.engine.data.UnitType
import games.strategy.triplea.Properties
import games.strategy.triplea.delegate.EditDelegate
import games.strategy.triplea.delegate.Matches
import games.strategy.triplea.delegate.TechAdvance
import games.strategy.triplea.delegate.TechTracker
import games.strategy.triplea.delegate.TechnologyDelegate
import org.triplea.mobile.app.online.OnlineSession
import org.triplea.mobile.protocol.EditDto

/**
 * The engine's edit delegate (desktop "edit mode"): the changes, which the session applies on this device or sends to
 * the server (null: done or sent, else the error), and the queries the edit dialogs need.
 */
object EditHelper {

    /**
     * True where the map is free for edits; false for battles, tech rolls and every confirm question. Online only a
     * move or placement question can carry an edit to the server.
     */
    fun editAllowed(session: GameSession, pending: UiRequest<*>?): Boolean = when (pending) {
        is MoveRequest, is PlaceRequest -> true
        is EndTurnRequest, is PurchaseRequest, is PoliticsRequest, is UserActionRequest -> session !is OnlineSession
        else -> false
    }

    fun isEditMode(session: GameSession): Boolean =
        session.gameData.acquireReadLock().use { EditDelegate.getEditMode(session.gameData.properties) }

    fun addUnits(session: GameSession, territory: Territory, owner: GamePlayer, counts: Map<UnitType, Int>): String? =
        session.edit(listOf(EditDto.AddUnits(territory.name, owner.name, counts.mapKeys { it.key.name })))

    fun removeUnits(session: GameSession, territory: Territory, units: Collection<Unit>): String? =
        session.edit(listOf(EditDto.RemoveUnits(territory.name, units.map { it.id.toString() })))

    fun changeOwner(session: GameSession, territory: Territory, owner: GamePlayer): String? =
        session.edit(listOf(EditDto.Owner(territory.name, owner.name)))

    fun changeDamage(session: GameSession, territory: Territory, hit: Map<Unit, Int>, bombing: Map<Unit, Int>): String? =
        session.edit(listOf(EditDto.Damage(territory.name, hit.mapKeys { it.key.id.toString() }, bombing.mapKeys { it.key.id.toString() })))

    /** Each player's new total of a resource. */
    fun changeResources(session: GameSession, changes: List<Triple<GamePlayer, String, Int>>): String? =
        session.edit(changes.map { (player, resource, total) -> EditDto.Resource(player.name, resource, total) })

    /** Per player the techs to add and to remove. */
    fun changeTechs(session: GameSession, changes: List<Triple<GamePlayer, Collection<TechAdvance>, Collection<TechAdvance>>>): String? =
        session.edit(changes.map { (player, add, remove) -> EditDto.Techs(player.name, add.map { it.name }, remove.map { it.name }) })

    fun changeRelationships(session: GameSession, changes: List<Triple<GamePlayer, GamePlayer, RelationshipType>>): String? =
        session.edit(changes.map { (a, b, type) -> EditDto.Relationship(a.name, b.name, type.name) })

    fun players(session: GameSession): List<GamePlayer> =
        session.gameData.acquireReadLock().use { session.gameData.playerList.players.toList() }

    /** The nations plus Neutral (the null player): always for a new territory owner, for added units only when neutral units exist, as on desktop. */
    fun playersWithNeutral(session: GameSession, onlyIfNeutralUnits: Boolean): List<GamePlayer> =
        session.gameData.acquireReadLock().use {
            val data = session.gameData
            val neutral = data.playerList.nullPlayer
            val offer = !onlyIfNeutralUnits || data.map.territories.any { Matches.territoryHasUnitsOwnedBy(neutral).test(it) }
            data.playerList.players.toList() + listOfNotNull(neutral.takeIf { offer })
        }

    fun unitTypes(session: GameSession): List<UnitType> =
        session.gameData.acquireReadLock().use { session.gameData.unitTypeList.allUnitTypes.toList() }

    fun resources(session: GameSession): List<Resource> =
        session.gameData.acquireReadLock().use { session.gameData.resourceList.resources.toList() }

    fun techEnabled(session: GameSession): Boolean =
        session.gameData.acquireReadLock().use { Properties.getTechDevelopment(session.gameData.properties) }

    /** Techs the player may still get, as the desktop "Add Technology" lists them. */
    fun availableTechs(session: GameSession, player: GamePlayer): List<TechAdvance> =
        session.gameData.acquireReadLock().use {
            TechnologyDelegate.getAvailableTechs(player, session.gameData.technologyFrontier).toList()
        }

    /** Techs the player owns, including the two that cannot be removed (see [canRemoveTech]). */
    fun ownedTechs(session: GameSession, player: GamePlayer): List<TechAdvance> =
        session.gameData.acquireReadLock().use {
            TechTracker.getCurrentTechAdvances(player, session.gameData.technologyFrontier).toList()
        }

    /** The engine cannot undo these two techs, so desktop does not offer to remove them either. */
    fun canRemoveTech(tech: TechAdvance): Boolean =
        tech.property != TechAdvance.TECH_PROPERTY_IMPROVED_SHIPYARDS &&
            tech.property != TechAdvance.TECH_PROPERTY_INDUSTRIAL_TECHNOLOGY

    fun bombingDamageEnabled(session: GameSession): Boolean = session.gameData.acquireReadLock().use {
        Properties.getDamageFromBombingDoneToUnitsInsteadOfTerritories(session.gameData.properties)
    }

    fun damageableUnits(session: GameSession, territory: Territory): List<Unit> =
        session.gameData.acquireReadLock().use {
            val bombing = Properties.getDamageFromBombingDoneToUnitsInsteadOfTerritories(session.gameData.properties)
            territory.unitCollection.filter {
                it.unitAttachment.hitPoints > 1 || (bombing && Matches.unitCanBeDamaged().test(it))
            }
        }

    fun relationshipTypes(session: GameSession): List<RelationshipType> =
        session.gameData.acquireReadLock().use {
            val list = session.gameData.relationshipTypeList
            // as the desktop political overview: the internal null and self relations are not choices
            list.allRelationshipTypes.filter { it != list.nullRelation && it != list.selfRelation }
        }

    fun relationship(session: GameSession, a: GamePlayer, b: GamePlayer): RelationshipType =
        session.gameData.acquireReadLock().use { session.gameData.relationshipTracker.getRelationshipType(a, b) }
}
