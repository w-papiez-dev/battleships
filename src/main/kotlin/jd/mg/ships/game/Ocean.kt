package jd.mg.ships.game

import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult

/**
 * One player's board as seen by the opponent's shots: which cells were fired at and which ships
 * are sunk.
 */
internal class Ocean(private val ships: List<ShipPlacement>) {
    private val shipIndexAt: Map<Position, Int> = indexShipCells(ships)
    private val cellsLeft: IntArray = countShipCells(ships)
    private val shotCells: MutableSet<Position> = mutableSetOf()

    /** Cells not shot yet. */
    fun availableTargets(): List<Position> {
        val targets: MutableList<Position> = mutableListOf()
        for (position in allBoardPositions()) {
            if (!shotCells.contains(position)) {
                targets.add(position)
            }
        }
        return targets
    }

    /** True when [position] is on the board and was not shot yet. */
    fun canBeShot(position: Position): Boolean {
        return position.isOnBoard() && !shotCells.contains(position)
    }

    /** Fires at [position] and returns miss, hit or sunk (with the sunk ship). */
    @Suppress("ReturnCount") // ADR 10: plain return in each branch
    fun receiveShot(position: Position): Shot {
        require(canBeShot(position)) {
            "Illegal target $position"
        }
        shotCells.add(position)
        val shipIndex: Int? = shipIndexAt[position]
        if (shipIndex == null) {
            return Shot(position, ShotResult.MISS)
        }
        cellsLeft[shipIndex]--
        if (cellsLeft[shipIndex] == 0) {
            return Shot(position, ShotResult.SUNK, ships[shipIndex])
        } else {
            return Shot(position, ShotResult.HIT)
        }
    }

    /** True when every cell of every ship has been hit. */
    fun allSunk(): Boolean {
        for (cellCount in cellsLeft) {
            if (cellCount != 0) {
                return false
            }
        }
        return true
    }

    private fun indexShipCells(ships: List<ShipPlacement>): Map<Position, Int> {
        val index: MutableMap<Position, Int> = mutableMapOf()
        for (shipIndex in 0 until ships.size) {
            for (cell in ships[shipIndex].cells()) {
                index[cell] = shipIndex
            }
        }
        return index
    }

    private fun countShipCells(ships: List<ShipPlacement>): IntArray {
        val counts: IntArray = IntArray(ships.size)
        for (shipIndex in 0 until ships.size) {
            counts[shipIndex] = ships[shipIndex].size
        }
        return counts
    }
}
