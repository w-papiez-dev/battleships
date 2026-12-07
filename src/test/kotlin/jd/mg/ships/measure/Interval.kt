package jd.mg.ships.measure

import java.util.Locale

/** An estimate with its 95% confidence interval [low, high]. */
internal data class Interval(val estimate: Double, val low: Double, val high: Double) {

    /** `estimate [low, high]` with [decimals] digits after the point. */
    fun format(decimals: Int): String {
        val pattern: String = "%.${decimals}f [%.${decimals}f, %.${decimals}f]"
        return String.format(Locale.ROOT, pattern, estimate, low, high)
    }

    /** The same interval as percentages, for win rates. */
    fun asPercent(): Interval {
        return Interval(estimate * PERCENT, low * PERCENT, high * PERCENT)
    }

    private companion object {
        private const val PERCENT: Double = 100.0
    }
}
