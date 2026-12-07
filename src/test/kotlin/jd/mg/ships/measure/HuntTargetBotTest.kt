package jd.mg.ships.measure

import jd.mg.ships.bot.RandomBot
import jd.mg.ships.game.EndReason
import jd.mg.ships.game.Game
import jd.mg.ships.game.GameResult
import jd.mg.ships.game.RecordingListener
import jd.mg.ships.game.refereeAllBoardPositions
import jd.mg.ships.game.refereeEdgeNeighbours
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

/** The hunt-and-target opponent plays legally, chases a hit and follows a line of hits. */
class HuntTargetBotTest {

    @Test
    fun `plays seeded games to a sunk fleet without an invalid move`() {
        for (seed in 0 until GAMES) {
            val listener: RecordingListener = RecordingListener()
            val bot: HuntTargetBot = HuntTargetBot(Random(seed))
            val game: Game = Game(bot, RandomBot(Random(seed)), listener, Random(seed))

            val result: GameResult = game.play()

            assertEquals(EndReason.FLEET_SUNK, result.reason, "seed $seed")
            assertEquals(emptyList(), listener.invalidMoves, "seed $seed")
        }
    }

    @Test
    fun `shoots next to a fresh hit`() {
        for (seed in 0 until SHOT_SEEDS) {
            val bot: HuntTargetBot = HuntTargetBot(Random(seed))
            bot.onShotResult(Shot(HIT, ShotResult.HIT))

            val next: Position = bot.chooseShot(boardWithout(listOf(HIT)))

            assertContains(refereeEdgeNeighbours(HIT), next, "seed $seed")
        }
    }

    @Test
    fun `extends a line of two hits`() {
        for (seed in 0 until SHOT_SEEDS) {
            val bot: HuntTargetBot = HuntTargetBot(Random(seed))
            val hits: List<Position> = listOf(HIT, Position(HIT.x + 1, HIT.y))
            for (hit in hits) {
                bot.onShotResult(Shot(hit, ShotResult.HIT))
            }

            val next: Position = bot.chooseShot(boardWithout(hits))

            val lineEnds: List<Position> =
                listOf(Position(HIT.x - 1, HIT.y), Position(HIT.x + 2, HIT.y))
            assertContains(lineEnds, next, "seed $seed")
        }
    }

    private fun boardWithout(excluded: List<Position>): List<Position> {
        val positions: MutableList<Position> = mutableListOf()
        for (position in refereeAllBoardPositions()) {
            if (!excluded.contains(position)) {
                positions.add(position)
            }
        }
        return positions
    }

    private companion object {
        private const val GAMES: Int = 30
        private const val SHOT_SEEDS: Int = 20
        private val HIT: Position = Position(4, 5)
    }
}
