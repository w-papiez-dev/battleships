package jd.mg.ships.measure

import jd.mg.ships.bot.RandomBot
import jd.mg.ships.game.EndReason
import jd.mg.ships.game.FleetValidator
import jd.mg.ships.game.Game
import jd.mg.ships.game.GameResult
import jd.mg.ships.game.RecordingListener
import jd.mg.ships.game.fleetProblem
import jd.mg.ships.game.refereeAllBoardPositions
import jd.mg.ships.game.refereeEdgeNeighbours
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The edge-biased density opponent plays legally, chases hits and expects ships on the edge. */
class EdgeDensityBotTest {

    @Test
    fun `plays seeded games to a sunk fleet without an invalid move`() {
        for (seed in 0 until GAMES) {
            val listener: RecordingListener = RecordingListener()
            val bot: EdgeDensityBot = EdgeDensityBot(Random(seed))
            val game: Game = Game(bot, RandomBot(Random(seed)), listener, Random(seed))

            val result: GameResult = game.play()

            assertEquals(EndReason.FLEET_SUNK, result.reason, "seed $seed")
            assertEquals(emptyList(), listener.invalidMoves, "seed $seed")
        }
    }

    @Test
    fun `shoots next to a fresh hit`() {
        val hit: Position = Position(4, 5)
        for (seed in 0 until SHOT_SEEDS) {
            val bot: EdgeDensityBot = EdgeDensityBot(Random(seed))
            bot.onShotResult(Shot(hit, ShotResult.HIT))

            val next: Position = bot.chooseShot(boardWithout(hit))

            assertContains(refereeEdgeNeighbours(hit), next, "seed $seed")
        }
    }

    @Test
    fun `opens on a cell whose ships would touch the board edge`() {
        for (seed in 0 until SHOT_SEEDS) {
            val bot: EdgeDensityBot = EdgeDensityBot(Random(seed))

            val first: Position = bot.chooseShot(refereeAllBoardPositions())

            val nearEdge: Boolean = first.x <= NEAR_EDGE || first.y <= NEAR_EDGE ||
                first.x >= LAST_LINE - NEAR_EDGE || first.y >= LAST_LINE - NEAR_EDGE
            assertTrue(nearEdge, "seed $seed opened at $first")
        }
    }

    @Test
    fun `places a legal fleet with every ship on the board edge where the edge has room`() {
        for (seed in 0 until FLEET_SEEDS) {
            // given
            val bot: EdgeDensityBot = EdgeDensityBot(Random(seed))
            val fleet: MutableList<ShipPlacement> = mutableListOf()

            // when
            while (fleet.size < FLEET_SHIPS) {
                fleet.add(bot.placeShip(fleet.toList(), emptyList()))
            }

            // then
            assertNull(fleetProblem(fleet), "seed $seed")
            for (shipIndex in fleet.indices) {
                val ship: ShipPlacement = fleet[shipIndex]
                val placedBefore: List<ShipPlacement> = fleet.subList(0, shipIndex)
                if (edgeHadRoom(placedBefore, ship.size)) {
                    assertTrue(FleetLayouts.touchesBoardEdge(ship), "seed $seed ship $ship")
                }
            }
        }
    }

    private fun edgeHadRoom(placedBefore: List<ShipPlacement>, size: Int): Boolean {
        val remaining: List<Int> = FleetValidator.remainingSizes(placedBefore)
        for (placement in FleetLayouts.placementsOnBoard(size)) {
            val onEdge: Boolean = FleetLayouts.touchesBoardEdge(placement)
            if (onEdge && FleetValidator.checkShip(placedBefore, placement, remaining) == null) {
                return true
            }
        }
        return false
    }

    private fun boardWithout(excluded: Position): List<Position> {
        val positions: MutableList<Position> = mutableListOf()
        for (position in refereeAllBoardPositions()) {
            if (position != excluded) {
                positions.add(position)
            }
        }
        return positions
    }

    private companion object {
        private const val GAMES: Int = 30
        private const val SHOT_SEEDS: Int = 20
        private const val FLEET_SHIPS: Int = 10
        private const val FLEET_SEEDS: Int = 20
        private const val LAST_LINE: Int = 9

        // Cells within one line of the edge are covered by most edge-touching placements.
        private const val NEAR_EDGE: Int = 1
    }
}
