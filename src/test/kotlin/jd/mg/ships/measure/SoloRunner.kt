package jd.mg.ships.measure

import jd.mg.ships.bot.TimedBot
import jd.mg.ships.game.FleetValidator
import jd.mg.ships.game.Ocean
import jd.mg.ships.game.Rules
import jd.mg.ships.tournament.api.Bot
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import kotlin.random.Random
import kotlin.time.Duration

/**
 * Solo shooting: the measured bot shoots alone at a fleet placed by an opponent type until the
 * fleet is sunk. Run `i` seeds the shooter with `i` and the placer with `i` +
 * [MatchRunner.OPPONENT_SEED_OFFSET], so the candidate and the baseline shoot at the same fleets.
 */
internal class SoloRunner(private val parallel: ParallelGames) {

    /** [games] solo runs of [shooter] at fleets placed by [placement]. */
    fun shoot(shooter: MeasuredBot, placement: Opponent, games: Int): SoloSummary {
        val runs: List<SoloRun> = parallel.runAll(games) { gameIndex: Int ->
            shootOne(shooter, placement, gameIndex)
        }
        val shots: MutableList<Int> = mutableListOf()
        var slowest: Duration = Duration.ZERO
        for (run in runs) {
            shots.add(run.shots)
            if (run.slowestCall > slowest) {
                slowest = run.slowestCall
            }
        }
        return SoloSummary(shooter, placement, games, Statistics.meanInterval(shots), slowest)
    }

    /** Solo run [gameIndex], replayable from its index alone. */
    fun shootOne(shooter: MeasuredBot, placement: Opponent, gameIndex: Int): SoloRun {
        val placer: Bot = placement.create(Random(gameIndex + MatchRunner.OPPONENT_SEED_OFFSET))
        val ocean: Ocean = Ocean(placeFleet(placer))
        val timed: TimedBot = TimedBot(shooter.create(Random(gameIndex)))
        var shots: Int = 0
        while (!ocean.allSunk()) {
            val target: Position = timed.chooseShot(ocean.availableTargets())
            check(ocean.canBeShot(target)) {
                "${shooter.label} shot at unavailable $target in solo run $gameIndex"
            }
            val shot: Shot = ocean.receiveShot(target)
            timed.onShotResult(shot)
            shots++
        }
        return SoloRun(shots, timed.slowestCall)
    }

    /** The fleet [placer] places, every ship checked by the engine's rules. */
    private fun placeFleet(placer: Bot): List<ShipPlacement> {
        val fleet: MutableList<ShipPlacement> = mutableListOf()
        while (fleet.size < Rules.FLEET_SIZES.size) {
            val remaining: List<Int> = FleetValidator.remainingSizes(fleet)
            val ship: ShipPlacement = placer.placeShip(fleet.toList(), remaining)
            check(FleetValidator.checkShip(fleet, ship, remaining) == null) {
                "placer proposed illegal $ship"
            }
            fleet.add(ship)
        }
        return fleet
    }
}
