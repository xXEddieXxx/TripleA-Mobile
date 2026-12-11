package org.triplea.mobile.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** One die: [value] 0 based, [rolledAt] 1 based, [kind] HIT, MISS or IGNORED. */
@Serializable
data class DieDto(val value: Int, val rolledAt: Int, val kind: String)

@Serializable
data class DiceDto(val dice: List<DieDto>, val hits: Int, val expectedHits: Double, val player: String?)

/** A move: unit ids, the route's territories start to end, and which transport carries what. */
@Serializable
data class MoveDto(
    val units: List<String>,
    val route: List<String>,
    val seaTransports: Map<String, String> = emptyMap(),
    val airTransportDependents: Map<String, List<String>> = emptyMap(),
)

/**
 * v5: one change of the game in edit mode ([Reply.Edit]), as the engine's edit delegate takes it: territories, players
 * ("Neutral" for none), unit types, resources, techs and relationship types by name, units by id.
 */
@Serializable
sealed interface EditDto {
    /** New units of [owner] in [territory]: unit type to how many. */
    @Serializable @SerialName("add_units")
    data class AddUnits(val territory: String, val owner: String, val units: Map<String, Int>) : EditDto

    @Serializable @SerialName("remove_units")
    data class RemoveUnits(val territory: String, val units: List<String>) : EditDto

    @Serializable @SerialName("owner")
    data class Owner(val territory: String, val owner: String) : EditDto

    /** The new hit damage and bombing damage of units in [territory], each unit id to its points. */
    @Serializable @SerialName("damage")
    data class Damage(val territory: String, val hit: Map<String, Int> = emptyMap(), val bombing: Map<String, Int> = emptyMap()) : EditDto

    /** [player] has [total] of [resource] from now on. */
    @Serializable @SerialName("resource")
    data class Resource(val player: String, val resource: String, val total: Int) : EditDto

    @Serializable @SerialName("techs")
    data class Techs(val player: String, val add: List<String> = emptyList(), val remove: List<String> = emptyList()) : EditDto

    /** The new relationship type [relation] between players [a] and [b]. */
    @Serializable @SerialName("relationship")
    data class Relationship(val a: String, val b: String, val relation: String) : EditDto
}

/** Air bases of one territory and the aircraft there that may scramble. */
@Serializable
data class ScrambleOptionDto(val airbases: List<String>, val units: List<String>)
