package jd.mg.ships.bot

import jd.mg.ships.game.Rules
import jd.mg.ships.game.refereeAllBoardPositions
import jd.mg.ships.game.refereeCells
import jd.mg.ships.game.refereeEdgeNeighbours
import jd.mg.ships.tournament.api.Direction
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The bot carries its own copy of the board rules (ADR 04); every test here compares that copy
 * with the engine's, so a change on one side only fails the build.
 */
class BotGeometryTest {

    // One ring beyond the board, so the edges of both copies are compared too.
    private val positionsAroundBoard: List<Position> = boardWithOuterRing()

    @Test
    fun `the bot's board size and fleet match the engine's rules`() {
        assertEquals(Rules.BOARD_SIZE, BOARD_SIZE)
        assertEquals(Rules.FLEET_SIZES, FLEET_SIZES)
    }

    @Test
    fun `the bot sees exactly the engine's board cells as on the board`() {
        val engineBoard: Set<Position> = refereeAllBoardPositions().toSet()
        for (position in positionsAroundBoard) {
            assertEquals(engineBoard.contains(position), position.isOnBoard(), "$position")
        }
    }

    @Test
    fun `the bot's edge neighbours of every board cell match the engine's`() {
        for (position in refereeAllBoardPositions()) {
            assertEquals(
                refereeEdgeNeighbours(position).toSet(),
                position.edgeNeighbours().toSet(),
                "$position",
            )
        }
    }

    @Test
    fun `the bot's ship cells match the engine's for every size, cell and direction`() {
        for (size in Rules.FLEET_SIZES.distinct()) {
            for (position in refereeAllBoardPositions()) {
                for (direction in Direction.entries) {
                    val ship: ShipPlacement = ShipPlacement(size, position, direction)
                    assertEquals(refereeCells(ship), ship.cells(), "$ship")
                }
            }
        }
    }

    private fun boardWithOuterRing(): List<Position> {
        val positions: MutableList<Position> = mutableListOf()
        for (y in -1..Rules.BOARD_SIZE) {
            for (x in -1..Rules.BOARD_SIZE) {
                positions.add(Position(x, y))
            }
        }
        return positions
    }
}
