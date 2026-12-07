# One Gradle project, the bot boundary guarded by a test

**Context.** The bot is copied into the organisers' engine with only `Bot.kt` (ADR 04), so bot
code must never reach the local engine. The project is small: one contract file, a three-file
bot, an engine and a one-file program.

**Decision.** One Gradle project with the layout the task shows: one `build.gradle.kts`,
`settings.gradle.kts` with only the foojay toolchain resolver
(`org.gradle.toolchains.foojay-resolver-convention`) and `rootProject.name`.
Production code lives in `src/main/kotlin/jd/mg/ships/` (packages `tournament.api`, `game`,
`bot`, `app`), tests in `src/test/kotlin/jd/mg/ships/` and `src/test/resources/`.
The bot boundary is guarded by `BotBoundaryTest`: every production file of package
`jd.mg.ships.bot` (or a subpackage), picked by its `package` line anywhere under
`src/main/kotlin`, may import only `jd.mg.ships.tournament.api.` and `kotlin.`, and may name
no other `jd.mg.ships` package by its full name.
Rejected: four Gradle modules (`tournament-api`, `engine`, `bot`, `app`), where the module
graph makes an engine import in bot code fail to compile. Too much build for a small task: a
module holding one file, a `buildSrc` convention plugin, an engine test-fixtures source set
for shared helpers, and test dependencies in both directions between `bot` and `engine`.

**Consequences.**

- An engine import in bot code compiles but fails `BotBoundaryTest`, and so `./gradlew build`;
  the copy list in `README.md` stays complete.
- `internal` means visible in the whole project, tests included. Every engine type is
  `internal`, and so is the seeded constructor `ProbabilityBot(random: Random)` (ADR 06); the
  no-argument constructor stays public for the tournament.
- Shared test helpers are ordinary `internal` test files in `src/test/kotlin/jd/mg/ships/game/`.
  Bot tests see both the bot's and the engine's `cells` and `edgeNeighbours`, so they call the
  engine through the `referee*` wrappers in `RefereeChecks.kt` (ADR 04).
