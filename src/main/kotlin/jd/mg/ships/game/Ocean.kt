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
    private val cellsLeft: IntArray = IntArray(ships.size) { shipIndex ->
        ships[shipIndex].size
    }
    private val shotCells: MutableSet<Position> = mutableSetOf()

    /** Cells not shot yet. */
    fun availableTargets(): List<Position> {
        return allBoardPositions().filter { position ->
            position !in shotCells
        }
    }

    /** True when [position] is on the board and was not shot yet. */
    fun canBeShot(position: Position): Boolean {
        return position.isOnBoard() && position !in shotCells
    }

    /** Fires at [position] and returns miss, hit or sunk (with the sunk ship). */
    fun receiveShot(position: Position): Shot {
        require(canBeShot(position)) {
            "Illegal target $position"
        }
        shotCells.add(position)
        val shipIndex = shipIndexAt[position]
        if (shipIndex == null) {
            return Shot(position, ShotResult.MISS)
        }
        cellsLeft[shipIndex]--
        return if (cellsLeft[shipIndex] == 0) {
            Shot(position, ShotResult.SUNK, ships[shipIndex])
        } else {
            Shot(position, ShotResult.HIT)
        }
    }

    /** True when every cell of every ship has been hit. */
    fun allSunk(): Boolean {
        return cellsLeft.all { cellCount ->
            cellCount == 0
        }
    }

    private fun indexShipCells(ships: List<ShipPlacement>): Map<Position, Int> {
        val index = mutableMapOf<Position, Int>()
        for ((shipIndex, ship) in ships.withIndex()) {
            for (cell in ship.cells()) {
                index[cell] = shipIndex
            }
        }
        return index
    }
}
