package jd.mg.ships.game

/** Result of one timed bot call: a value, an exception, or a timeout. */
internal sealed interface MoveOutcome<out T> {

    /** The bot answered in time with [value]. */
    data class Completed<T>(val value: T) : MoveOutcome<T>

    /** The bot threw [error]. */
    data class Failed(val error: Throwable) : MoveOutcome<Nothing>

    /** The bot did not answer within the time limit. */
    data object TimedOut : MoveOutcome<Nothing>
}
