package jd.mg.ships.measure

import jd.mg.ships.game.EndReason
import jd.mg.ships.game.PlayerId
import kotlin.time.Duration

/**
 * One full game seen from the measured bot: its side, won or not, how it ended, its shots and
 * its slowest call.
 */
internal data class GameOutcome(
    val measuredSide: PlayerId,
    val won: Boolean,
    val reason: EndReason,
    val shots: Int,
    val slowestCall: Duration,
)
