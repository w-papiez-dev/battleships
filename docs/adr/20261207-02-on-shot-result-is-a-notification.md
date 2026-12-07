# An exception in onShotResult is not an invalid move

**Context.** `onShotResult` reports a valid shot that has already happened; another attempt at
a notification has no meaning.

**Decision.** An exception in `onShotResult` goes to `GameListener.onShotResultFailed`, is not an
invalid move and does not lose. A timeout there loses (`EndReason.MOVE_TIMEOUT`), except when that
shot sank the last ship: `Game.fireShot` checks `allSunk()` after the notification and lets the
win override the notification's outcome.

**Consequences.** A buggy notification handler cannot undo a valid shot or turn a win into a
loss. The failure is not in the game log: the log format has no line type for it.
