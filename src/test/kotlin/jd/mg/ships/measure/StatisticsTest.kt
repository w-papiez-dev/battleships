package jd.mg.ships.measure

import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The 95% intervals the acceptance rule is decided on. */
class StatisticsTest {

    @Test
    fun `an even split of 1000 games has a Wilson interval of about three points each way`() {
        val interval: Interval = Statistics.wilsonInterval(HALF_OF_GAMES, GAMES)

        assertEquals(0.5, interval.estimate, TOLERANCE)
        assertEquals(EVEN_SPLIT_LOW, interval.low, TOLERANCE)
        assertEquals(EVEN_SPLIT_HIGH, interval.high, TOLERANCE)
    }

    @Test
    fun `a Wilson interval stays inside zero and one at the extremes`() {
        val none: Interval = Statistics.wilsonInterval(0, SMALL_TRIALS)
        val all: Interval = Statistics.wilsonInterval(SMALL_TRIALS, SMALL_TRIALS)

        assertEquals(0.0, none.low, TOLERANCE)
        assertTrue(none.high > 0.0)
        assertEquals(1.0, all.high, TOLERANCE)
        assertTrue(all.low < 1.0)
    }

    @Test
    fun `the mean interval uses the sample standard deviation`() {
        // given: mean 3 and sample standard deviation 2 over 3 values
        val values: List<Int> = listOf(1, 3, 5)
        val halfWidth: Double = Z_95 * SAMPLE_DEVIATION / sqrt(values.size.toDouble())

        // when
        val interval: Interval = Statistics.meanInterval(values)

        // then
        assertEquals(MEAN, interval.estimate, TOLERANCE)
        assertEquals(MEAN - halfWidth, interval.low, TOLERANCE)
        assertEquals(MEAN + halfWidth, interval.high, TOLERANCE)
    }

    @Test
    fun `equal values give an interval of zero width`() {
        val interval: Interval = Statistics.meanInterval(listOf(EQUAL_VALUE, EQUAL_VALUE))

        val value: Double = EQUAL_VALUE.toDouble()
        assertEquals(Interval(value, value, value), interval)
    }

    private companion object {
        private const val GAMES: Int = 1000
        private const val HALF_OF_GAMES: Int = 500
        private const val EVEN_SPLIT_LOW: Double = 0.4691
        private const val EVEN_SPLIT_HIGH: Double = 0.5309
        private const val SMALL_TRIALS: Int = 10
        private const val MEAN: Double = 3.0
        private const val Z_95: Double = 1.96
        private const val SAMPLE_DEVIATION: Double = 2.0
        private const val EQUAL_VALUE: Int = 51
        private const val TOLERANCE: Double = 0.0001
    }
}
