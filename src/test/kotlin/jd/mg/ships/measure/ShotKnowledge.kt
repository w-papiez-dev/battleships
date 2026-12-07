package jd.mg.ships.measure

import jd.mg.ships.game.Rules
import jd.mg.ships.game.cells
import jd.mg.ships.game.edgeNeighbours
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult

/** What a test opponent knows about the enemy board from the results of its own shots. */
internal class ShotKnowledge {

    private val water: MutableSet<Position> = mutableSetOf()
    private val sunkCells: MutableSet<Position> = mutableSetOf()
    private val _openHits: MutableSet<Position> = mutableSetOf()
    private val _remainingSizes: MutableList<Int> = Rules.FLEET_SIZES.toMutableList()

    /** Hits that belong to a ship not sunk yet. */
    val openHits: Set<Position>
        get() {
            return _openHits
        }

    /** Sizes of the enemy ships still afloat. */
    val remainingSizes: List<Int>
        get() {
            return _remainingSizes
        }

    /** Stores the result of one own shot. */
    fun record(shot: Shot) {
        when (shot.result) {
            ShotResult.MISS -> {
                water.add(shot.position)
            }

            ShotResult.HIT -> {
                _openHits.add(shot.position)
            }

            ShotResult.SUNK -> {
                recordSunk(shot)
            }
        }
    }

    /** True when [position] is known water or part of a sunk ship, so no ship can lie there. */
    fun isClosed(position: Position): Boolean {
        return water.contains(position) || sunkCells.contains(position)
    }

    private fun recordSunk(shot: Shot) {
        val sunkShip: ShipPlacement? = shot.sunkShip
        if (sunkShip == null) {
            _openHits.add(shot.position)
            return
        }
        for (cell in sunkShip.cells()) {
            _openHits.remove(cell)
            sunkCells.add(cell)
        }
        // Ships never share an edge, so every cell around a sunk ship is water.
        for (cell in sunkShip.cells()) {
            for (neighbour in cell.edgeNeighbours()) {
                if (!sunkCells.contains(neighbour)) {
                    water.add(neighbour)
                }
            }
        }
        _remainingSizes.remove(sunkShip.size)
    }
}
