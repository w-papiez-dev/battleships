package jd.mg.ships.bot

import jd.mg.ships.game.refereeCells
import jd.mg.ships.game.refereeEdgeNeighbours
import jd.mg.ships.tournament.api.Bot
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot

/**
 * Wraps a bot and counts shots at cells next to an already sunk ship
 * while unknown cells were available.
 */
internal class SunkNeighbourGuard(private val bot: Bot) : Bot {
    private val knownWater: MutableSet<Position> = mutableSetOf()

    /** Shots at known water taken while other cells were still open. */
    var violations: Int = 0
        private set

    /** Delegates the placement unchanged. */
    override fun placeShip(
        ownFleet: List<ShipPlacement>,
        remainingShipSizes: List<Int>,
    ): ShipPlacement {
        return bot.placeShip(ownFleet, remainingShipSizes)
    }

    /** Delegates the shot and counts it when it hits known water although other cells were open. */
    override fun chooseShot(availablePositions: List<Position>): Position {
        val shot: Position = bot.chooseShot(availablePositions)
        var hasAlternative: Boolean = false
        for (position in availablePositions) {
            if (!knownWater.contains(position)) {
                hasAlternative = true
            }
        }
        if (hasAlternative && knownWater.contains(shot)) {
            violations++
        }
        return shot
    }

    /** Learns the water around every sunk ship, then delegates. */
    override fun onShotResult(shot: Shot) {
        val sunkShip: ShipPlacement? = shot.sunkShip
        if (sunkShip != null) {
            val shipCells: List<Position> = refereeCells(sunkShip)
            for (cell in shipCells) {
                for (neighbour in refereeEdgeNeighbours(cell)) {
                    if (!shipCells.contains(neighbour)) {
                        knownWater.add(neighbour)
                    }
                }
            }
        }
        bot.onShotResult(shot)
    }
}
