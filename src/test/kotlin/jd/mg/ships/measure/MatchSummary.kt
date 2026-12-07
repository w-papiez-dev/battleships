package jd.mg.ships.measure

import kotlin.time.Duration

/**
 * Full games of [measured] against [opponent]: win rate, shots fired in the games it won,
 * games not ended by a sunk fleet (timeouts, invalid moves) and its slowest call.
 */
internal data class MatchSummary(
    val measured: MeasuredBot,
    val opponent: Opponent,
    val games: Int,
    val wins: Int,
    val winRate: Interval,
    val shotsInWins: Interval?,
    val forfeits: Int,
    val slowestCall: Duration,
)
