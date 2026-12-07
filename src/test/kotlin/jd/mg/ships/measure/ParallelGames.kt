package jd.mg.ships.measure

import java.util.concurrent.Callable
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.Future

/**
 * Runs independent seeded games on [threads] threads. Results come back in game order, so the
 * numbers do not depend on scheduling; only call times do.
 */
internal class ParallelGames(private val threads: Int) {

    init {
        require(threads > 0) {
            "threads must be positive, was $threads"
        }
    }

    /** The results of `play(0)` .. `play(games - 1)`, in that order. */
    fun <T> runAll(games: Int, play: (Int) -> T): List<T> {
        val executor: ExecutorService = Executors.newFixedThreadPool(threads)
        try {
            val futures: MutableList<Future<T>> = mutableListOf()
            for (gameIndex in 0 until games) {
                futures.add(
                    executor.submit(
                        Callable<T> {
                            play(gameIndex)
                        },
                    ),
                )
            }
            val results: MutableList<T> = mutableListOf()
            for (future in futures) {
                results.add(future.get())
            }
            return results
        } finally {
            executor.shutdownNow()
        }
    }
}
