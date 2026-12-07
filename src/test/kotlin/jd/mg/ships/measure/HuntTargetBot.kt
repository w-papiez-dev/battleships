package jd.mg.ships.measure

import jd.mg.ships.game.edgeNeighbours
import jd.mg.ships.tournament.api.Bot
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import kotlin.random.Random

/**
 * Test opponent: random legal fleet; searches random cells of one colour of the checkerboard,
 * then shoots around its unsunk hits, along the line once two hits are in a row.
 */
internal class HuntTargetBot(private val random: Random) : Bot {

    private val placer: FleetPlacer = FleetPlacer(random, false)
    private val knowledge: ShotKnowledge = ShotKnowledge()

    // Every ship covers at least two cells in a row, so one checkerboard colour finds them all.
    private val parity: Int = random.nextInt(2)

    /** The next ship of a random legal fleet. */
    override fun placeShip(
        ownFleet: List<ShipPlacement>,
        remainingShipSizes: List<Int>,
    ): ShipPlacement {
        return placer.nextShip(ownFleet)
    }

    /** A cell that finishes a hit ship, else a search cell, else any open cell. */
    @Suppress("ReturnCount") // ADR 10: plain return in each branch
    override fun chooseShot(availablePositions: List<Position>): Position {
        val targets: List<Position> = targetCells(availablePositions)
        if (targets.isNotEmpty()) {
            return targets.random(random)
        }
        val open: MutableList<Position> = mutableListOf()
        val search: MutableList<Position> = mutableListOf()
        for (position in availablePositions) {
            if (!knowledge.isClosed(position)) {
                open.add(position)
                if ((position.x + position.y) % 2 == parity) {
                    search.add(position)
                }
            }
        }
        if (search.isNotEmpty()) {
            return search.random(random)
        }
        if (open.isNotEmpty()) {
            return open.random(random)
        }
        return availablePositions.random(random)
    }

    /** Remembers the result. */
    override fun onShotResult(shot: Shot) {
        knowledge.record(shot)
    }

    /** Cells extending a line of two hits, or else cells next to any unsunk hit. */
    private fun targetCells(available: List<Position>): List<Position> {
        val lineEnds: MutableList<Position> = mutableListOf()
        val nextToHit: MutableList<Position> = mutableListOf()
        for (position in available) {
            if (knowledge.isClosed(position)) {
                continue
            }
            if (extendsLine(position)) {
                lineEnds.add(position)
            } else if (isNextToOpenHit(position)) {
                nextToHit.add(position)
            }
        }
        if (lineEnds.isNotEmpty()) {
            return lineEnds
        }
        return nextToHit
    }

    /** True when the two cells beyond [position] in one direction are both unsunk hits. */
    private fun extendsLine(position: Position): Boolean {
        for (neighbour in position.edgeNeighbours()) {
            val stepX: Int = neighbour.x - position.x
            val stepY: Int = neighbour.y - position.y
            val beyond: Position = Position(neighbour.x + stepX, neighbour.y + stepY)
            if (knowledge.openHits.contains(neighbour) && knowledge.openHits.contains(beyond)) {
                return true
            }
        }
        return false
    }

    private fun isNextToOpenHit(position: Position): Boolean {
        for (neighbour in position.edgeNeighbours()) {
            if (knowledge.openHits.contains(neighbour)) {
                return true
            }
        }
        return false
    }
}
