package jd.mg.ships.game

import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShotResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Shot results, shot bookkeeping and the end-of-fleet check of [Ocean]. */
class OceanTest {
    @Test
    fun `reports miss, hit and sunk with the exact ship`() {
        val ocean = Ocean(FIXED_FLEET)
        assertEquals(ShotResult.MISS, ocean.receiveShot(Position(9, 9)).result)
        assertEquals(ShotResult.HIT, ocean.receiveShot(Position(9, 5)).result)
        val sunk = ocean.receiveShot(Position(9, 6))
        assertEquals(ShotResult.SUNK, sunk.result)
        assertEquals(FIXED_FLEET[6], sunk.sunkShip)
    }

    @Test
    fun `a cell can be shot only once`() {
        val ocean = Ocean(FIXED_FLEET)
        ocean.receiveShot(Position(9, 9))
        assertFalse(ocean.canBeShot(Position(9, 9)))
        assertEquals(Rules.BOARD_SIZE * Rules.BOARD_SIZE - 1, ocean.availableTargets().size)
        assertFailsWith<IllegalArgumentException> {
            ocean.receiveShot(Position(9, 9))
        }
    }

    @Test
    fun `fleet is sunk only after every ship cell is hit`() {
        val ocean = Ocean(FIXED_FLEET)
        val cells = FIXED_FLEET.flatMap { ship ->
            ship.cells()
        }
        for (cell in cells.dropLast(1)) {
            ocean.receiveShot(cell)
        }
        assertFalse(ocean.allSunk())
        ocean.receiveShot(cells.last())
        assertTrue(ocean.allSunk())
    }
}
