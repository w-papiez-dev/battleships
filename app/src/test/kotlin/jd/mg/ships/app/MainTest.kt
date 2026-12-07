package jd.mg.ships.app

import jd.mg.ships.game.testClock
import java.nio.file.FileAlreadyExistsException
import java.nio.file.Files
import java.nio.file.Path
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
        inTempDirectory { directory ->
            val log = playOneGame(directory, testClock(), Random(GAME_SEED))
            assertEquals(LOG_NAME, log.fileName.toString())
            val fileCount = Files.list(directory).use { files ->
                files.count()
            }
            assertEquals(1, fileCount)
            val hasGameOver = log.readLines().any { line ->
                line.startsWith("09:05:07.000 game-over: result=")
            }
            assertTrue(hasGameOver)
        }
    }

    @Test
    fun `the same seed replays the same game`() {
        inTempDirectory { first ->
            inTempDirectory { second ->
                val firstLog = playOneGame(first, testClock(), Random(GAME_SEED))
                val secondLog = playOneGame(second, testClock(), Random(GAME_SEED))
                assertEquals(firstLog.readText(), secondLog.readText())
            }
        }
    }

    @Test
    fun `refuses to overwrite an existing log`() {
        inTempDirectory { directory ->
            // given
            val existing = directory.resolve(LOG_NAME)
            existing.writeText(EARLIER_LOG)

            // when
            assertFailsWith<FileAlreadyExistsException> {
                playOneGame(directory, testClock(), Random(GAME_SEED))
            }

            // then
            assertEquals(EARLIER_LOG, existing.readText())
        }
    }

    private fun inTempDirectory(action: (Path) -> Unit) {
        val directory = createTempDirectory("battleships")
        try {
            action(directory)
        } finally {
            directory.deleteRecursively()
        }
    }

    private companion object {
        const val GAME_SEED: Int = 2026
        const val LOG_NAME: String = "ships-game-20261203-090507.log"
        const val EARLIER_LOG: String = "a log from an earlier run\n"
    }
}
