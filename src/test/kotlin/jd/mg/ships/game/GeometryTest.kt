package jd.mg.ships.game

import jd.mg.ships.tournament.api.Position
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Board edges of the engine's geometry: the last cell is on the board, one step further is not. */
class GeometryTest {

    @Test
    fun `cells on the last row and column are on the board, one step beyond is not`() {
        val last: Int = Rules.BOARD_SIZE - 1
        assertTrue(Position(0, 0).isOnBoard())
        assertTrue(Position(last, last).isOnBoard())
        for (outside in offBoard()) {
            assertFalse(outside.isOnBoard(), "$outside")
        }
    }

    private fun offBoard(): List<Position> {
        return listOf(
            Position(Rules.BOARD_SIZE, 0),
            Position(0, Rules.BOARD_SIZE),
            Position(-1, 0),
            Position(0, -1),
        )
    }
}
