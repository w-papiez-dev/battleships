package jd.mg.ships.game

import java.util.concurrent.ExecutionException
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import kotlin.time.Duration

/**
 * Runs bot calls on a dedicated thread so a slow bot can be cut off after [limit].
 * The thread is a daemon: a bot stuck in an endless loop cannot keep the JVM alive after the game.
 * After a timeout the timer is spent: a bot ignoring interruption still occupies the single
 * worker thread, so a later call would queue behind it and time out for the wrong reason.
 */
internal class MoveTimer(private val limit: Duration, threadName: String) : AutoCloseable {
    private val executor: ExecutorService = Executors.newSingleThreadExecutor { task ->
        val thread = Thread(task, threadName)
        thread.isDaemon = true
        thread
    }
    private var spent: Boolean = false

    /** Runs [action] on the bot thread and waits at most [limit] for it. */
    fun <T> call(action: () -> T): MoveOutcome<T> {
        check(!spent) {
            "MoveTimer cannot be reused after a timeout"
        }
        val future: Future<T> = executor.submit<T> {
            action()
        }
        return try {
            MoveOutcome.Completed(future.get(limit.inWholeNanoseconds, TimeUnit.NANOSECONDS))
        } catch (_: TimeoutException) {
            future.cancel(true)
            spent = true
            MoveOutcome.TimedOut
        } catch (exception: ExecutionException) {
            MoveOutcome.Failed(exception.cause ?: exception)
        }
    }

    /** Stops the bot thread. */
    override fun close() {
        executor.shutdownNow()
    }
}
