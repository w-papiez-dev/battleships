package jd.mg.ships.game

/** The two seats of a game; player 1 is the one whose perspective the log shows. */
internal enum class PlayerId {
    PLAYER_1,
    PLAYER_2,
    ;

    /** The other player. */
    fun opponent(): PlayerId {
        when (this) {
            PLAYER_1 -> {
                return PLAYER_2
            }

            PLAYER_2 -> {
                return PLAYER_1
            }
        }
    }
}
