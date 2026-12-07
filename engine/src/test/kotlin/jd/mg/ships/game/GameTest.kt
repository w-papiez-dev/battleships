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
        return Game(player1, player2, listener, Random(seed), limit).play()
    }

    @Test
    fun `random draw picks the first shooter and turns always alternate`() {
        for (seed in 1..6) {
            val recorder = RecordingListener()
            Game(sniper(), sniper(), recorder, Random(seed)).play()

            val expectedFirst = if (Random(seed).nextBoolean()) {
                PlayerId.PLAYER_1
            } else {
                PlayerId.PLAYER_2
            }
            assertEquals(expectedFirst, recorder.shooters.first())
            for ((previous, next) in recorder.shooters.zipWithNext()) {
                assertEquals(previous.opponent(), next)
            }
        }
    }

    @Test
    fun `turn passes even after a hit`() {
        play(sniper(), ScriptedBot())
        val consecutiveShots = listener.shots.zipWithNext()
        val firstShotOfPlayer1 = consecutiveShots.first { (first, _) ->
            first.first == PlayerId.PLAYER_1
        }
        assertEquals(PlayerId.PLAYER_2, firstShotOfPlayer1.second.first)
    }

    @Test
    fun `sinking the last ship wins the game`() {
        val result = play(sniper(), ScriptedBot())
        assertEquals(PlayerId.PLAYER_1, result.winner)
        assertEquals(EndReason.FLEET_SUNK, result.reason)
        assertEquals(Rules.FLEET_SIZES.sum(), result.shots.getValue(PlayerId.PLAYER_1))
        assertEquals(listener.result, result)
    }

    @Test
    fun `bot receives the sunk ship placement`() {
        val shooter = sniper()
        play(shooter, ScriptedBot())
        val sunk = shooter.results.mapNotNull { it.sunkShip }
        assertEquals(FIXED_FLEET, sunk)
    }

    @Test
    fun `three invalid shots in a row lose the game`() {
        val offBoardShooter = ScriptedBot { _ ->
            Position(-1, 0)
        }
        val result = play(offBoardShooter, sniper())
        assertEquals(PlayerId.PLAYER_2, result.winner)
        assertEquals(EndReason.TOO_MANY_INVALID_MOVES, result.reason)
        assertEquals(threeInvalidMovesOfPlayer1(), listener.invalidMoves)
    }

    @Test
    fun `shooting an already shot cell is invalid`() {
        val sameCellShooter = ScriptedBot { _ ->
            Position(9, 9)
        }
        val result = play(sameCellShooter, ScriptedBot())
        assertEquals(EndReason.TOO_MANY_INVALID_MOVES, result.reason)
        assertEquals(PlayerId.PLAYER_2, result.winner)
        assertEquals(1, result.shots.getValue(PlayerId.PLAYER_1))
    }

    @Test
    fun `a valid move resets the invalid streak`() {
        // given
        var calls = 0
        // Two bad answers before every good one: never three in a row, so the game goes on.
        val clumsy = ScriptedBot { available ->
            val answer = if (calls % 3 < 2) {
                Position(42, 42)
            } else {
                available.first()
            }
            calls++
            answer
        }
        val lastCellShooter = ScriptedBot { available ->
            available.last()
        }

        // when
        val result = play(clumsy, lastCellShooter)

        // then
        assertEquals(EndReason.FLEET_SUNK, result.reason)
        assertTrue(listener.invalidMoves.size >= 2)
    }

    @Test
    fun `an exception in chooseShot counts as an invalid move`() {
        val brokenShooter = ScriptedBot { _ ->
            error("bot bug")
        }
        val result = play(brokenShooter, sniper())
        assertEquals(EndReason.TOO_MANY_INVALID_MOVES, result.reason)
        assertEquals(PlayerId.PLAYER_2, result.winner)
    }

    @Test
    fun `three invalid placements lose the game before any shot`() {
        val overlapping = List(Rules.FLEET_SIZES.size) { _ ->
            ShipPlacement(2, Position(0, 0), HORIZONTAL)
        }
        val result = play(ScriptedBot(fleet = overlapping), ScriptedBot())
        assertEquals(PlayerId.PLAYER_2, result.winner)
        assertEquals(EndReason.TOO_MANY_INVALID_MOVES, result.reason)
        assertTrue(listener.shots.isEmpty())
    }

    @Test
    fun `an exception in placeShip counts as an invalid placement`() {
        val brokenPlacer = ScriptedBot(place = { _ ->
            error("placement bug")
        })
        val result = play(brokenPlacer, ScriptedBot())
        assertEquals(PlayerId.PLAYER_2, result.winner)
        assertEquals(EndReason.TOO_MANY_INVALID_MOVES, result.reason)
        assertEquals(threeInvalidMovesOfPlayer1(), listener.invalidMoves)
        assertTrue(listener.shots.isEmpty())
    }

    @Test
    fun `a shot over the time limit loses the game`() {
        val slow = ScriptedBot { available ->
            sleepUntilInterrupted()
            available.first()
        }
        val result = play(slow, ScriptedBot(), limit = SHORT_LIMIT)
        assertEquals(PlayerId.PLAYER_2, result.winner)
        assertEquals(EndReason.MOVE_TIMEOUT, result.reason)
    }

    @Test
    fun `a placement over the time limit loses the game`() {
        val slowPlacer = ScriptedBot(place = { ownFleet ->
            sleepUntilInterrupted()
            FIXED_FLEET[ownFleet.size]
        })
        val result = play(slowPlacer, ScriptedBot(), limit = SHORT_LIMIT)
        assertEquals(PlayerId.PLAYER_2, result.winner)
        assertEquals(EndReason.MOVE_TIMEOUT, result.reason)
        assertTrue(listener.shots.isEmpty())
    }

    @Test
    fun `a shot result notification over the time limit loses the game`() {
        // given: the very first result is far from the final sinking
        val slowListener = ScriptedBot(afterResult = { _ ->
            sleepUntilInterrupted()
        })

        // when
        val result = play(slowListener, ScriptedBot(), limit = SHORT_LIMIT)

        // then
        assertEquals(PlayerId.PLAYER_2, result.winner)
        assertEquals(EndReason.MOVE_TIMEOUT, result.reason)
        assertEquals(1, result.shots.getValue(PlayerId.PLAYER_1))
    }

    @Test
    fun `the final sinking wins even when its result notification times out`() {
        val shooter = sniper(
            onFinalSinking {
                sleepUntilInterrupted()
            },
        )
        val result = play(shooter, ScriptedBot(), limit = SHORT_LIMIT)
        assertEquals(PlayerId.PLAYER_1, result.winner)
        assertEquals(EndReason.FLEET_SUNK, result.reason)
    }

    @Test
    fun `the final sinking wins even when its result notification throws`() {
        val shooter = sniper(
            onFinalSinking {
                error("notification bug")
            },
        )
        val result = play(shooter, ScriptedBot())
        assertEquals(PlayerId.PLAYER_1, result.winner)
        assertEquals(EndReason.FLEET_SUNK, result.reason)
        assertEquals(listOf(PlayerId.PLAYER_1), listener.shotResultFailures)
    }

    @Test
    fun `an exception in onShotResult is reported but neither invalid nor losing`() {
        // given
        val shooter = sniper { _ ->
            error("notification bug")
        }

        // when
        val result = play(shooter, ScriptedBot())

        // then
        assertEquals(PlayerId.PLAYER_1, result.winner)
        assertEquals(EndReason.FLEET_SUNK, result.reason)
        assertTrue(listener.invalidMoves.isEmpty())
        val ownShots = result.shots.getValue(PlayerId.PLAYER_1)
        val everyShotFailed = List(ownShots) {
            PlayerId.PLAYER_1
        }
        assertEquals(everyShotFailed, listener.shotResultFailures)
    }

    @Test
    fun `a game can be played only once`() {
        val game = Game(sniper(), ScriptedBot(), listener, Random(DEFAULT_SEED))
        game.play()
        assertFailsWith<IllegalStateException> {
            game.play()
        }
    }

    @Test
    fun `a non-positive time limit is rejected`() {
        for (limit in listOf(Duration.ZERO, (-1).milliseconds)) {
            assertFailsWith<IllegalArgumentException>("limit $limit") {
                Game(ScriptedBot(), ScriptedBot(), moveTimeLimit = limit)
            }
        }
    }

    private fun threeInvalidMovesOfPlayer1(): List<PlayerId> {
        return List(Rules.MAX_CONSECUTIVE_INVALID_MOVES) {
            PlayerId.PLAYER_1
        }
    }

    /** Runs [action] only for the result that sinks the last enemy ship. */
    private fun onFinalSinking(action: () -> Unit): (Shot) -> Unit {
        var sunkShips = 0
        return { shot ->
            if (shot.result == ShotResult.SUNK) {
                sunkShips++
            }
            if (sunkShips == Rules.FLEET_SIZES.size) {
                action()
            }
        }
    }

    private companion object {
        const val DEFAULT_SEED: Int = 7

        /**
         * Half the real limit keeps timeout tests fast; a scripted move takes well under 50 ms,
         * so a GC or CI pause still has a fivefold margin before it fakes a timeout.
         */
        val SHORT_LIMIT: Duration = 250.milliseconds
    }
}
