package jd.mg.ships.game

import jd.mg.ships.tournament.api.Bot
import jd.mg.ships.tournament.api.Direction.HORIZONTAL
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.test.fail
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * Engine rules: first shooter, alternating turns, winning,
 * forfeits on invalid moves and timeouts.
 */
class GameTest {
    private val listener: RecordingListener = RecordingListener()

    private fun play(
        player1: Bot,
        player2: Bot,
        seed: Int = DEFAULT_SEED,
        limit: Duration = Rules.MOVE_TIME_LIMIT,
    ): GameResult {
        val game: Game = Game(player1, player2, listener, Random(seed), limit)
        return game.play()
    }

    @Test
    fun `random draw picks the first shooter and turns always alternate`() {
        for (seed in 1..6) {
            val recorder: RecordingListener = RecordingListener()
            Game(sniper(), sniper(), recorder, Random(seed)).play()

            val expectedFirst: PlayerId
            if (Random(seed).nextBoolean()) {
                expectedFirst = PlayerId.PLAYER_1
            } else {
                expectedFirst = PlayerId.PLAYER_2
            }
            val shooters: List<PlayerId> = recorder.shooters
            assertEquals(expectedFirst, shooters[0])
            for (index in 0 until shooters.size - 1) {
                assertEquals(shooters[index].opponent(), shooters[index + 1])
            }
        }
    }

    @Test
    fun `turn passes even after a hit`() {
        play(sniper(), ScriptedBot())
        val shots: List<Pair<PlayerId, Shot>> = listener.shots
        for (index in 0 until shots.size - 1) {
            if (shots[index].first == PlayerId.PLAYER_1) {
                assertEquals(PlayerId.PLAYER_2, shots[index + 1].first)
                return
            }
        }
        fail("player 1 never shot before another shot")
    }

    @Test
    fun `sinking the last ship wins the game`() {
        val result: GameResult = play(sniper(), ScriptedBot())
        assertEquals(PlayerId.PLAYER_1, result.winner)
        assertEquals(EndReason.FLEET_SUNK, result.reason)
        assertEquals(Rules.FLEET_SIZES.sum(), result.shots.getValue(PlayerId.PLAYER_1))
        assertEquals(listener.result, result)
    }

    @Test
    fun `bot receives the sunk ship placement`() {
        val shooter: ScriptedBot = sniper()
        play(shooter, ScriptedBot())
        val sunk: MutableList<ShipPlacement> = mutableListOf()
        for (shot in shooter.results) {
            val sunkShip: ShipPlacement? = shot.sunkShip
            if (sunkShip != null) {
                sunk.add(sunkShip)
            }
        }
        assertEquals(FIXED_FLEET, sunk)
    }

    @Test
    fun `three invalid shots in a row lose the game`() {
        val offBoardShooter: ScriptedBot = ScriptedBot(
            shoot = { _: List<Position> ->
                Position(-1, 0)
            },
        )
        val result: GameResult = play(offBoardShooter, sniper())
        assertEquals(PlayerId.PLAYER_2, result.winner)
        assertEquals(EndReason.TOO_MANY_INVALID_MOVES, result.reason)
        assertEquals(threeInvalidMovesOfPlayer1(), listener.invalidMoves)
    }

    @Test
    fun `shooting an already shot cell is invalid`() {
        val sameCellShooter: ScriptedBot = ScriptedBot(
            shoot = { _: List<Position> ->
                Position(9, 9)
            },
        )
        val result: GameResult = play(sameCellShooter, ScriptedBot())
        assertEquals(EndReason.TOO_MANY_INVALID_MOVES, result.reason)
        assertEquals(PlayerId.PLAYER_2, result.winner)
        assertEquals(1, result.shots.getValue(PlayerId.PLAYER_1))
    }

    @Test
    fun `a valid move resets the invalid streak`() {
        // given
        var calls: Int = 0
        // Two bad answers before every good one: never three in a row, so the game goes on.
        val clumsy: ScriptedBot = ScriptedBot(
            shoot = { available: List<Position> ->
                val answer: Position
                if (calls % 3 < 2) {
                    answer = Position(42, 42)
                } else {
                    answer = available.first()
                }
                calls++
                answer
            },
        )
        val lastCellShooter: ScriptedBot = ScriptedBot(
            shoot = { available: List<Position> ->
                available.last()
            },
        )

        // when
        val result: GameResult = play(clumsy, lastCellShooter)

        // then
        assertEquals(EndReason.FLEET_SUNK, result.reason)
        assertTrue(listener.invalidMoves.size >= 2)
    }

    @Test
    fun `an exception in chooseShot counts as an invalid move`() {
        val brokenShooter: ScriptedBot = ScriptedBot(
            shoot = { _: List<Position> ->
                throw IllegalStateException("bot bug")
            },
        )
        val result: GameResult = play(brokenShooter, sniper())
        assertEquals(EndReason.TOO_MANY_INVALID_MOVES, result.reason)
        assertEquals(PlayerId.PLAYER_2, result.winner)
    }

    @Test
    fun `three invalid placements lose the game before any shot`() {
        val overlapping: MutableList<ShipPlacement> = mutableListOf()
        while (overlapping.size < Rules.FLEET_SIZES.size) {
            overlapping.add(ShipPlacement(2, Position(0, 0), HORIZONTAL))
        }
        val result: GameResult = play(ScriptedBot(fleet = overlapping), ScriptedBot())
        assertEquals(PlayerId.PLAYER_2, result.winner)
        assertEquals(EndReason.TOO_MANY_INVALID_MOVES, result.reason)
        assertTrue(listener.shots.isEmpty())
    }

