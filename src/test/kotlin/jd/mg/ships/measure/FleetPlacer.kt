package jd.mg.ships.measure

import jd.mg.ships.tournament.api.ShipPlacement
import kotlin.random.Random

/** Plans a whole fleet at the first placeShip call and hands it out one ship per call. */
internal class FleetPlacer(private val random: Random, private val hugEdges: Boolean) {

    private var plan: List<ShipPlacement> = emptyList()

    /** The next planned ship not yet in [ownFleet]; a new plan starts with an empty fleet. */
    fun nextShip(ownFleet: List<ShipPlacement>): ShipPlacement {
        if (ownFleet.isEmpty()) {
            plan = FleetLayouts.randomFleet(random, hugEdges)
        }
        for (ship in plan) {
            if (!ownFleet.contains(ship)) {
                return ship
            }
        }
        error("every planned ship is already placed")
    }
}
