package jd.mg.ships.bot

import jd.mg.ships.measure.baseline.BaselineFleetPlanner
import jd.mg.ships.tournament.api.Bot
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import kotlin.random.Random

/** Baseline opponent: random legal fleet, random shots. Test opponent for bot tests. */
internal class RandomBot(private val random: Random) : Bot {

    // The frozen planner, not the bot's FleetPlanner: a placement candidate must not change
    // the fleets of the opponent it is measured against.
    private val planner: BaselineFleetPlanner = BaselineFleetPlanner(random)

    /** Places the largest remaining ship at a random legal position. */
    override fun placeShip(
        ownFleet: List<ShipPlacement>,
        remainingShipSizes: List<Int>,
    ): ShipPlacement {
        val size: Int = remainingShipSizes.max()
        val layout: List<ShipPlacement>? = planner.completeLayout(ownFleet, remainingShipSizes)
        if (layout != null) {
            for (ship in layout) {
                if (!ownFleet.contains(ship) && ship.size == size) {
                    return ship
                }
            }
        }
        return planner.legalPlacements(ownFleet, size).random(random)
    }

    /** Shoots a random available cell. */
    override fun chooseShot(availablePositions: List<Position>): Position {
        return availablePositions.random(random)
    }
}