    @Test
    fun `an exception in placeShip counts as an invalid placement`() {
        val brokenPlacer: ScriptedBot = ScriptedBot(
            place = { _: List<ShipPlacement> ->
                throw IllegalStateException("placement bug")
            },
        )
        val result: GameResult = play(brokenPlacer, ScriptedBot())
        assertEquals(PlayerId.PLAYER_2, result.winner)
        assertEquals(EndReason.TOO_MANY_INVALID_MOVES, result.reason)
        assertEquals(threeInvalidMovesOfPlayer1(), listener.invalidMoves)
        assertTrue(listener.shots.isEmpty())
    }

    @Test
    fun `a shot over the time limit loses the game`() {
        val slow: ScriptedBot = ScriptedBot(
            shoot = { available: List<Position> ->
                sleepUntilInterrupted()
                available.first()
            },
        )
        val result: GameResult = play(slow, ScriptedBot(), limit = SHORT_LIMIT)
        assertEquals(PlayerId.PLAYER_2, result.winner)
        assertEquals(EndReason.MOVE_TIMEOUT, result.reason)
    }

    @Test
    fun `a placement over the time limit loses the game`() {
        val slowPlacer: ScriptedBot = ScriptedBot(
            place = { ownFleet: List<ShipPlacement> ->
                sleepUntilInterrupted()
                FIXED_FLEET[ownFleet.size]
            },
        )
        val result: GameResult = play(slowPlacer, ScriptedBot(), limit = SHORT_LIMIT)
        assertEquals(PlayerId.PLAYER_2, result.winner)
        assertEquals(EndReason.MOVE_TIMEOUT, result.reason)
        assertTrue(listener.shots.isEmpty())
    }

    @Test
    fun `a shot result notification over the time limit loses the game`() {
        // given: the very first result is far from the final sinking
        val slowListener: ScriptedBot = ScriptedBot(
            afterResult = { _: Shot ->
                sleepUntilInterrupted()
            },
        )

        // when
        val result: GameResult = play(slowListener, ScriptedBot(), limit = SHORT_LIMIT)

        // then
        assertEquals(PlayerId.PLAYER_2, result.winner)
        assertEquals(EndReason.MOVE_TIMEOUT, result.reason)
        assertEquals(1, result.shots.getValue(PlayerId.PLAYER_1))
    }

    @Test
    fun `the final sinking wins even when its result notification times out`() {
        val shooter: ScriptedBot = sniper(
            onFinalSinking {
                sleepUntilInterrupted()
            },
        )
        val result: GameResult = play(shooter, ScriptedBot(), limit = SHORT_LIMIT)
        assertEquals(PlayerId.PLAYER_1, result.winner)
        assertEquals(EndReason.FLEET_SUNK, result.reason)
    }

    @Test
    fun `the final sinking wins even when its result notification throws`() {
        val shooter: ScriptedBot = sniper(
            onFinalSinking {
                throw IllegalStateException("notification bug")
            },
        )
        val result: GameResult = play(shooter, ScriptedBot())
        assertEquals(PlayerId.PLAYER_1, result.winner)
        assertEquals(EndReason.FLEET_SUNK, result.reason)
        assertEquals(listOf(PlayerId.PLAYER_1), listener.shotResultFailures)
    }

    @Test
    fun `an exception in onShotResult is reported but neither invalid nor losing`() {
        // given
        val shooter: ScriptedBot = sniper(
            afterResult = { _: Shot ->
                throw IllegalStateException("notification bug")
            },
        )

        // when
        val result: GameResult = play(shooter, ScriptedBot())

        // then
        assertEquals(PlayerId.PLAYER_1, result.winner)
        assertEquals(EndReason.FLEET_SUNK, result.reason)
        assertTrue(listener.invalidMoves.isEmpty())
        val ownShots: Int = result.shots.getValue(PlayerId.PLAYER_1)
        assertEquals(repeatedPlayer1(ownShots), listener.shotResultFailures)
    }

    @Test
    fun `a game can be played only once`() {
        val game: Game = Game(sniper(), ScriptedBot(), listener, Random(DEFAULT_SEED))
        game.play()
        assertFailsWith<IllegalStateException> {
            game.play()
        }
    }

    @Test
    fun `a non-positive time limit is rejected`() {
        val limits: List<Duration> = listOf(Duration.ZERO, (-1).milliseconds)
        for (limit in limits) {
            assertFailsWith<IllegalArgumentException>("limit $limit") {
                Game(ScriptedBot(), ScriptedBot(), moveTimeLimit = limit)
            }
        }
    }

    private fun threeInvalidMovesOfPlayer1(): List<PlayerId> {
        return repeatedPlayer1(Rules.MAX_CONSECUTIVE_INVALID_MOVES)
    }

    /** [PlayerId.PLAYER_1] [count] times. */
    private fun repeatedPlayer1(count: Int): List<PlayerId> {
        val players: MutableList<PlayerId> = mutableListOf()
        while (players.size < count) {
            players.add(PlayerId.PLAYER_1)
        }
        return players
    }

    /** Runs [action] only for the result that sinks the last enemy ship. */
    private fun onFinalSinking(action: () -> Unit): (Shot) -> Unit {
        var sunkShips: Int = 0
        return { shot: Shot ->
            if (shot.result == ShotResult.SUNK) {
                sunkShips++
            }
            if (sunkShips == Rules.FLEET_SIZES.size) {
                action()
            }
        }
    }

    private companion object {
        private const val DEFAULT_SEED: Int = 7

        /**
         * Half the real limit keeps timeout tests fast; a scripted move takes well under 50 ms,
         * so a GC or CI pause still has a fivefold margin before it fakes a timeout.
         */
        private val SHORT_LIMIT: Duration = 250.milliseconds
    }
}
