package jd.mg.ships.measure

import jd.mg.ships.game.Rules
import jd.mg.ships.game.cells
import jd.mg.ships.tournament.api.Bot
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import kotlin.random.Random

/**
 * Test opponent that assumes ships hug the board edge: it places its own ships along the edge
 * and scores cells by a probability density in which every placement touching the edge counts
 * [EDGE_WEIGHT] times.
 */
internal class EdgeDensityBot(private val random: Random) : Bot {

    private val placer: FleetPlacer = FleetPlacer(random, true)
    private val knowledge: ShotKnowledge = ShotKnowledge()

    /** The next ship of a random legal fleet whose ships touch the board edge. */
    override fun placeShip(
        ownFleet: List<ShipPlacement>,
        remainingShipSizes: List<Int>,
    ): ShipPlacement {
        return placer.nextShip(ownFleet)
    }

    /** The available cell with the highest edge-weighted density; ties at random. */
    override fun chooseShot(availablePositions: List<Position>): Position {
        val scores: LongArray = scoreCells()
        var bestScore: Long = 0L
        val bestCells: MutableList<Position> = mutableListOf()
        for (position in availablePositions) {
            val score: Long = scores[index(position)]
            if (score > bestScore) {
                bestScore = score
                bestCells.clear()
            }
            if (score == bestScore && score > 0L) {
                bestCells.add(position)
            }
        }
        if (bestCells.isEmpty()) {
            return availablePositions.random(random)
        }
        return bestCells.random(random)
    }

    /** Remembers the result. */
    override fun onShotResult(shot: Shot) {
        knowledge.record(shot)
    }

    private fun scoreCells(): LongArray {
        val scores: LongArray = LongArray(Rules.BOARD_SIZE * Rules.BOARD_SIZE)
        val targetMode: Boolean = knowledge.openHits.isNotEmpty()
        for (size in knowledge.remainingSizes) {
            for (placement in FleetLayouts.placementsOnBoard(size)) {
                addPlacementWeight(placement, targetMode, scores)
            }
        }
        return scores
    }

    /** Adds the weight of one possible ship to the cells it covers that are not hit yet. */
    private fun addPlacementWeight(ship: ShipPlacement, targetMode: Boolean, scores: LongArray) {
        val shipCells: List<Position> = ship.cells()
        var hits: Int = 0
        for (cell in shipCells) {
            if (knowledge.isClosed(cell)) {
                return
            }
            if (knowledge.openHits.contains(cell)) {
                hits++
            }
        }
        if (targetMode && hits == 0) {
            return
        }
        var weight: Long = 1L
        var step: Int = 0
        while (step < hits) {
            weight *= HIT_WEIGHT
            step++
        }
        if (FleetLayouts.touchesBoardEdge(ship)) {
            weight *= EDGE_WEIGHT
        }
        for (cell in shipCells) {
            if (!knowledge.openHits.contains(cell)) {
                scores[index(cell)] += weight
            }
        }
    }

    private fun index(position: Position): Int {
        return position.y * Rules.BOARD_SIZE + position.x
    }

    private companion object {
        // A placement through one more unsunk hit is this much likelier, so hit ships are
        // finished before the search goes on.
        private const val HIT_WEIGHT: Long = 20L

        // How much likelier the bot believes a ship touching the board edge is.
        private const val EDGE_WEIGHT: Long = 4L
    }
}
