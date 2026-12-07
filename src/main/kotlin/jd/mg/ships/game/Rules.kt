package jd.mg.ships.game

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** Rules of the game shared by the engine, the validator and the log. */
internal object Rules {
    const val BOARD_SIZE: Int = 10

    /** One 5-cell ship, two 4-cell, three 3-cell and four 2-cell ships. */
    val FLEET_SIZES: List<Int> = listOf(5, 4, 4, 3, 3, 3, 2, 2, 2, 2)

    const val MAX_CONSECUTIVE_INVALID_MOVES: Int = 3

    val MOVE_TIME_LIMIT: Duration = 500.milliseconds
}
