package jd.mg.ships.game

import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement

// Bot tests live in another module and cannot see the engine's internal geometry and
// FleetValidator. These public wrappers let the referee judge the bot with the engine's own
// rules, never the bot's copy of them (ADR 04). The "referee" prefix avoids a clash with the
// internal functions of the same package.

/** The engine's remaining ship sizes after [accepted], largest first. */
fun refereeRemainingSizes(accepted: List<ShipPlacement>): List<Int> {
    return FleetValidator.remainingSizes(accepted)
}

/** The engine's rejection of [candidate] as text, or null when the engine accepts it. */
fun refereeCheckShip(
    accepted: List<ShipPlacement>,
    candidate: ShipPlacement,
    remainingSizes: List<Int>,
): String? {
    val violation = FleetValidator.checkShip(accepted, candidate, remainingSizes)
    return violation?.name
}

/** Every board cell by the engine's geometry, row by row from the top left. */
fun refereeAllBoardPositions(): List<Position> {
    return allBoardPositions()
}

/** The cells sharing an edge with [position] by the engine's geometry. */
fun refereeEdgeNeighbours(position: Position): List<Position> {
    return position.edgeNeighbours()
}

/** The cells covered by [ship] by the engine's geometry. */
fun refereeCells(ship: ShipPlacement): List<Position> {
    return ship.cells()
}
