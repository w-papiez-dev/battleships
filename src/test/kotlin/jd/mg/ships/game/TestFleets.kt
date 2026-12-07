package jd.mg.ships.game

import jd.mg.ships.tournament.api.Direction.HORIZONTAL
import jd.mg.ships.tournament.api.Direction.VERTICAL
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement

/** A legal fleet with a known layout, used wherever a test needs predictable ships. */
internal val FIXED_FLEET: List<ShipPlacement> = listOf(
    ShipPlacement(5, Position(0, 0), HORIZONTAL),
    ShipPlacement(4, Position(0, 2), HORIZONTAL),
    ShipPlacement(4, Position(6, 0), VERTICAL),
    ShipPlacement(3, Position(0, 4), HORIZONTAL),
    ShipPlacement(3, Position(8, 0), VERTICAL),
    ShipPlacement(3, Position(0, 6), HORIZONTAL),
    ShipPlacement(2, Position(9, 5), VERTICAL),
    ShipPlacement(2, Position(4, 8), HORIZONTAL),
    ShipPlacement(2, Position(0, 8), VERTICAL),
    ShipPlacement(2, Position(7, 8), HORIZONTAL),
)
