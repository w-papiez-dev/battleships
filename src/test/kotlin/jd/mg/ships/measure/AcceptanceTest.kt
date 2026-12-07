package jd.mg.ships.measure

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** The acceptance rule fixed in advance decides on the 95% intervals, not on the means alone. */
class AcceptanceTest {

    private val sameShots: Interval = Interval(51.0, 50.7, 51.3)

    @Test
    fun `a candidate whose lower bound against the baseline is above half is accepted`() {
        val verdicts: List<Verdict> = Acceptance.verdicts(
            soloSummaries(sameShots),
            matchSummaries(Interval(0.55, 0.52, 0.58)),
        )

        assertEquals(emptyList(), failedRules(verdicts))
    }

    @Test
    fun `more wins than losses are not enough while the lower bound is at or below half`() {
        val verdicts: List<Verdict> = Acceptance.verdicts(
            soloSummaries(sameShots),
            matchSummaries(Interval(0.52, 0.49, 0.55)),
        )

        assertEquals(listOf("(a) beats the baseline"), failedRules(verdicts))
    }

    @Test
    fun `slower sinking beyond noise against one placement rejects the candidate`() {
        // given: the candidate's interval lies wholly above the baseline's on RandomBot fleets
        val solo: MutableList<SoloSummary> = soloSummaries(sameShots)
        solo.add(0, solo(MeasuredBot.CANDIDATE, Opponent.RANDOM, Interval(52.0, 51.7, 52.3)))
        solo.removeAt(1)

        // when
        val verdicts: List<Verdict> =
            Acceptance.verdicts(solo, matchSummaries(Interval(0.55, 0.52, 0.58)))

        // then
        assertEquals(listOf("(b) shots to sink, RandomBot fleets"), failedRules(verdicts))
    }

    @Test
    fun `overlapping shot intervals count as noise`() {
        val solo: MutableList<SoloSummary> = soloSummaries(sameShots)
        solo.add(0, solo(MeasuredBot.CANDIDATE, Opponent.RANDOM, Interval(51.4, 51.1, 51.7)))
        solo.removeAt(1)

        val verdicts: List<Verdict> =
            Acceptance.verdicts(solo, matchSummaries(Interval(0.55, 0.52, 0.58)))

        assertEquals(emptyList(), failedRules(verdicts))
    }

    @Test
    fun `fewer wins beyond noise against one opponent type rejects the candidate`() {
        // given: the candidate's win rate interval lies wholly below the baseline's
        val matches: MutableList<MatchSummary> = matchSummaries(Interval(0.55, 0.52, 0.58))
        replaceMatch(matches, match(MeasuredBot.CANDIDATE, Opponent.EDGE_DENSITY, LOWER_WIN_RATE))
        replaceMatch(matches, match(MeasuredBot.BASELINE, Opponent.EDGE_DENSITY, HIGHER_WIN_RATE))

        // when
        val verdicts: List<Verdict> = Acceptance.verdicts(soloSummaries(sameShots), matches)

        // then
        assertEquals(listOf("(b) win rate vs EdgeDensityBot"), failedRules(verdicts))
    }

    @Test
    fun `overlapping win rate intervals count as noise`() {
        val matches: MutableList<MatchSummary> = matchSummaries(Interval(0.55, 0.52, 0.58))
        val lower: Interval = Interval(0.15, 0.13, 0.17)
        replaceMatch(matches, match(MeasuredBot.CANDIDATE, Opponent.EDGE_DENSITY, lower))
        replaceMatch(matches, match(MeasuredBot.BASELINE, Opponent.EDGE_DENSITY, HIGHER_WIN_RATE))

        val verdicts: List<Verdict> = Acceptance.verdicts(soloSummaries(sameShots), matches)

        assertEquals(emptyList(), failedRules(verdicts))
    }

