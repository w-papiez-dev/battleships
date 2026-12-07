# Fixed clock and seeded randomness in tests

**Context.** Log names and line times depend on the clock, games on randomness; a test that
differs between runs cannot be trusted or replayed.

**Decision.** `Game` takes a `Random`, `GameLogWriter` and `playOneGame` take a `Clock`, and
`ProbabilityBot` has a constructor taking a `Random`, public since ADR 09 because the `app`
module seeds both bots. Tests use `testClock()` (fixed
at `2026-12-03T09:05:07Z`, UTC) and `Random(seed)`.

**Consequences.** Log names, timestamps and games are the same on every run, and a failing seed
replays. Production uses `Clock.systemDefaultZone()` and `Random.Default`.
