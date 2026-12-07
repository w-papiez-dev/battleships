package jd.mg.ships.measure

import kotlin.math.sqrt

/** 95% confidence intervals for means and proportions. */
internal object Statistics {

    // Two-sided 95% quantile of the normal distribution.
    private const val Z_95: Double = 1.96

    /** Mean of [values] with a normal-approximation interval (1000 samples make it accurate). */
    fun meanInterval(values: List<Int>): Interval {
        require(values.isNotEmpty()) {
            "no values"
        }
        var sum: Double = 0.0
        for (value in values) {
            sum += value
        }
        val mean: Double = sum / values.size
        if (values.size == 1) {
            return Interval(mean, mean, mean)
        }
        var squares: Double = 0.0
        for (value in values) {
            squares += (value - mean) * (value - mean)
        }
        val standardError: Double = sqrt(squares / (values.size - 1)) / sqrt(values.size.toDouble())
        return Interval(mean, mean - Z_95 * standardError, mean + Z_95 * standardError)
    }

    /** Share of [successes] in [trials] with the Wilson score interval, valid also near 0 and 1. */
    fun wilsonInterval(successes: Int, trials: Int): Interval {
        require(trials > 0) {
            "no trials"
        }
        val share: Double = successes.toDouble() / trials
        val zSquared: Double = Z_95 * Z_95
        val denominator: Double = 1.0 + zSquared / trials
        val centre: Double = (share + zSquared / (2.0 * trials)) / denominator
        val spread: Double =
            Z_95 * sqrt(share * (1.0 - share) / trials + zSquared / (4.0 * trials * trials)) /
                denominator
        return Interval(share, centre - spread, centre + spread)
    }
}
