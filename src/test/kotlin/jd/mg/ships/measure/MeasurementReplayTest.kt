package jd.mg.ships.measure

import jd.mg.ships.game.Game
import jd.mg.ships.game.PlayerId
import jd.mg.ships.game.RecordingListener
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** The measurement replays from its seeds and alternates sides and the first shooter. */
class MeasurementReplayTest {

    private val parallel: ParallelGames = ParallelGames(THREADS)

    @Test
    fun `the same game index replays the same full game`() {
        val runner: MatchRunner = MatchRunner(parallel)
        for (measured in MeasuredBot.entries) {
            for (opponent in Opponent.entries) {
                for (gameIndex in 0 until GAMES) {
                    val first: GameOutcome = runner.playOne(measured, opponent, gameIndex)
                    val again: GameOutcome = runner.playOne(measured, opponent, gameIndex)

                    val label: String = "$measured against ${opponent.label} game $gameIndex"
                    assertEquals(first.measuredSide, again.measuredSide, label)
                    assertEquals(first.won, again.won, label)
                    assertEquals(first.reason, again.reason, label)
                    assertEquals(first.shots, again.shots, label)
                }
            }
        }
    }

    @Test
    fun `the same run index replays the same solo shooting`() {
        val runner: SoloRunner = SoloRunner(parallel)
        for (measured in MeasuredBot.entries) {
            for (placement in Opponent.entries) {
                for (gameIndex in 0 until GAMES) {
                    val first: SoloRun = runner.shootOne(measured, placement, gameIndex)
                    val again: SoloRun = runner.shootOne(measured, placement, gameIndex)

                    val label: String = "$measured against ${placement.label} run $gameIndex"
                    assertEquals(first.shots, again.shots, label)
                }
            }
        }
    }

    @Test
    fun `a match summary counts its games and agrees with the single games`() {
        val runner: MatchRunner = MatchRunner(parallel)
        val summary: MatchSummary = runner.play(MeasuredBot.CANDIDATE, Opponent.RANDOM, GAMES)

        var wins: Int = 0
        for (gameIndex in 0 until GAMES) {
            if (runner.playOne(MeasuredBot.CANDIDATE, Opponent.RANDOM, gameIndex).won) {
                wins++
            }
        }
        assertEquals(GAMES, summary.games)
        assertEquals(wins, summary.wins)
        assertEquals(0, summary.forfeits)
    }

    @Test
    fun `four games in a row cover every side and first shooter of the measured bot`() {
        // given
        val runner: MatchRunner = MatchRunner(parallel)
        val expected: List<Pair<PlayerId, PlayerId>> = listOf(
            Pair(PlayerId.PLAYER_1, PlayerId.PLAYER_1),
            Pair(PlayerId.PLAYER_2, PlayerId.PLAYER_1),
            Pair(PlayerId.PLAYER_1, PlayerId.PLAYER_2),
            Pair(PlayerId.PLAYER_2, PlayerId.PLAYER_2),
        )

        for (gameIndex in 0 until SCHEDULE_GAMES) {
            val listener: RecordingListener = RecordingListener()

            // when
            val outcome: GameOutcome =
                runner.playOne(MeasuredBot.CANDIDATE, Opponent.RANDOM, gameIndex, listener)

            // then: side alternates every game, the first shooter every two games
            val sideAndFirst: Pair<PlayerId, PlayerId> =
                Pair(outcome.measuredSide, listener.shooters[0])
            assertEquals(expected[gameIndex], sideAndFirst, "game $gameIndex")
            val won: Boolean = listener.result?.winner == outcome.measuredSide
            assertEquals(won, outcome.won, "game $gameIndex")
        }
    }

    @Test
    fun `the first-shooter random lets either player shoot first`() {
        for (player1First in listOf(true, false)) {
            val listener: RecordingListener = RecordingListener()
            val game: Game = Game(
                MeasuredBot.CANDIDATE.create(Random(1)),
                MeasuredBot.BASELINE.create(Random(2)),
                listener,
                FirstShooterRandom(player1First),
            )

            game.play()

            val expected: PlayerId
            if (player1First) {
                expected = PlayerId.PLAYER_1
            } else {
                expected = PlayerId.PLAYER_2
            }
            assertEquals(expected, listener.shooters[0])
        }
    }

    @Test
    fun `the first-shooter random refuses any other draw`() {
        assertFailsWith<UnsupportedOperationException> {
            FirstShooterRandom(true).nextInt()
        }
    }

    @Test
    fun `parallel games come back in game order`() {
        val results: List<Int> = ParallelGames(THREADS).runAll(ORDER_GAMES) { gameIndex: Int ->
            gameIndex * gameIndex
        }

        val expected: MutableList<Int> = mutableListOf()
        for (gameIndex in 0 until ORDER_GAMES) {
            expected.add(gameIndex * gameIndex)
        }
        assertEquals(expected, results)
    }

    private companion object {
        private const val THREADS: Int = 2
        private const val GAMES: Int = 4
        private const val ORDER_GAMES: Int = 50

        // Side and first shooter repeat with a period of four games.
        private const val SCHEDULE_GAMES: Int = 4
    }
}
