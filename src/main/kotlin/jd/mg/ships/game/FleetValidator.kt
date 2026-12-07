package jd.mg.ships.game

import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement

/** Checks ship placements against the board, the remaining sizes and the no-shared-edge rule. */
internal object FleetValidator {

    /** Returns why [candidate] cannot join [accepted], or null when it can. */
    fun checkShip(
        accepted: List<ShipPlacement>,
        candidate: ShipPlacement,
        remainingSizes: List<Int>,
    ): PlacementViolation? {
        val cells: List<Position> = candidate.cells()
        val taken: Set<Position> = takenCells(accepted)
        var leavesBoard: Boolean = false
        var overlaps: Boolean = false
        var touchesEdge: Boolean = false
        for (cell in cells) {
            if (!cell.isOnBoard()) {
                leavesBoard = true
            }
            if (taken.contains(cell)) {
                overlaps = true
            }
            if (touchesTaken(cell, taken)) {
                touchesEdge = true
            }
        }
        val violation: PlacementViolation?
        if (!remainingSizes.contains(candidate.size)) {
            violation = PlacementViolation.SIZE_NOT_REMAINING
        } else if (leavesBoard) {
            violation = PlacementViolation.OUT_OF_BOUNDS
        } else if (overlaps) {
            violation = PlacementViolation.OVERLAP
        } else if (touchesEdge) {
            violation = PlacementViolation.TOUCHES_EDGE
        } else {
            violation = null
        }
        return violation
    }

    /** Sizes still to be placed, largest first. */
    fun remainingSizes(accepted: List<ShipPlacement>): List<Int> {
        val remaining: MutableList<Int> = Rules.FLEET_SIZES.toMutableList()
        for (ship in accepted) {
            remaining.remove(ship.size)
        }
        return remaining
    }

    private fun takenCells(accepted: List<ShipPlacement>): Set<Position> {
        val taken: MutableSet<Position> = mutableSetOf()
        for (ship in accepted) {
            taken.addAll(ship.cells())
        }
        return taken
    }

    private fun touchesTaken(cell: Position, taken: Set<Position>): Boolean {
        for (neighbour in cell.edgeNeighbours()) {
            if (taken.contains(neighbour)) {
                return true
            }
        }
        return false
    }
}
