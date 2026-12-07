package jd.mg.ships.bot

import jd.mg.ships.tournament.api.Bot
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import kotlin.random.Random

/** Baseline opponent: random legal fleet, random shots. Test opponent for bot tests. */
internal class RandomBot(private val random: Random) : Bot {

    private val planner: FleetPlanner = FleetPlanner(random)

    /** Places the largest remaining ship at a random legal position. */
    override fun placeShip(
        ownFleet: List<ShipPlacement>,
        remainingShipSizes: List<Int>,
    ): ShipPlacement {
        val size = remainingShipSizes.max()
        val layout = planner.completeLayout(ownFleet, remainingShipSizes)
        if (layout != null) {
            val nextShip = layout.firstOrNull { ship ->
                ship !in ownFleet && ship.size == size
            }
            if (nextShip != null) {
                return nextShip
            }
        }
        return planner.legalPlacements(ownFleet, size).random(random)
    }

    /** Shoots a random available cell. */
    override fun chooseShot(availablePositions: List<Position>): Position {
        return availablePositions.random(random)
    }
}
