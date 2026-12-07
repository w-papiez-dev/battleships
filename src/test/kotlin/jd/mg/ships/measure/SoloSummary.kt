package jd.mg.ships.measure

import kotlin.time.Duration

/** Solo shooting of [shooter] at fleets placed by [placement]: shots to sink, slowest call. */
internal data class SoloSummary(
    val shooter: MeasuredBot,
    val placement: Opponent,
    val games: Int,
    val shotsToSink: Interval,
    val slowestCall: Duration,
)
