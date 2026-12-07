# Four Gradle modules with a checked dependency graph

**Context.** The bot is copied into the organisers' engine with only `Bot.kt` (ADR 04), so bot
code must never reach the local engine. In one module that boundary was only a rule in the docs
and in review. The contract, the engine (referee), the bot and the program are separate parts
with one-way dependencies, as in a hexagonal layout around the contract.

**Decision.** `settings.gradle.kts` includes four modules, each with its own `build.gradle.kts`:

- `tournament-api`: the contract `Bot.kt`; no dependencies.
- `engine`: package `game`; `api(project(":tournament-api"))`, because its public API exposes
  `Bot` and `ShipPlacement`.
- `bot`: package `bot`; `implementation(project(":tournament-api"))` only.
- `app`: package `app`; `implementation` of `engine` and `bot`.

The shared build is the convention plugin
`buildSrc/src/main/kotlin/battleships.kotlin-module.gradle.kts` (`jvmToolchain(21)`);
`settings.gradle.kts` applies the foojay toolchain resolver
(`org.gradle.toolchains.foojay-resolver-convention`), which downloads JDK 21 when no local
one is found. Test-only edges: `bot` tests use `engine` and its test fixtures as the referee,
`engine` tests use `bot` for real games, `app` tests use the engine's test fixtures.
Rejected: one module plus a test that scans bot imports. Cheaper (one build file), but the
boundary would be only a test, and the referee checks would still see the bot's internals.

**Consequences.**

- An import of `jd.mg.ships.game` in bot code does not compile, so the copy list in
  `README.md` stays complete.
- More build files: four module scripts, `buildSrc/` and the root script for kover aggregation.
- `internal` now means visible within one module. The engine's public API for `app` is
  `Game`, `GameListener`, `GameResult`, `PlayerId`, `EndReason` and `GameLogWriter`.
  `Rules` is public too, but `app` does not use it: bot tests read `Rules.BOARD_SIZE`
  and `Rules.FLEET_SIZES`, and play real games with `Game` and the test fixture
  `RecordingListener`; `Rules.MOVE_TIME_LIMIT` is only cited in the KDoc of the time bound in
  `ProbabilityBotTest`.
- `FleetValidator`, `Ocean`, `MoveTimer`, `MoveOutcome`, `PlacementViolation` and the
  `Geometry.kt` functions stay internal.
- `ProbabilityBot(random: Random)` is public, because `app` seeds both bots (ADR 06).
- Helpers shared by tests of several modules live in `engine/src/testFixtures` and are public;
  `RefereeChecks.kt` wraps engine internals (`refereeRemainingSizes`, `refereeCheckShip`,
  `refereeAllBoardPositions`, `refereeEdgeNeighbours`, `refereeCells`) for bot tests.
