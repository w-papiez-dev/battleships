package jd.mg.ships.bot

import jd.mg.ships.tournament.api.Direction
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import kotlin.random.Random

// The bot is copied into a foreign engine, so it carries its own copy of the board rules
// instead of depending on the local engine package.
internal const val BOARD_SIZE: Int = 10
internal val FLEET_SIZES: List<Int> = listOf(5, 4, 4, 3, 3, 3, 2, 2, 2, 2)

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

/** True when the position lies on the 10x10 board. */
internal fun Position.isOnBoard(): Boolean {
    return x in 0 until BOARD_SIZE && y in 0 until BOARD_SIZE
}

/** The on-board cells sharing an edge with this one (corners excluded). */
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

// Computed once at class load and never mutated, so concurrent games share it without a lock.
private val placementsBySize: Map<Int, List<ShipPlacement>> =
    FLEET_SIZES.distinct().associateWith { size ->
        computePlacementsOnBoard(size)
    }

/**
 * Every placement of a ship of [size] that fits on the board, ignoring other ships;
 * fleet sizes come precomputed, any other size is computed on each call.
 */
internal fun placementsOnBoard(size: Int): List<ShipPlacement> {
    return placementsBySize[size] ?: computePlacementsOnBoard(size)
}

private fun computePlacementsOnBoard(size: Int): List<ShipPlacement> {
    val placements = mutableListOf<ShipPlacement>()
    for (direction in Direction.entries) {
        for (y in 0 until BOARD_SIZE) {
            for (x in 0 until BOARD_SIZE) {
                val placement = ShipPlacement(size, Position(x, y), direction)
                val fits = placement.cells().all { cell ->
                    cell.isOnBoard()
                }
                if (fits) {
                    placements.add(placement)
                }
            }
        }
    }
    return placements
}

/**
 * Builds random legal fleets; a dead end (no room for the next ship) simply restarts from scratch.
 */
internal class FleetPlanner(private val random: Random) {

    /** Placements of [size] that neither overlap nor share an edge with [fleet]. */
    fun legalPlacements(fleet: List<ShipPlacement>, size: Int): List<ShipPlacement> {
        val blocked = mutableSetOf<Position>()
        for (ship in fleet) {
            for (cell in ship.cells()) {
                blocked.addAll(cell.edgeNeighbours())
                blocked.add(cell)
            }
        }
        return placementsOnBoard(size).filter { placement ->
            placement.cells().none { cell ->
                cell in blocked
            }
        }
    }

    /** Returns [fixed] plus new ships of [sizes], or null when no completion was found. */
    fun completeLayout(fixed: List<ShipPlacement>, sizes: List<Int>): List<ShipPlacement>? {
        repeat(MAX_ATTEMPTS) {
            val layout = tryComplete(fixed, sizes)
            if (layout != null) {
                return layout
            }
        }
        return null
    }

    private fun tryComplete(fixed: List<ShipPlacement>, sizes: List<Int>): List<ShipPlacement>? {
        val layout = fixed.toMutableList()
        // Largest ships first: they are the hardest to fit once the board fills up.
        for (size in sizes.sortedDescending()) {
            val candidates = legalPlacements(layout, size)
            if (candidates.isEmpty()) {
                return null
            }
            layout.add(candidates.random(random))
        }
        return layout
    }

    private companion object {
        // An empty board succeeds on the first attempt almost always;
        // this bounds the worst case at a few ms.
        const val MAX_ATTEMPTS = 200
    }
}
