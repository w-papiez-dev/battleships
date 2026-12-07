package jd.mg.ships.bot

import jd.mg.ships.game.EndReason
import jd.mg.ships.game.Game
import jd.mg.ships.game.GameListener
import jd.mg.ships.game.PlayerId
import jd.mg.ships.game.RecordingListener
import jd.mg.ships.game.Rules
import jd.mg.ships.game.fleetProblem
import jd.mg.ships.game.refereeAllBoardPositions
import jd.mg.ships.game.refereeCheckShip
import jd.mg.ships.game.refereeEdgeNeighbours
import jd.mg.ships.game.refereeRemainingSizes
import jd.mg.ships.tournament.api.Bot
import jd.mg.ships.tournament.api.Direction.HORIZONTAL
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
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** Placement, targeting, legality and speed of the tournament bot. */
class ProbabilityBotTest {

    @Test
    fun `places a legal fleet for many seeds`() {
        repeat(PLACEMENT_SEEDS) { seed ->
            val bot = ProbabilityBot(Random(seed))
            val fleet = mutableListOf<ShipPlacement>()
            while (fleet.size < Rules.FLEET_SIZES.size) {
                fleet.add(bot.placeShip(fleet.toList(), refereeRemainingSizes(fleet)))
            }
            assertNull(fleetProblem(fleet), "seed $seed produced $fleet")
        }
    }

    @Test
    fun `re-plans when the engine rejects a proposal`() {
        repeat(REJECTION_SEEDS) { seed ->
            val bot = ProbabilityBot(Random(seed))
            val fleet = mutableListOf<ShipPlacement>()
            var calls = 0
            val maxCalls = MAX_PROPOSALS_PER_SHIP * Rules.FLEET_SIZES.size
            while (fleet.size < Rules.FLEET_SIZES.size && calls < maxCalls) {
                val remaining = refereeRemainingSizes(fleet)
                val proposal = bot.placeShip(fleet.toList(), remaining)
                // Simulate an engine that refuses every first proposal of each ship.
                val accepted = calls % 2 == 1
                calls++
                if (accepted) {
                    assertNull(refereeCheckShip(fleet, proposal, remaining))
                    fleet.add(proposal)
                }
            }
            assertEquals(Rules.FLEET_SIZES.size, fleet.size, "seed $seed")
        }
    }

    @Test
    fun `continues a fleet it did not plan`() {
        val foreignStart = listOf(ShipPlacement(5, Position(2, 4), HORIZONTAL))
        val remaining = refereeRemainingSizes(foreignStart)
        val proposal = ProbabilityBot(Random(1)).placeShip(foreignStart, remaining)
        assertNull(refereeCheckShip(foreignStart, proposal, remaining))
    }

    @Test
    fun `always makes legal moves and wins against a random shooter in seeded games`() {
        var wins = 0
        repeat(MATCH_GAMES) { seed ->
            val listener = RecordingListener()
            val result = gameAgainstRandomBot(ProbabilityBot(Random(seed)), seed, listener).play()
            assertTrue(PlayerId.PLAYER_1 !in listener.invalidMoves, "seed $seed")
            assertEquals(EndReason.FLEET_SUNK, result.reason, "seed $seed")
            if (result.winner == PlayerId.PLAYER_1) {
                wins++
            }
        }
        assertTrue(
            wins >= MIN_WINS,
            "expected a near-certain win against RandomBot, got $wins of $MATCH_GAMES",
        )
    }

    @Test
    fun `chases a fresh hit along its neighbours`() {
        val bot = ProbabilityBot(Random(3))
        bot.onShotResult(Shot(Position(5, 5), ShotResult.HIT))
        val hit = Position(5, 5)
        val next = bot.chooseShot(refereeAllBoardPositions() - hit)
        assertContains(refereeEdgeNeighbours(hit), next, "shot $next is not next to the hit")
    }

