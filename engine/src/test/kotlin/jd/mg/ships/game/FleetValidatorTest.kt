package jd.mg.ships.game

import jd.mg.ships.tournament.api.Direction.HORIZONTAL
import jd.mg.ships.tournament.api.Direction.VERTICAL
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Placement rules: board bounds, overlaps, shared edges, corners and fleet composition. */
class FleetValidatorTest {
    private val carrier: ShipPlacement = ShipPlacement(5, Position(0, 0), HORIZONTAL)
    private val remaining: List<Int> = Rules.FLEET_SIZES.drop(1)

    private fun check(candidate: ShipPlacement): PlacementViolation? {
        return FleetValidator.checkShip(listOf(carrier), candidate, remaining)
    }

    @Test
    fun `accepts the fixed test fleet`() {
        assertNull(fleetProblem(FIXED_FLEET))
    }

    @Test
    fun `rejects a ship sharing a long edge`() {
        assertEquals(
            PlacementViolation.TOUCHES_EDGE,
            check(ShipPlacement(2, Position(0, 1), HORIZONTAL)),
        )
    }

    @Test
    fun `rejects a ship touching the end of another ship`() {
        assertEquals(
            PlacementViolation.TOUCHES_EDGE,
            check(ShipPlacement(2, Position(5, 0), HORIZONTAL)),
        )
    }

    @Test
    fun `allows ships touching only at corners`() {
        assertNull(check(ShipPlacement(2, Position(5, 1), VERTICAL)))
    }

    @Test
    fun `rejects ships leaving the board`() {
        assertEquals(
            PlacementViolation.OUT_OF_BOUNDS,
            check(ShipPlacement(2, Position(9, 5), HORIZONTAL)),
        )
        assertEquals(
            PlacementViolation.OUT_OF_BOUNDS,
            check(ShipPlacement(3, Position(4, 8), VERTICAL)),
        )
        assertEquals(
            PlacementViolation.OUT_OF_BOUNDS,
            check(ShipPlacement(2, Position(-1, 5), HORIZONTAL)),
        )
    }

    @Test
    fun `rejects overlapping ships`() {
        assertEquals(PlacementViolation.OVERLAP, check(ShipPlacement(3, Position(2, 0), VERTICAL)))
    }

    @Test
    fun `rejects a size that is not left to place`() {
        assertEquals(
            PlacementViolation.SIZE_NOT_REMAINING,
            check(ShipPlacement(5, Position(0, 5), HORIZONTAL)),
        )
    }

    @Test
    fun `rejects a fleet with the wrong composition`() {
        assertEquals(WRONG_COMPOSITION, fleetProblem(FIXED_FLEET.drop(1)))
        val twoCarriers = FIXED_FLEET.dropLast(1) + ShipPlacement(5, Position(4, 9), HORIZONTAL)
        assertEquals(WRONG_COMPOSITION, fleetProblem(twoCarriers))
    }

    @Test
    fun `rejects a fleet of the right composition with touching ships`() {
        val touching = FIXED_FLEET.dropLast(1) + ShipPlacement(2, Position(0, 1), HORIZONTAL)
        val expected = "${touching.last()}: ${PlacementViolation.TOUCHES_EDGE}"
        assertEquals(expected, fleetProblem(touching))
    }

    @Test
    fun `lists remaining sizes largest first`() {
        assertEquals(
            listOf(4, 3, 3, 3, 2, 2, 2, 2),
            FleetValidator.remainingSizes(FIXED_FLEET.take(2)),
        )
    }
}
