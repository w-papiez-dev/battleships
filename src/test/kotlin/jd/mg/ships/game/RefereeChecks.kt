package jd.mg.ships.game

import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement

// Bot tests sit in package jd.mg.ships.bot, where an unqualified `cells()` or
// `edgeNeighbours()` resolves to the bot's own copy (ADR 04). These wrappers name the engine's
// geometry and FleetValidator explicitly, so the referee judges the bot with the engine's rules,
// never the bot's copy. The "referee" prefix avoids a clash with the engine functions of the
// same package.

/** The engine's remaining ship sizes after [accepted], largest first. */
internal fun refereeRemainingSizes(accepted: List<ShipPlacement>): List<Int> {
    return FleetValidator.remainingSizes(accepted)
}

/** The engine's rejection of [candidate] as text, or null when the engine accepts it. */
internal fun refereeCheckShip(
    accepted: List<ShipPlacement>,
    candidate: ShipPlacement,
    remainingSizes: List<Int>,
): String? {
    val violation: PlacementViolation? =
        FleetValidator.checkShip(accepted, candidate, remainingSizes)
    if (violation == null) {
        return null
    }
    return violation.name
}

/** Every board cell by the engine's geometry, row by row from the top left. */
internal fun refereeAllBoardPositions(): List<Position> {
    return allBoardPositions()
}

/** The cells sharing an edge with [position] by the engine's geometry. */
internal fun refereeEdgeNeighbours(position: Position): List<Position> {
    return position.edgeNeighbours()
}

/** The cells covered by [ship] by the engine's geometry. */
internal fun refereeCells(ship: ShipPlacement): List<Position> {
    return ship.cells()
}
