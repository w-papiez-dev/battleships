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
        val cells = candidate.cells()
        val leavesBoard = cells.any { cell ->
            !cell.isOnBoard()
        }
        val taken = takenCells(accepted)
        val overlaps = cells.any { cell ->
            cell in taken
        }
        val touchesEdge = cells.any { cell ->
            touchesTaken(cell, taken)
        }
        return when {
            candidate.size !in remainingSizes -> {
                PlacementViolation.SIZE_NOT_REMAINING
            }

            leavesBoard -> {
                PlacementViolation.OUT_OF_BOUNDS
            }

            overlaps -> {
                PlacementViolation.OVERLAP
            }

            touchesEdge -> {
                PlacementViolation.TOUCHES_EDGE
            }

            else -> {
                null
            }
        }
    }

    /** Sizes still to be placed, largest first. */
    fun remainingSizes(accepted: List<ShipPlacement>): List<Int> {
        val remaining = Rules.FLEET_SIZES.toMutableList()
        for (ship in accepted) {
            remaining.remove(ship.size)
        }
        return remaining
    }

    private fun takenCells(accepted: List<ShipPlacement>): Set<Position> {
        val taken = mutableSetOf<Position>()
        for (ship in accepted) {
            taken.addAll(ship.cells())
        }
        return taken
    }

    private fun touchesTaken(cell: Position, taken: Set<Position>): Boolean {
        return cell.edgeNeighbours().any { neighbour ->
            neighbour in taken
        }
    }
}
