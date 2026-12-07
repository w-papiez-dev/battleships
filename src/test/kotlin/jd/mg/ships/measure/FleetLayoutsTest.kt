package jd.mg.ships.measure

import jd.mg.ships.game.fleetProblem
import jd.mg.ships.tournament.api.ShipPlacement
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The fleets of the test opponents are legal, and the edge-hugging ones really hug the edge. */
class FleetLayoutsTest {

    @Test
    fun `random and edge-hugging fleets are legal for the engine`() {
        for (seed in 0 until FLEETS) {
            assertNull(fleetProblem(FleetLayouts.randomFleet(Random(seed), false)), "seed $seed")
            assertNull(fleetProblem(FleetLayouts.randomFleet(Random(seed), true)), "seed $seed")
        }
    }

    @Test
    fun `edge-hugging fleets put far more ships on the board edge than random fleets`() {
        var randomOnEdge: Int = 0
        var huggingOnEdge: Int = 0
        for (seed in 0 until FLEETS) {
            randomOnEdge += shipsOnEdge(FleetLayouts.randomFleet(Random(seed), false))
            huggingOnEdge += shipsOnEdge(FleetLayouts.randomFleet(Random(seed), true))
        }

        assertTrue(
            huggingOnEdge >= randomOnEdge + FLEETS * MORE_SHIPS_PER_FLEET,
            "edge-hugging $huggingOnEdge vs random $randomOnEdge ships on the edge",
        )
    }

    @Test
    fun `a placement on the outer row or column touches the board edge`() {
        val corner: ShipPlacement = FleetLayouts.placementsOnBoard(2)[0]
        assertTrue(FleetLayouts.touchesBoardEdge(corner), "$corner")
    }

    private fun shipsOnEdge(fleet: List<ShipPlacement>): Int {
        var count: Int = 0
        for (ship in fleet) {
            if (FleetLayouts.touchesBoardEdge(ship)) {
                count++
            }
        }
        return count
    }

    private companion object {
        private const val FLEETS: Int = 50

        // Measured on these seeds: about 5 of 10 ships of a random fleet touch the edge, almost
        // all of an edge-hugging fleet; two more per fleet leaves a wide margin.
        private const val MORE_SHIPS_PER_FLEET: Int = 2
    }
}
