package jd.mg.ships.game

/** Why a game ended. */
enum class EndReason {
    FLEET_SUNK,
    TOO_MANY_INVALID_MOVES,
    MOVE_TIMEOUT,
}
