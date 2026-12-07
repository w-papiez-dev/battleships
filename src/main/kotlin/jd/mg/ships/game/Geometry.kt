package jd.mg.ships.game

import jd.mg.ships.tournament.api.Direction
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement

/** Cells covered by the ship: from its first cell to the right (horizontal) or down (vertical). */
internal fun ShipPlacement.cells(): List<Position> {
    return List(size) { offset ->
        when (direction) {
            Direction.HORIZONTAL -> {
                Position(position.x + offset, position.y)
            }

            Direction.VERTICAL -> {
                Position(position.x, position.y + offset)
            }
        }
    }
}

/** True when the position lies on the board. */
internal fun Position.isOnBoard(): Boolean {
    return x in 0 until Rules.BOARD_SIZE && y in 0 until Rules.BOARD_SIZE
}

/** The four cells sharing an edge with this one; corners are deliberately excluded. */
internal fun Position.edgeNeighbours(): List<Position> {
    val candidates = listOf(
        Position(x - 1, y),
        Position(x + 1, y),
        Position(x, y - 1),
        Position(x, y + 1),
    )
    return candidates.filter { candidate ->
        candidate.isOnBoard()
    }
}

/** Every board cell, row by row from the top left. */
internal fun allBoardPositions(): List<Position> {
    val positions = mutableListOf<Position>()
    for (y in 0 until Rules.BOARD_SIZE) {
        for (x in 0 until Rules.BOARD_SIZE) {
            positions.add(Position(x, y))
        }
    }
    return positions
}
