package jd.mg.ships.game

import jd.mg.ships.tournament.api.ShipPlacement

/** Problem reported when a fleet does not hold exactly the ships of [Rules.FLEET_SIZES]. */
internal const val WRONG_COMPOSITION: String = "wrong fleet composition"

/**
 * Null when [fleet] is a complete legal fleet, otherwise why not: [WRONG_COMPOSITION], or the
 * first ship the engine would reject with its violation. Ships are checked in fleet order.
 */
internal fun fleetProblem(fleet: List<ShipPlacement>): String? {
    val fleetSizes = fleet.map { it.size }.sorted()
    return if (fleetSizes != Rules.FLEET_SIZES.sorted()) {
        WRONG_COMPOSITION
    } else {
        firstRejectedShip(fleet)
    }
}

/** Null when the engine accepts every ship of [fleet] in order, otherwise the first rejection. */
private fun firstRejectedShip(fleet: List<ShipPlacement>): String? {
    val accepted = mutableListOf<ShipPlacement>()
    for (ship in fleet) {
        val remaining = FleetValidator.remainingSizes(accepted)
        val violation = FleetValidator.checkShip(accepted, ship, remaining)
        if (violation != null) {
            return "$ship: $violation"
        }
        accepted.add(ship)
    }
    return null
}
