package jd.mg.ships.bot

import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult
import kotlin.random.Random

/**
 * What the bot knows about the enemy board, and where to shoot next.
 *
 * Scoring is a probability density: every placement of every ship still afloat that agrees with the
 * known cells adds weight to the unknown cells it covers. Once a ship is hit but not sunk, only
 * placements through the unresolved hits count, so the bot finishes that ship before hunting again.
 */
@Suppress("TooManyFunctions") // ADR 04, 05: fixed bot file list and short functions.
internal class TargetingMap {

    /** What the bot knows about one enemy cell. */
    private enum class Cell {
        UNKNOWN,
        MISS,
        HIT,
        SUNK,
        EMPTY,
    }

    private val cells: Array<Cell> = Array(BOARD_SIZE * BOARD_SIZE) {
        Cell.UNKNOWN
    }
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
        val scores = scoreCells()
        val scored = available.filter { position ->
            position.isOnBoard() && scores[index(position)] > 0
        }
        if (scored.isEmpty()) {
            return fallbackTarget(available, random)
        }
        val bestScore = scored.maxOf { position ->
            scores[index(position)]
        }
        val bestCells = scored.filter { position ->
            scores[index(position)] == bestScore
        }
        return bestCells.random(random)
    }

    /** A SUNK without its ship (a broken engine) still counts as a hit rather than crashing. */
    private fun recordSunk(shot: Shot) {
        val sunkShip = shot.sunkShip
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
        val aroundShip = shipCells.flatMap { cell ->
            cell.edgeNeighbours()
        }
        for (cell in aroundShip) {
            if (state(cell) == Cell.UNKNOWN) {
                set(cell, Cell.EMPTY)
            }
        }
        remainingSizes.remove(size)
    }

    private fun scoreCells(): LongArray {
        val scores = LongArray(cells.size)
        val targetMode = cells.any { cell ->
            cell == Cell.HIT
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
        val hits = shipCells.count { cell ->
            state(cell) == Cell.HIT
        }
        if (targetMode && hits == 0) {
            return
        }
        val weight = pow(HIT_WEIGHT, hits)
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
    private fun isConsistent(shipCells: List<Position>): Boolean {
        val onOpenCells = shipCells.all { cell ->
            val cellState = state(cell)
            cellState == Cell.UNKNOWN || cellState == Cell.HIT
        }
        if (!onOpenCells) {
            return false
        }
        val touchesOuterHit = shipCells.any { cell ->
            cell.edgeNeighbours().any { neighbour ->
                neighbour !in shipCells && state(neighbour) == Cell.HIT
            }
        }
        return !touchesOuterHit
    }

    /** Used only when no placement fits the knowledge; still prefers cells that may hold a ship. */
    @Suppress("ReturnCount") // ADR 05: readability rule 7, plain `if` + `return`, no elvis chain.
    private fun fallbackTarget(available: List<Position>, random: Random): Position {
        val unknown = available.filter { position ->
            position.isOnBoard() && state(position) == Cell.UNKNOWN
        }
        val nextToHit = unknown.filter { position ->
            isNextToHit(position)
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
        return position.edgeNeighbours().any { neighbour ->
            state(neighbour) == Cell.HIT
        }
    }

    private fun state(position: Position): Cell {
        return cells[index(position)]
    }

    private fun set(position: Position, cell: Cell) {
        if (position.isOnBoard()) {
            cells[index(position)] = cell
        }
    }

    private fun index(position: Position): Int {
        return position.y * BOARD_SIZE + position.x
    }

    private fun pow(base: Long, exponent: Int): Long {
        var result = 1L
        repeat(exponent) {
            result *= base
        }
        return result
    }

    private companion object {
        // Each extra unresolved hit covered makes a placement 20x likelier:
        // lines through several hits win.
        const val HIT_WEIGHT = 20L
    }
}
