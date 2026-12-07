package jd.mg.ships.app

import jd.mg.ships.bot.ProbabilityBot
import jd.mg.ships.game.Game
import jd.mg.ships.game.GameLogWriter
import jd.mg.ships.game.GameResult
import jd.mg.ships.game.PlayerId
import java.io.BufferedWriter
import java.nio.file.FileAlreadyExistsException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import java.time.Clock
import kotlin.random.Random
import kotlin.system.exitProcess

/** Entry point: every run plays one game and writes its log; arguments are ignored. */
fun main() {
    try {
        playOneGame(Path.of("."))
    } catch (exception: FileAlreadyExistsException) {
        // The log name has one-second resolution; two runs in the same second must not
        // silently overwrite the first log.
        System.err.println("Log ${exception.file} already exists; run again in a second.")
        exitProcess(1)
    }
}

/**
 * Plays one game into a new log file in [directory] and returns the file; fails with
 * FileAlreadyExistsException instead of overwriting a log. [random] seeds each bot's own
 * generator and drives the first-shooter draw, so a seeded one replays the same game.
 * If the game throws, the partial log written so far stays on disk.
 * Player 2 is a second ProbabilityBot: a strong opponent makes the log show a real contest,
 * closer to the tournament than a random shooter would.
 */
@Suppress("TooGenericExceptionCaught") // ADR 10: try/finally mirrors use {}, catching Throwable
internal fun playOneGame(
    directory: Path,
    clock: Clock = Clock.systemDefaultZone(),
    random: Random = Random.Default,
): Path {
    val logFile: Path = directory.resolve(GameLogWriter.fileName(clock))
    val writer: BufferedWriter = Files.newBufferedWriter(
        logFile,
        StandardOpenOption.CREATE_NEW,
        StandardOpenOption.WRITE,
    )
    val result: GameResult
    var primary: Throwable? = null
    try {
        val game: Game = Game(
            player1 = ProbabilityBot(Random(random.nextLong())),
            player2 = ProbabilityBot(Random(random.nextLong())),
            listener = GameLogWriter(writer, clock),
            random = random,
        )
        result = game.play()
    } catch (exception: Throwable) {
        primary = exception
        throw exception
    } finally {
        closeKeepingPrimary(writer, primary)
    }
    printSummary(result)
    println("Log: ${logFile.toAbsolutePath().normalize()}")
    return logFile
}

/**
 * Closes [writer] the way use {} does: a failure of close() after a failure of the game is
 * attached to the game's exception as suppressed, so the original cause is not lost.
 */
@Suppress("TooGenericExceptionCaught") // ADR 10: try/finally mirrors use {}, catching Throwable
private fun closeKeepingPrimary(writer: BufferedWriter, primary: Throwable?) {
    if (primary == null) {
        writer.close()
        return
    }
    try {
        writer.close()
    } catch (closeException: Throwable) {
        primary.addSuppressed(closeException)
    }
}

private fun printSummary(result: GameResult) {
    val outcome: String
    when (result.winner) {
        PlayerId.PLAYER_1 -> {
            outcome = "won"
        }

        PlayerId.PLAYER_2 -> {
            outcome = "lost"
        }
    }
    val ownShots: Int = result.shots.getValue(PlayerId.PLAYER_1)
    val enemyShots: Int = result.shots.getValue(PlayerId.PLAYER_2)
    println("Player 1 (ProbabilityBot) $outcome (${result.reason}): $ownShots shots vs $enemyShots")
}
