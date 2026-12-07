package jd.mg.ships.game

import jd.mg.ships.tournament.api.Direction
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement

/** Cells covered by the ship: from its first cell to the right (horizontal) or down (vertical). */
internal fun ShipPlacement.cells(): List<Position> {
    val cells: MutableList<Position> = mutableListOf()
    for (offset in 0 until size) {
        when (direction) {
            Direction.HORIZONTAL -> {
                cells.add(Position(position.x + offset, position.y))
            }

            Direction.VERTICAL -> {
                cells.add(Position(position.x, position.y + offset))
            }
        }
    }
    return cells
}

/** True when the position lies on the board. */
internal fun Position.isOnBoard(): Boolean {
    return x >= 0 && x < Rules.BOARD_SIZE && y >= 0 && y < Rules.BOARD_SIZE
}

/** The four cells sharing an edge with this one; corners are deliberately excluded. */
internal fun Position.edgeNeighbours(): List<Position> {
    val candidates: List<Position> = listOf(
        Position(x - 1, y),
        Position(x + 1, y),
        Position(x, y - 1),
        Position(x, y + 1),
    )
    val neighbours: MutableList<Position> = mutableListOf()
    for (candidate in candidates) {
        if (candidate.isOnBoard()) {
            neighbours.add(candidate)
        }
    }
    return neighbours
}

/** Every board cell, row by row from the top left. */
internal fun allBoardPositions(): List<Position> {
    val positions: MutableList<Position> = mutableListOf()
    for (y in 0 until Rules.BOARD_SIZE) {
        for (x in 0 until Rules.BOARD_SIZE) {
            positions.add(Position(x, y))
        }
    }
    return positions
}
