# One game per run, no benchmark mode

**Context.** The task requires every run to play one game and write one log; measuring bot
strength needs many games.

**Decision.** No benchmark mode: `main` ignores arguments, plays one game, writes one log.
Strength is guarded by `ProbabilityBotTest`: 200 seeded games against `RandomBot` need at least
190 wins, and in 50 seeded games the slowest bot call must stay under 300 ms.

**Consequences.** The program does exactly what the task says; a strength or speed regression
fails `./gradlew build`.
