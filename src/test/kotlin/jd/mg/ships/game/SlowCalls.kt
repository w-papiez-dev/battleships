package jd.mg.ships.game

/**
 * A bot call that never answers on its own: it blocks until the move timer cancels it, so a
 * timeout test lasts exactly the time limit instead of a fixed sleep.
 */
internal fun sleepUntilInterrupted() {
    try {
        Thread.sleep(Long.MAX_VALUE)
    } catch (_: InterruptedException) {
        // The timer cancelled the call; leaving quietly lets the bot thread end.
        Thread.currentThread().interrupt()
    }
}
