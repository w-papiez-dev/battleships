# Bot calls run on a worker thread with a 500 ms timeout

**Context.** A move over 500 ms loses, and a bot may never return at all.

**Decision.** `MoveTimer` runs every bot call (`placeShip`, `chooseShot`, `onShotResult`) on a
dedicated daemon worker thread per player and waits at most `Rules.MOVE_TIME_LIMIT` (500 ms);
a timeout is `MoveOutcome.TimedOut` and ends the game with `EndReason.MOVE_TIMEOUT`.
Rejected: measuring the duration after the call returns. Simpler and single-threaded, but a bot
that never returns would hang the engine.

**Consequences.** A hanging bot loses instead of hanging the program. After a timeout the timer
is spent (the stuck call still holds its thread), which is fine because the game is over.
