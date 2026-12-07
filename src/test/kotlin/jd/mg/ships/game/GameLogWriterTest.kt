package jd.mg.ships.game

import jd.mg.ships.bot.ProbabilityBot
import jd.mg.ships.tournament.api.Direction.HORIZONTAL
import jd.mg.ships.tournament.api.Direction.VERTICAL
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

/** Log lines and file name against the task's sample log. */
class GameLogWriterTest {
    private val out: StringBuilder = StringBuilder()
    private val writer: GameLogWriter = GameLogWriter(out, testClock())

    private fun lines(): List<String> {
        return nonEmptyLines(out.toString())
    }

    @Test
    fun `writes own placements only`() {
        writer.onShipPlaced(PlayerId.PLAYER_1, ShipPlacement(5, Position(9, 3), VERTICAL))
        writer.onShipPlaced(PlayerId.PLAYER_2, ShipPlacement(4, Position(0, 6), HORIZONTAL))
        assertEquals(listOf("09:05:07.000 place-ship: size=5 pos=(9,3) dir=vertical"), lines())
    }

    @Test
    fun `writes own and enemy shots with every result kind`() {
        val sunkShip = ShipPlacement(4, Position(4, 5), HORIZONTAL)
        writer.onShot(PlayerId.PLAYER_1, Shot(Position(0, 2), ShotResult.MISS))
        writer.onShot(PlayerId.PLAYER_2, Shot(Position(5, 5), ShotResult.HIT))
        writer.onShot(PlayerId.PLAYER_2, Shot(Position(7, 5), ShotResult.SUNK, sunkShip))
        val expected = listOf(
            "09:05:07.000 shot: pos=(0,2) result=miss",
            "09:05:07.000 enemy-shot: pos=(5,5) result=hit",
            "09:05:07.000 enemy-shot: pos=(7,5) result=sunk ship-size=4",
        )
        assertEquals(expected, lines())
    }

    @Test
    fun `writes game over and then the enemy fleet`() {
        val enemyFleet = listOf(
            ShipPlacement(5, Position(0, 5), HORIZONTAL),
            ShipPlacement(3, Position(0, 7), VERTICAL),
        )
        val result = GameResult(
            winner = PlayerId.PLAYER_2,
            reason = EndReason.FLEET_SUNK,
            shots = mapOf(PlayerId.PLAYER_1 to 48, PlayerId.PLAYER_2 to 49),
            fleets = mapOf(PlayerId.PLAYER_1 to FIXED_FLEET, PlayerId.PLAYER_2 to enemyFleet),
        )
        writer.onGameOver(result)
        val expected = listOf(
            "09:05:07.000 game-over: result=loss total-shots=48 enemy-total-shots=49",
            "09:05:07.000 enemy-ship: size=5 pos=(0,5) dir=horizontal",
            "09:05:07.000 enemy-ship: size=3 pos=(0,7) dir=vertical",
        )
        assertEquals(expected, lines())
    }

    @Test
    fun `file name carries the date and time`() {
        assertEquals("ships-game-20261203-090507.log", GameLogWriter.fileName(testClock()))
    }

    @Test
    fun `a full game log has the same line grammar as the sample log`() {
        // given
        val sample = readSampleLog()

        // when
        val game = Game(
            player1 = ProbabilityBot(Random(GAME_SEED)),
            player2 = ProbabilityBot(Random(GAME_SEED + 1)),
            listener = writer,
            random = Random(GAME_SEED),
        )
        game.play()
        val produced = lines()

        // then
        for (line in sample) {
            assertTrue(LINE.matches(line), "the grammar must accept the sample itself: $line")
        }
        for (line in produced) {
            assertTrue(LINE.matches(line), "unexpected line: $line")
        }
        assertEquals(sectionOrder(sample), sectionOrder(produced))
        assertEquals(Rules.FLEET_SIZES.size, countContaining(produced, " place-ship: "))
        assertEquals(Rules.FLEET_SIZES.size, countContaining(produced, " enemy-ship: "))
    }

    private fun readSampleLog(): List<String> {
        val resource = javaClass.getResource("/sample-ships-game.log")
        if (resource == null) {
            fail("sample-ships-game.log is missing from the test resources")
        }
        return nonEmptyLines(resource.readText())
    }

    private fun nonEmptyLines(text: String): List<String> {
        return text.lines().filter { line ->
            line.isNotEmpty()
        }
    }

    private fun countContaining(lines: List<String>, fragment: String): Int {
        return lines.count { line ->
            line.contains(fragment)
        }
    }

    /** Collapses the log to its section sequence, e.g. place-ship, shot, game-over, enemy-ship. */
    private fun sectionOrder(lines: List<String>): List<String> {
        val sections = mutableListOf<String>()
        for (line in lines) {
            val kind = lineKind(line)
            if (sections.lastOrNull() != kind) {
                sections.add(kind)
            }
        }
        return sections
    }

    /** The line type after the timestamp; own and enemy shots count as one section. */
    private fun lineKind(line: String): String {
        val withoutTime = line.substringAfter(' ')
        val kind = withoutTime.substringBefore(':')
        return kind.replace("enemy-shot", "shot")
    }

    private companion object {
        const val GAME_SEED: Int = 11

        val LINE: Regex = Regex(
            """\d{2}:\d{2}:\d{2}\.\d{3} (""" +
                """(place-ship|enemy-ship): size=[2-5] pos=\(\d,\d\) dir=(horizontal|vertical)""" +
                """|(shot|enemy-shot): pos=\(\d,\d\) result=(miss|hit|sunk ship-size=[2-5])""" +
                """|game-over: result=(win|loss) total-shots=\d+ enemy-total-shots=\d+)""",
        )
    }
}
