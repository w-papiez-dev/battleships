# The bot keeps its own board geometry

**Context.** The bot is copied into the organisers' engine with only `Bot.kt`, so it cannot
depend on the local `game` package.

**Decision.** `src/main/kotlin/jd/mg/ships/bot/FleetPlanner.kt` keeps its own `BOARD_SIZE`,
`FLEET_SIZES`, `cells`, `isOnBoard` and `edgeNeighbours`, named as in the engine's `Rules` and
`Geometry.kt`.

**Consequences.** The bot files compile with only `Bot.kt` and the Kotlin standard library.
The rules exist twice: a board or fleet change must change both; `BotGeometryTest` checks
that the bot's `BOARD_SIZE`, `FLEET_SIZES`, `isOnBoard`, `edgeNeighbours` and `cells` match
the engine's `Rules` and `Geometry.kt`. Since ADR 09 `BotBoundaryTest` guards the boundary:
an import of `jd.mg.ships.game` in bot code fails `./gradlew build`. Bot tests are refereed
with the engine's own geometry through the `internal` wrappers in
`src/test/kotlin/jd/mg/ships/game/RefereeChecks.kt`, never the bot's copy.