    @Test
    fun `follows the line after two hits in a row`() {
        repeat(LINE_SEEDS) { seed ->
            // given
            val bot = ProbabilityBot(Random(seed))
            val hits = listOf(Position(4, 5), Position(5, 5))
            for (hit in hits) {
                bot.onShotResult(Shot(hit, ShotResult.HIT))
            }

            // when
            val next = bot.chooseShot(refereeAllBoardPositions() - hits.toSet())

            // then
            val lineEnds = listOf(Position(3, 5), Position(6, 5))
            assertContains(lineEnds, next, "seed $seed")
        }
    }

    @Test
    fun `never shoots water around a sunk ship while other cells remain`() {
        repeat(GUARD_GAMES) { seed ->
            val guard = SunkNeighbourGuard(ProbabilityBot(Random(seed)))
            gameAgainstRandomBot(guard, seed).play()
            assertEquals(0, guard.violations, "seed $seed")
        }
    }

    @Test
    fun `falls back to known water only when nothing else is left`() {
        val bot = ProbabilityBot(Random(5))
        val ship = ShipPlacement(2, Position(0, 0), HORIZONTAL)
        bot.onShotResult(Shot(Position(1, 0), ShotResult.SUNK, ship))
        val onlyWater = listOf(Position(0, 1), Position(2, 0))
        assertContains(onlyWater, bot.chooseShot(onlyWater))
    }

    @Test
    fun `odd results from a broken engine neither throw nor derail the next shot`() {
        // given
        val bot = ProbabilityBot(Random(9))
        val offBoardShip = ShipPlacement(3, Position(-4, 20), HORIZONTAL)
        val unknownSizeShip = ShipPlacement(UNKNOWN_SHIP_SIZE, Position(0, 9), HORIZONTAL)
        val oddResults = listOf(
            Shot(Position(3, 3), ShotResult.SUNK),
            Shot(Position(Rules.BOARD_SIZE, -1), ShotResult.HIT),
            Shot(Position(-4, 20), ShotResult.SUNK, offBoardShip),
            Shot(Position(0, 9), ShotResult.SUNK, unknownSizeShip),
        )

        // when
        for (shot in oddResults) {
            bot.onShotResult(shot)
        }
        val available = refereeAllBoardPositions() + Position(Rules.BOARD_SIZE, 0)
        val next = bot.chooseShot(available)

        // then
        assertContains(available, next)
    }

    @Test
    fun `answers every move far below the 500 ms limit`() {
        var slowest = Duration.ZERO
        repeat(TIMED_GAMES) { seed ->
            val timed = TimedBot(ProbabilityBot(Random(seed)))
            gameAgainstRandomBot(timed, seed).play()
            slowest = maxOf(slowest, timed.slowestCall)
        }
        assertTrue(slowest < SLOWEST_MOVE_BOUND, "slowest move took $slowest")
    }

    /** [player1] against RandomBot with the opponent and the first-shooter draw seeded. */
    private fun gameAgainstRandomBot(
        player1: Bot,
        seed: Int,
        listener: GameListener = RecordingListener(),
    ): Game {
        val player2 = RandomBot(Random(seed + OPPONENT_SEED_OFFSET))
        return Game(player1, player2, listener, Random(seed))
    }

    private companion object {
        const val PLACEMENT_SEEDS: Int = 300
        const val REJECTION_SEEDS: Int = 50
        const val LINE_SEEDS: Int = 20
        const val GUARD_GAMES: Int = 100
        const val TIMED_GAMES: Int = 50
        const val MATCH_GAMES: Int = 200
        const val UNKNOWN_SHIP_SIZE: Int = 7

        /** Each ship needs two proposals; twice that again leaves room for re-plans. */
        const val MAX_PROPOSALS_PER_SHIP: Int = 4

        /** 95 % of [MATCH_GAMES]: a random shooter needs far more shots than this bot. */
        const val MIN_WINS: Int = 190

        /** Keeps the opponent's random stream apart from the bot's own for the same seed. */
        const val OPPONENT_SEED_OFFSET: Int = 10_000

        /**
         * Well inside [Rules.MOVE_TIME_LIMIT] yet loose enough that a busy CI machine or a GC
         * pause does not fail the test; a real regression is many times slower.
         */
        val SLOWEST_MOVE_BOUND: Duration = 300.milliseconds
    }
}
