package jd.mg.ships.game

import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot

/**
 * Observer of a game; every callback has a no-op default so listeners implement only what
 * they need.
 */
internal interface GameListener {

    /** A ship of [player] was accepted. */
    fun onShipPlaced(player: PlayerId, ship: ShipPlacement) {
        // No-op by default.
    }

    /** [shooter] made a valid shot. */
    fun onShot(shooter: PlayerId, shot: Shot) {
        // No-op by default.
    }

    /** [player] made an invalid move (rejected placement, bad shot, exception). */
    fun onInvalidMove(player: PlayerId, reason: String) {
        // No-op by default.
    }

    /**
     * [player]'s onShotResult threw [error]; the valid shot stands and nothing is counted as
     * invalid. Not logged: the log format has no line type for it.
     */
    fun onShotResultFailed(player: PlayerId, error: Throwable) {
        // No-op by default.
    }

    /** The game ended. */
    fun onGameOver(result: GameResult) {
        // No-op by default.
    }
}
