# Readability rules

The team reads Kotlin with a Java background. The code is Java-like Kotlin (ADR 10): explicit
types, classic loops, explicit null checks, `if`, `when` and `try` as statements, and braces on
separate lines: no one-liners, every `{ }` body is split over its own lines. The rules apply to
every `.kt` file in `src/` except the contract `src/main/kotlin/jd/mg/ships/tournament/api/Bot.kt`.
The line length limit and the `@Suppress` rule for detekt findings are in `CLAUDE.md`, "Hard
constraints"; for example `@Suppress("ReturnCount") // ADR 10: plain return in each branch`;
never suppress a whole file.

## 1. Every branch and every body is a block in braces on separate lines

Every `when` branch, `if`, `else`, lambda body and loop body stands in `{ }` on separate lines.

Wrong:

```kotlin
when (shooter) {
    PlayerId.PLAYER_1 -> kind = "shot"
    PlayerId.PLAYER_2 -> kind = "enemy-shot"
}
if (won) return PlayerId.PLAYER_1
```

Right:

```kotlin
when (shooter) {
    PlayerId.PLAYER_1 -> {
        kind = "shot"
    }

    PlayerId.PLAYER_2 -> {
        kind = "enemy-shot"
    }
}

if (won) {
    return PlayerId.PLAYER_1
}
```

## 2. Block bodies only

Property getters too: `get() { return _items }`. ktlint's `function-expression-body` rule is
disabled in `.editorconfig` because it would rewrite block bodies into expression bodies.

Wrong:

```kotlin
fun canBeShot(position: Position): Boolean = position.isOnBoard() && !shotCells.contains(position)
```

Right:

```kotlin
fun canBeShot(position: Position): Boolean {
    return position.isOnBoard() && !shotCells.contains(position)
}
```

## 3. Classic loops, no collection pipelines or scope functions

No `map`, `filter`, `flatMap`, `any`, `all`, `count`, `firstOrNull { }`, `associateWith`,
`forEach`, `List(n) { }` or `Array(n) { }`; write a loop that fills a declared result.
`IntArray(n)` and `LongArray(n)` take no lambda and are allowed: they start filled with zeros.
No `let`, `also`, `apply`, `run`, `takeIf` and no `?.let { }`; use `if (x != null) { }` and
named local variables.

Wrong:

```kotlin
val bestCells = scored.filter { position ->
    scores[index(position)] == bestScore
}
val targetMode = cells.any { cell ->
    cell == Cell.HIT
}
```

Right:

```kotlin
val bestCells: MutableList<Position> = mutableListOf()
for (position in scored) {
    if (scores[index(position)] == bestScore) {
        bestCells.add(position)
    }
}

var targetMode: Boolean = false
for (cell in cells) {
    if (cell == Cell.HIT) {
        targetMode = true
    }
}
```

## 4. Explicit types everywhere

Every function declares its parameter types and return type (Unit is not written); every local
`val` and `var`, every property and every lambda parameter declares its type, even when the
initializer makes it obvious.

Wrong:

```kotlin
val shot = ocean.receiveShot(position)
val timers = mutableMapOf<PlayerId, MoveTimer>()
Executors.newSingleThreadExecutor { task ->
```

Right:

```kotlin
val shot: Shot = ocean.receiveShot(position)
val timers: MutableMap<PlayerId, MoveTimer> = mutableMapOf()
Executors.newSingleThreadExecutor { task: Runnable ->
```

## 5. One responsibility per file, short functions, real names

One class (enum, interface, object) per file, the file named after it; functions aim at 25 lines
or fewer; names say what the value is. Single letters only for the loop indices `x`, `y`.
Exception: the bot files in the README copy list (`bot/FleetPlanner.kt` also holds the bot's
board geometry), because that list is fixed.

Wrong:

```kotlin
// GameEvents.kt holds PlayerId, EndReason, GameResult and GameListener
val r = Random(s)
```

Right:

```kotlin
// PlayerId.kt, EndReason.kt, GameResult.kt, GameListener.kt: one type each
val random: Random = Random(seed)
```

## 6. KDoc on every class and public function

One to three lines in English: what it does, not how. Test methods are described by their
backtick name; test classes and test helper classes still get a KDoc.

Wrong:

```kotlin
internal class Ocean(private val ships: List<ShipPlacement>) {
    fun allSunk(): Boolean {
```

Right:

```kotlin
/** One player's board as seen by the opponent's shots. */
internal class Ocean(private val ships: List<ShipPlacement>) {

    /** True when every cell of every ship has been hit. */
    fun allSunk(): Boolean {
```

## 7. No clever operators

No elvis `?:` at all, no `!!`; write an explicit null check. No `in` or `!in` outside a `for`
header: call `contains` and compare bounds with `>=` and `<`.

Wrong:

```kotlin
val size = remainingSizes.maxOrNull() ?: FLEET_SIZES.last()
val text = resource!!.readText()
return x in 0 until BOARD_SIZE && previous !in ownFleet
```

Right:

```kotlin
val largestRemaining: Int? = remainingSizes.maxOrNull()
val size: Int
if (largestRemaining != null) {
    size = largestRemaining
} else {
    size = FLEET_SIZES.last()
}

val resource: URL? = javaClass.getResource("/sample.log")
if (resource == null) {
    fail("sample log missing")
}
val text: String = resource.readText()

return x >= 0 && x < BOARD_SIZE && !ownFleet.contains(previous)
```

## 8. Java-like statements instead of Kotlin expression forms

- `if`, `when` and `try` are statements, never expressions. When one yields a value, each
  branch either returns it or assigns a `val` declared with its type before the statement
  (`val outcome: String`, then `outcome = "won"` in each branch). `return if`, `return when`,
  `= if`, `= when`, `= try` are not used.
- Branches that only run statements need neither: `when (outcome)` in `Game.placeFleet` and
  `Game.takeShot` returns in one branch and calls a function in the others.
- A `when` without a subject becomes an `if` / `else if` chain; a `when (subject)` on an enum or
  sealed type stays exhaustive, without `else` (`engine-rules.md`).
- A loop that only counts is a `while` loop with a manual counter, not `repeat(n) { }`; a `for`
  loop over a range whose variable is never read fails detekt's `UnusedVariable`.
- `try` / `finally` closes a resource instead of `use { }`; in production code the exception of
  the `try` stays the primary one and a failing `close()` is added to it as suppressed, as
  `playOneGame` does.
- `val` where a value is assigned once; `var` only for a value that changes (a counter, a flag,
  a running result, the state of a class). Read-only collections outside a class
  (`private val _items` + `val items: List<T>`).
- No redundant `public`: it is Kotlin's default. Every production declaration is `internal` or
  `private` except what `engine-rules.md`, "Visibility" makes public; JUnit test classes stay
  public, without the modifier.
- Kept from the standard library: `require` / `check` / `checkNotNull` for input and state
  conditions, `kotlin.time.Duration` (`500.milliseconds`), lambdas where an API takes a function
  (`timer.call { }`, the message of `require`); no `lateinit` when the value can be passed to
  the constructor.
