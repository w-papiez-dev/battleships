package jd.mg.ships.measure

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * The owner's acceptance rule, fixed before any candidate is measured: (a) the candidate beats
 * the frozen baseline with the lower 95% bound of its win rate above 50%; (b) against every
 * opponent type neither its solo shots-to-sink nor its win rate is worse than the baseline's
 * beyond noise, that is with the two 95% intervals apart; (c) its slowest call stays below
 * 300 ms; every game must also end by a sunk fleet.
 */
internal object Acceptance {

    /** Rule (c). */
    val CALL_LIMIT: Duration = 300.milliseconds

    private const val HALF: Double = 0.5

    /** One verdict per rule and opponent type; the candidate is accepted when all pass. */
    fun verdicts(solo: List<SoloSummary>, matches: List<MatchSummary>): List<Verdict> {
        val verdicts: MutableList<Verdict> = mutableListOf()
        val headToHead: MatchSummary = findMatch(matches, MeasuredBot.CANDIDATE, Opponent.BASELINE)
        verdicts.add(
            Verdict(
                rule = "(a) beats the baseline",
                passed = headToHead.winRate.low > HALF,
                detail = "win rate " + headToHead.winRate.asPercent().format(1) + " %",
            ),
        )
        for (opponent in Opponent.entries) {
            verdicts.add(shotsVerdict(solo, opponent))
            verdicts.add(winRateVerdict(matches, opponent))
        }
        verdicts.add(timeAndForfeitVerdict(solo, matches))
        return verdicts
    }

    private fun shotsVerdict(solo: List<SoloSummary>, placement: Opponent): Verdict {
        val candidate: Interval = findSolo(solo, MeasuredBot.CANDIDATE, placement).shotsToSink
        val baseline: Interval = findSolo(solo, MeasuredBot.BASELINE, placement).shotsToSink
        return Verdict(
            rule = "(b) shots to sink, ${placement.label} fleets",
            passed = candidate.low <= baseline.high,
            detail = "candidate ${candidate.format(2)} vs baseline ${baseline.format(2)}",
        )
    }

    private fun winRateVerdict(matches: List<MatchSummary>, opponent: Opponent): Verdict {
        val candidate: Interval =
            findMatch(matches, MeasuredBot.CANDIDATE, opponent).winRate.asPercent()
        val baseline: Interval =
            findMatch(matches, MeasuredBot.BASELINE, opponent).winRate.asPercent()
        return Verdict(
            rule = "(b) win rate vs ${opponent.label}",
            passed = candidate.high >= baseline.low,
            detail = "candidate ${candidate.format(1)} % vs baseline ${baseline.format(1)} %",
        )
    }

    private fun timeAndForfeitVerdict(
        solo: List<SoloSummary>,
        matches: List<MatchSummary>,
    ): Verdict {
        var slowest: Duration = Duration.ZERO
        var forfeits: Int = 0
        for (summary in solo) {
            if (summary.shooter == MeasuredBot.CANDIDATE && summary.slowestCall > slowest) {
                slowest = summary.slowestCall
            }
        }
        for (summary in matches) {
            if (summary.measured == MeasuredBot.CANDIDATE) {
                forfeits += summary.forfeits
                if (summary.slowestCall > slowest) {
                    slowest = summary.slowestCall
                }
            }
        }
        return Verdict(
            rule = "(c) slowest call below $CALL_LIMIT, no forfeit",
            passed = slowest < CALL_LIMIT && forfeits == 0,
            detail = "slowest ${MeasurementReport.millis(slowest)}, forfeits $forfeits",
        )
    }

    private fun findMatch(
        matches: List<MatchSummary>,
        measured: MeasuredBot,
        opponent: Opponent,
    ): MatchSummary {
        for (summary in matches) {
            if (summary.measured == measured && summary.opponent == opponent) {
                return summary
            }
        }
        throw IllegalArgumentException("no match of ${measured.label} vs ${opponent.label}")
    }

    private fun findSolo(
        solo: List<SoloSummary>,
        shooter: MeasuredBot,
        placement: Opponent,
    ): SoloSummary {
        for (summary in solo) {
            if (summary.shooter == shooter && summary.placement == placement) {
                return summary
            }
        }
        throw IllegalArgumentException("no solo run of ${shooter.label} at ${placement.label}")
    }
}
