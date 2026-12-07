package jd.mg.ships.measure

import jd.mg.ships.bot.TimedBot
import jd.mg.ships.game.EndReason
import jd.mg.ships.game.Game
import jd.mg.ships.game.GameListener
import jd.mg.ships.game.GameResult
import jd.mg.ships.game.PlayerId
import jd.mg.ships.tournament.api.Bot
import kotlin.random.Random
import kotlin.time.Duration

/**
 * Seeded full games through the engine. Game `i` seeds the measured bot with `i` and the
 * opponent with `i` + [OPPONENT_SEED_OFFSET], so the candidate and the baseline meet the same
 * opponents; the measured bot's side alternates every game and the first shooter every two
 * games, so each of the four combinations is a quarter of the games.
 */
internal class MatchRunner(private val parallel: ParallelGames) {

    /** [games] full games of [measured] against [opponent]. */
    fun play(measured: MeasuredBot, opponent: Opponent, games: Int): MatchSummary {
        val outcomes: List<GameOutcome> = parallel.runAll(games) { gameIndex: Int ->
            playOne(measured, opponent, gameIndex)
        }
        var wins: Int = 0
        var forfeits: Int = 0
        var slowest: Duration = Duration.ZERO
        val shotsInWins: MutableList<Int> = mutableListOf()
        for (outcome in outcomes) {
            if (outcome.won) {
                wins++
                shotsInWins.add(outcome.shots)
            }
            if (outcome.reason != EndReason.FLEET_SUNK) {
                forfeits++
            }
            if (outcome.slowestCall > slowest) {
                slowest = outcome.slowestCall
            }
        }
        val shotsInterval: Interval?
        if (shotsInWins.isEmpty()) {
            shotsInterval = null
        } else {
            shotsInterval = Statistics.meanInterval(shotsInWins)
        }
        return MatchSummary(
            measured = measured,
            opponent = opponent,
            games = games,
            wins = wins,
            winRate = Statistics.wilsonInterval(wins, games),
            shotsInWins = shotsInterval,
            forfeits = forfeits,
            slowestCall = slowest,
        )
    }

    /** Game [gameIndex], replayable from its index alone; [listener] sees the game's events. */
    fun playOne(
        measured: MeasuredBot,
        opponent: Opponent,
        gameIndex: Int,
        listener: GameListener = object : GameListener {},
    ): GameOutcome {
        val timed: TimedBot = TimedBot(measured.create(Random(gameIndex)))
        val enemy: Bot = opponent.create(Random(gameIndex + OPPONENT_SEED_OFFSET))
        val measuredIsPlayer1: Boolean = gameIndex % 2 == 0
        val player1First: Boolean = (gameIndex / 2) % 2 == 0
        val game: Game
        val measuredId: PlayerId
        if (measuredIsPlayer1) {
            game = Game(timed, enemy, listener, FirstShooterRandom(player1First))
            measuredId = PlayerId.PLAYER_1
        } else {
            game = Game(enemy, timed, listener, FirstShooterRandom(player1First))
            measuredId = PlayerId.PLAYER_2
        }
        val result: GameResult = game.play()
        return GameOutcome(
            measuredSide = measuredId,
            won = result.winner == measuredId,
            reason = result.reason,
            shots = result.shots.getValue(measuredId),
            slowestCall = timed.slowestCall,
        )
    }

    companion object {
        /** Keeps the opponent's seeds apart from the measured bot's. */
        const val OPPONENT_SEED_OFFSET: Int = 1_000_000
    }
}
