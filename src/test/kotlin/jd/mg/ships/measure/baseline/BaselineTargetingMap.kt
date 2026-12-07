package jd.mg.ships.measure.baseline

import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult
import kotlin.random.Random

/**
 * Frozen copy of `TargetingMap` at commit d5e42ee, used only by [BaselineBot].
 *
 * What the bot knows about the enemy board, and where to shoot next.
 *
 * Scoring is a probability density: every placement of every ship still afloat that agrees with the
 * known cells adds weight to the unknown cells it covers. Once a ship is hit but not sunk, only
 * placements through the unresolved hits count, so the bot finishes that ship before hunting again.
 */
@Suppress("TooManyFunctions") // ADR 04, 10: fixed bot file list and short functions
internal class BaselineTargetingMap {

    /** What the bot knows about one enemy cell. */
    private enum class Cell {
        UNKNOWN,
        MISS,
        HIT,
        SUNK,
        EMPTY,
    }

    private val cells: MutableList<Cell> = unknownCells()
    private val remainingSizes: MutableList<Int> = FLEET_SIZES.toMutableList()

    /** Stores the result of one of our shots. */
    fun record(shot: Shot) {
        when (shot.result) {
            ShotResult.MISS -> {
                set(shot.position, Cell.MISS)
            }

            ShotResult.HIT -> {
                set(shot.position, Cell.HIT)
            }

            ShotResult.SUNK -> {
                recordSunk(shot)
            }
        }
    }

    /** Best cell among [available]; ties are broken at random so the bot is not predictable. */
    fun bestTarget(available: List<Position>, random: Random): Position {
        val scores: LongArray = scoreCells()
        val scored: MutableList<Position> = mutableListOf()
        for (position in available) {
            if (position.isOnBoard() && scores[index(position)] > 0) {
                scored.add(position)
            }
        }
        if (scored.isEmpty()) {
            return fallbackTarget(available, random)
        }
        var bestScore: Long = 0L
        for (position in scored) {
            if (scores[index(position)] > bestScore) {
                bestScore = scores[index(position)]
            }
        }
        val bestCells: MutableList<Position> = mutableListOf()
        for (position in scored) {
            if (scores[index(position)] == bestScore) {
                bestCells.add(position)
            }
        }
        return bestCells.random(random)
    }

    /** A SUNK without its ship (a broken engine) still counts as a hit rather than crashing. */
    private fun recordSunk(shot: Shot) {
        val sunkShip: ShipPlacement? = shot.sunkShip
        if (sunkShip == null) {
            set(shot.position, Cell.HIT)
        } else {
            recordSunkShip(sunkShip.cells(), sunkShip.size)
        }
    }

    private fun recordSunkShip(shipCells: List<Position>, size: Int) {
        for (cell in shipCells) {
            set(cell, Cell.SUNK)
        }
        // Ships never share an edge, so every unknown cell around a sunk ship is water.
        for (cell in shipCells) {
            for (neighbour in cell.edgeNeighbours()) {
                if (state(neighbour) == Cell.UNKNOWN) {
                    set(neighbour, Cell.EMPTY)
                }
            }
        }
        remainingSizes.remove(size)
    }

    private fun scoreCells(): LongArray {
        val scores: LongArray = LongArray(cells.size)
        var targetMode: Boolean = false
        for (cell in cells) {
            if (cell == Cell.HIT) {
                targetMode = true
            }
        }
        for (size in remainingSizes) {
            for (placement in placementsOnBoard(size)) {
                addPlacementWeight(placement.cells(), targetMode, scores)
            }
        }
        return scores
    }

    /** Adds the weight of one possible ship position to the unknown cells it covers. */
    private fun addPlacementWeight(
        shipCells: List<Position>,
        targetMode: Boolean,
        scores: LongArray,
    ) {
        if (!isConsistent(shipCells)) {
            return
        }
        var hits: Int = 0
        for (cell in shipCells) {
            if (state(cell) == Cell.HIT) {
                hits++
            }
        }
        if (targetMode && hits == 0) {
            return
        }
        val weight: Long = pow(HIT_WEIGHT, hits)
        for (cell in shipCells) {
            if (state(cell) == Cell.UNKNOWN) {
                scores[index(cell)] += weight
            }
        }
    }

    /**
     * A ship can lie only on unknown or hit cells, and no hit may touch it from outside:
     * a hit sharing an edge with the ship must belong to that same ship.
     */
    @Suppress("ReturnCount") // ADR 10: plain return in each branch
    private fun isConsistent(shipCells: List<Position>): Boolean {
        for (cell in shipCells) {
            val cellState: Cell = state(cell)
            if (cellState != Cell.UNKNOWN && cellState != Cell.HIT) {
                return false
            }
        }
        for (cell in shipCells) {
            if (touchesOuterHit(cell, shipCells)) {
                return false
            }
        }
        return true
    }

    private fun touchesOuterHit(cell: Position, shipCells: List<Position>): Boolean {
        for (neighbour in cell.edgeNeighbours()) {
            if (!shipCells.contains(neighbour) && state(neighbour) == Cell.HIT) {
                return true
            }
        }
        return false
    }

    /** Used only when no placement fits the knowledge; still prefers cells that may hold a ship. */
    @Suppress("ReturnCount") // ADR 10: plain return in each branch
    private fun fallbackTarget(available: List<Position>, random: Random): Position {
        val unknown: MutableList<Position> = mutableListOf()
        for (position in available) {
            if (position.isOnBoard() && state(position) == Cell.UNKNOWN) {
                unknown.add(position)
            }
        }
        val nextToHit: MutableList<Position> = mutableListOf()
        for (position in unknown) {
            if (isNextToHit(position)) {
                nextToHit.add(position)
            }
        }
        if (nextToHit.isNotEmpty()) {
            return nextToHit.random(random)
        }
        if (unknown.isNotEmpty()) {
            return unknown.random(random)
        }
        return available.random(random)
    }

    private fun isNextToHit(position: Position): Boolean {
        for (neighbour in position.edgeNeighbours()) {
            if (state(neighbour) == Cell.HIT) {
                return true
            }
        }
        return false
    }

    private fun state(position: Position): Cell {
        return cells[index(position)]
    }

    private fun set(position: Position, cell: Cell) {
        if (position.isOnBoard()) {
            cells[index(position)] = cell
        }
    }

    private fun unknownCells(): MutableList<Cell> {
        val unknown: MutableList<Cell> = ArrayList(BOARD_SIZE * BOARD_SIZE)
        while (unknown.size < BOARD_SIZE * BOARD_SIZE) {
            unknown.add(Cell.UNKNOWN)
        }
        return unknown
    }

    private fun index(position: Position): Int {
        return position.y * BOARD_SIZE + position.x
    }

    private fun pow(base: Long, exponent: Int): Long {
        var result: Long = 1L
        var step: Int = 0
        while (step < exponent) {
            result *= base
            step++
        }
        return result
    }

    private companion object {
        // Each extra unresolved hit covered makes a placement 20x likelier:
        // lines through several hits win.
        private const val HIT_WEIGHT: Long = 20L
    }
}
