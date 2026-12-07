package jd.mg.ships.game

import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

private val TEST_INSTANT: Instant = Instant.parse("2026-12-03T09:05:07Z")

/**
 * A clock frozen at 2026-12-03T09:05:07Z in UTC, the one instant every test clock shows: log
 * file names and line times must be the same on every run. Single-digit hour, minute and second
 * exercise the leading zeros of both formats.
 */
internal fun testClock(): Clock {
    return Clock.fixed(TEST_INSTANT, ZoneOffset.UTC)
}
