package jd.mg.ships.game

import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.Shot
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
        val ocean: Ocean = Ocean(FIXED_FLEET)
        assertEquals(ShotResult.MISS, ocean.receiveShot(Position(9, 9)).result)
        assertEquals(ShotResult.HIT, ocean.receiveShot(Position(9, 5)).result)
        val sunk: Shot = ocean.receiveShot(Position(9, 6))
        assertEquals(ShotResult.SUNK, sunk.result)
        assertEquals(FIXED_FLEET[6], sunk.sunkShip)
    }

    @Test
    fun `a cell can be shot only once`() {
        val ocean: Ocean = Ocean(FIXED_FLEET)
        ocean.receiveShot(Position(9, 9))
        assertFalse(ocean.canBeShot(Position(9, 9)))
        assertEquals(Rules.BOARD_SIZE * Rules.BOARD_SIZE - 1, ocean.availableTargets().size)
        assertFailsWith<IllegalArgumentException> {
            ocean.receiveShot(Position(9, 9))
        }
    }

    @Test
    fun `fleet is sunk only after every ship cell is hit`() {
        val ocean: Ocean = Ocean(FIXED_FLEET)
        val cells: MutableList<Position> = mutableListOf()
        for (ship in FIXED_FLEET) {
            cells.addAll(ship.cells())
        }
        for (index in 0 until cells.size - 1) {
            ocean.receiveShot(cells[index])
        }
        assertFalse(ocean.allSunk())
        ocean.receiveShot(cells[cells.size - 1])
        assertTrue(ocean.allSunk())
    }
}