    @Test
    fun `a call of 300 ms or more rejects the candidate`() {
        val solo: MutableList<SoloSummary> = soloSummaries(sameShots)
        solo.add(0, solo(MeasuredBot.CANDIDATE, Opponent.RANDOM, sameShots, Acceptance.CALL_LIMIT))
        solo.removeAt(1)

        val verdicts: List<Verdict> =
            Acceptance.verdicts(solo, matchSummaries(Interval(0.55, 0.52, 0.58)))

        val failed: List<String> = failedRules(verdicts)
        assertEquals(1, failed.size)
        assertTrue(failed[0].startsWith("(c)"), "failed rules: $failed")
    }

    @Test
    fun `a single forfeit rejects the candidate even with fast calls`() {
        // given: one forfeited game of the candidate against RandomBot
        val matches: MutableList<MatchSummary> = matchSummaries(Interval(0.55, 0.52, 0.58))
        replaceMatch(
            matches,
            match(MeasuredBot.CANDIDATE, Opponent.RANDOM, Interval(0.5, 0.47, 0.53), ONE_FORFEIT),
        )

        // when
        val verdicts: List<Verdict> = Acceptance.verdicts(soloSummaries(sameShots), matches)

        // then
        val failed: List<String> = failedRules(verdicts)
        assertEquals(1, failed.size)
        assertTrue(failed[0].startsWith("(c)"), "failed rules: $failed")
    }

    private fun failedRules(verdicts: List<Verdict>): List<String> {
        val failed: MutableList<String> = mutableListOf()
        for (verdict in verdicts) {
            if (!verdict.passed) {
                failed.add(verdict.rule)
            }
        }
        return failed
    }

    /** Equal solo shooting of candidate and baseline at every placement. */
    private fun soloSummaries(shots: Interval): MutableList<SoloSummary> {
        val summaries: MutableList<SoloSummary> = mutableListOf()
        for (placement in Opponent.entries) {
            for (measured in MeasuredBot.entries) {
                summaries.add(solo(measured, placement, shots))
            }
        }
        return summaries
    }

    private fun solo(
        shooter: MeasuredBot,
        placement: Opponent,
        shots: Interval,
        slowestCall: Duration = FAST_CALL,
    ): SoloSummary {
        return SoloSummary(shooter, placement, GAMES, shots, slowestCall)
    }

    /** Even full games everywhere, except the candidate's [headToHead] against the baseline. */
    private fun matchSummaries(headToHead: Interval): MutableList<MatchSummary> {
        val summaries: MutableList<MatchSummary> = mutableListOf()
        val even: Interval = Interval(0.5, 0.47, 0.53)
        for (opponent in Opponent.entries) {
            for (measured in MeasuredBot.entries) {
                val winRate: Interval
                if (measured == MeasuredBot.CANDIDATE && opponent == Opponent.BASELINE) {
                    winRate = headToHead
                } else {
                    winRate = even
                }
                summaries.add(match(measured, opponent, winRate))
            }
        }
        return summaries
    }

    /** Puts [replacement] in place of the summary of the same measured bot and opponent. */
    private fun replaceMatch(matches: MutableList<MatchSummary>, replacement: MatchSummary) {
        for (index in matches.indices) {
            val summary: MatchSummary = matches[index]
            if (summary.measured == replacement.measured &&
                summary.opponent == replacement.opponent
            ) {
                matches[index] = replacement
            }
        }
    }

    private fun match(
        measured: MeasuredBot,
        opponent: Opponent,
        winRate: Interval,
        forfeits: Int = 0,
    ): MatchSummary {
        return MatchSummary(
            measured = measured,
            opponent = opponent,
            games = GAMES,
            wins = (winRate.estimate * GAMES).toInt(),
            winRate = winRate,
            shotsInWins = sameShots,
            forfeits = forfeits,
            slowestCall = FAST_CALL,
        )
    }

    private companion object {
        private const val GAMES: Int = 1000
        private const val ONE_FORFEIT: Int = 1
        private val FAST_CALL: Duration = 5.milliseconds
        private val LOWER_WIN_RATE: Interval = Interval(0.12, 0.10, 0.14)
        private val HIGHER_WIN_RATE: Interval = Interval(0.17, 0.15, 0.19)
    }
}
