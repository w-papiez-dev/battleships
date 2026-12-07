package jd.mg.ships.measure.baseline

import jd.mg.ships.tournament.api.Direction
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import kotlin.random.Random

// Frozen copy of the bot's FleetPlanner.kt at commit d5e42ee, used by BaselineBot and
// RandomBot; it carries its own geometry so a change of the bot's geometry cannot move the
// yardstick.
internal const val BOARD_SIZE: Int = 10
internal val FLEET_SIZES: List<Int> = listOf(5, 4, 4, 3, 3, 3, 2, 2, 2, 2)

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

/** True when the position lies on the 10x10 board. */
internal fun Position.isOnBoard(): Boolean {
    return x >= 0 && x < BOARD_SIZE && y >= 0 && y < BOARD_SIZE
}

/** The on-board cells sharing an edge with this one (corners excluded). */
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

// Computed once at class load and never mutated, so concurrent games share it without a lock.
private val placementsBySize: Map<Int, List<ShipPlacement>> = computeFleetPlacements()

/**
 * Every placement of a ship of [size] that fits on the board, ignoring other ships;
 * fleet sizes come precomputed, any other size is computed on each call.
 */
internal fun placementsOnBoard(size: Int): List<ShipPlacement> {
    val precomputed: List<ShipPlacement>? = placementsBySize[size]
    if (precomputed != null) {
        return precomputed
    }
    return computePlacementsOnBoard(size)
}

private fun computeFleetPlacements(): Map<Int, List<ShipPlacement>> {
    val placements: MutableMap<Int, List<ShipPlacement>> = mutableMapOf()
    for (size in FLEET_SIZES) {
        if (!placements.containsKey(size)) {
            placements[size] = computePlacementsOnBoard(size)
        }
    }
    return placements
}

private fun computePlacementsOnBoard(size: Int): List<ShipPlacement> {
    val placements: MutableList<ShipPlacement> = mutableListOf()
    for (direction in Direction.entries) {
        for (y in 0 until BOARD_SIZE) {
            for (x in 0 until BOARD_SIZE) {
                val placement: ShipPlacement = ShipPlacement(size, Position(x, y), direction)
                if (fitsOnBoard(placement)) {
                    placements.add(placement)
                }
            }
        }
    }
    return placements
}

private fun fitsOnBoard(placement: ShipPlacement): Boolean {
    for (cell in placement.cells()) {
        if (!cell.isOnBoard()) {
            return false
        }
    }
    return true
}

/**
 * Builds random legal fleets; a dead end (no room for the next ship) simply restarts from scratch.
 */
internal class BaselineFleetPlanner(private val random: Random) {

    /** Placements of [size] that neither overlap nor share an edge with [fleet]. */
    fun legalPlacements(fleet: List<ShipPlacement>, size: Int): List<ShipPlacement> {
        val blocked: MutableSet<Position> = mutableSetOf()
        for (ship in fleet) {
            for (cell in ship.cells()) {
                blocked.addAll(cell.edgeNeighbours())
                blocked.add(cell)
            }
        }
        val legal: MutableList<ShipPlacement> = mutableListOf()
        for (placement in placementsOnBoard(size)) {
            if (!coversAny(placement, blocked)) {
                legal.add(placement)
            }
        }
        return legal
    }

    /** Returns [fixed] plus new ships of [sizes], or null when no completion was found. */
    fun completeLayout(fixed: List<ShipPlacement>, sizes: List<Int>): List<ShipPlacement>? {
        var attempt: Int = 0
        while (attempt < MAX_ATTEMPTS) {
            val layout: List<ShipPlacement>? = tryComplete(fixed, sizes)
            if (layout != null) {
                return layout
            }
            attempt++
        }
        return null
    }

    private fun tryComplete(fixed: List<ShipPlacement>, sizes: List<Int>): List<ShipPlacement>? {
        val layout: MutableList<ShipPlacement> = fixed.toMutableList()
        // Largest ships first: they are the hardest to fit once the board fills up.
        for (size in sizes.sortedDescending()) {
            val candidates: List<ShipPlacement> = legalPlacements(layout, size)
            if (candidates.isEmpty()) {
                return null
            }
            layout.add(candidates.random(random))
        }
        return layout
    }

    private fun coversAny(placement: ShipPlacement, blocked: Set<Position>): Boolean {
        for (cell in placement.cells()) {
            if (blocked.contains(cell)) {
                return true
            }
        }
        return false
    }

    private companion object {
        // An empty board succeeds on the first attempt almost always;
        // this bounds the worst case at a few ms.
        private const val MAX_ATTEMPTS: Int = 200
    }
}
