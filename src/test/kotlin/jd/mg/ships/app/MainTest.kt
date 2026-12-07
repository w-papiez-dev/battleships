package jd.mg.ships.app

import jd.mg.ships.game.testClock
import java.nio.file.FileAlreadyExistsException
import java.nio.file.Files
import java.nio.file.Path
import java.util.stream.Stream
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.createTempDirectory
import kotlin.io.path.deleteRecursively
import kotlin.io.path.readLines
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** One run of the program plays one game and writes one log file. */
@OptIn(ExperimentalPathApi::class)
class MainTest {

    @Test
    fun `one game writes one complete log file`() {
        inTempDirectory { directory: Path ->
            val log: Path = playOneGame(directory, testClock(), Random(GAME_SEED))
            assertEquals(LOG_NAME, log.fileName.toString())
            assertEquals(1L, countFiles(directory))
            var hasGameOver: Boolean = false
            for (line in log.readLines()) {
                if (line.startsWith("09:05:07.000 game-over: result=")) {
                    hasGameOver = true
                }
            }
            assertTrue(hasGameOver)
        }
    }

    @Test
    fun `the same seed replays the same game`() {
        inTempDirectory { first: Path ->
            inTempDirectory { second: Path ->
                val firstLog: Path = playOneGame(first, testClock(), Random(GAME_SEED))
                val secondLog: Path = playOneGame(second, testClock(), Random(GAME_SEED))
                assertEquals(firstLog.readText(), secondLog.readText())
            }
        }
    }

    @Test
    fun `refuses to overwrite an existing log`() {
        inTempDirectory { directory: Path ->
            // given
            val existing: Path = directory.resolve(LOG_NAME)
            existing.writeText(EARLIER_LOG)

            // when
            assertFailsWith<FileAlreadyExistsException> {
                playOneGame(directory, testClock(), Random(GAME_SEED))
            }

            // then
            assertEquals(EARLIER_LOG, existing.readText())
        }
    }

    private fun countFiles(directory: Path): Long {
        val files: Stream<Path> = Files.list(directory)
        try {
            return files.count()
        } finally {
            files.close()
        }
    }

    private fun inTempDirectory(action: (Path) -> Unit) {
        val directory: Path = createTempDirectory("battleships")
        try {
            action(directory)
        } finally {
            directory.deleteRecursively()
        }
    }

    private companion object {
        private const val GAME_SEED: Int = 2026
        private const val LOG_NAME: String = "ships-game-20261203-090507.log"
        private const val EARLIER_LOG: String = "a log from an earlier run\n"
    }
}
