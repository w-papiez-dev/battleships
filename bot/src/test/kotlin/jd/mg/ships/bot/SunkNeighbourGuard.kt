package jd.mg.ships.bot

import jd.mg.ships.game.refereeCells
import jd.mg.ships.game.refereeEdgeNeighbours
import jd.mg.ships.tournament.api.Bot
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.Shot

/**
 * Wraps a bot and counts shots at cells next to an already sunk ship
 * while unknown cells were available.
 */
internal class SunkNeighbourGuard(private val bot: Bot) : Bot by bot {
    private val knownWater: MutableSet<Position> = mutableSetOf()

    /** Shots at known water taken while other cells were still open. */
    var violations: Int = 0
        private set

    /** Delegates the shot and counts it when it hits known water although other cells were open. */
    override fun chooseShot(availablePositions: List<Position>): Position {
        val shot = bot.chooseShot(availablePositions)
        val hasAlternative = availablePositions.any { position ->
            position !in knownWater
        }
        if (hasAlternative && shot in knownWater) {
            violations++
        }
        return shot
    }

    /** Learns the water around every sunk ship, then delegates. */
    override fun onShotResult(shot: Shot) {
        val sunkShip = shot.sunkShip
        if (sunkShip != null) {
            val shipCells = refereeCells(sunkShip)
            val aroundShip = shipCells.flatMap { cell ->
                refereeEdgeNeighbours(cell)
            }
            val water = aroundShip.filter { cell ->
                cell !in shipCells
            }
            knownWater.addAll(water)
        }
        bot.onShotResult(shot)
    }
}
