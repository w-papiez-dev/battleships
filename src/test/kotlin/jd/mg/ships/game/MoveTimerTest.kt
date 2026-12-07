package jd.mg.ships.game

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** Outcomes of a timed bot call and the spent state after a timeout. */
class MoveTimerTest {

    @Test
    fun `returns the value of a call within the limit`() {
        val timer: MoveTimer = MoveTimer(GENEROUS_LIMIT, "test-bot")
        try {
            val outcome: MoveOutcome<Int> = timer.call {
                ANSWER
            }
            assertEquals(MoveOutcome.Completed(ANSWER), outcome)
        } finally {
            timer.close()
        }
    }

    @Test
    fun `returns the exception of a failing call`() {
        val timer: MoveTimer = MoveTimer(GENEROUS_LIMIT, "test-bot")
        try {
            val outcome: MoveOutcome<Int> = timer.call {
                throw IllegalStateException("bot bug")
            }
            assertIs<MoveOutcome.Failed>(outcome)
            assertIs<IllegalStateException>(outcome.error)
        } finally {
            timer.close()
        }
    }

    @Test
    fun `is spent after a timeout`() {
        // given
        val timer: MoveTimer = MoveTimer(SHORT_LIMIT, "test-bot")
        try {
            // when
            val outcome: MoveOutcome<Unit> = timer.call {
                sleepUntilInterrupted()
            }

            // then
            assertEquals(MoveOutcome.TimedOut, outcome)
            assertFailsWith<IllegalStateException> {
                timer.call {
                    ANSWER
                }
            }
        } finally {
            timer.close()
        }
    }

    private companion object {
        private const val ANSWER: Int = 42
        private val GENEROUS_LIMIT: Duration = 5_000.milliseconds
        private val SHORT_LIMIT: Duration = 250.milliseconds
    }
}
