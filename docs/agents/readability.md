# Readability rules

The team reads Kotlin with a Java background. The code is idiomatic Kotlin, but with braces on
separate lines: no one-liners, every `{ }` body is split over its own lines. The rules apply to
every `.kt` file in the modules' `src/` except the contract
`tournament-api/src/main/kotlin/jd/mg/ships/tournament/api/Bot.kt`.
A line has at most 100 characters (`.editorconfig` for ktlint, `MaxLineLength` in
`config/detekt/detekt.yml` for detekt; both fail the build). When a rule below makes detekt
report a finding, suppress it with `@Suppress` on that declaration and a comment naming the ADR,
for example `@Suppress("ReturnCount") // ADR 05: ...`; never suppress a whole file.

## 1. Every branch and every body is a block in braces on separate lines

Every `when` branch, `if`, `else`, lambda body and loop body stands in `{ }` on separate lines.
A lambda that only reads one property (`{ it.size }`, `{ it.value.shots }`) may stay on one line.

Wrong:

```kotlin
when {
    args.isEmpty() -> playOneGame(Path.of("."))
    else -> exitProcess(2)
}
val outcome = if (won) "won" else "lost"
fleet.forEach { remaining.remove(it.size) }
```

Right:

```kotlin
when {
    args.isEmpty() -> {
        playOneGame(Path.of("."))
    }
    else -> {
        exitProcess(2)
    }
}

val outcome = if (won) {
    "won"
} else {
    "lost"
}

for (ship in fleet) {
    remaining.remove(ship.size)
}
```

## 2. Block bodies only

Property getters too: `get() { return _items }`. ktlint's `function-expression-body` rule is
disabled in `.editorconfig` because it would rewrite block bodies into expression bodies.

Wrong:

```kotlin
fun allSunk(): Boolean = cellsLeft.all { it == 0 }
```

Right:

```kotlin
fun allSunk(): Boolean {
    return cellsLeft.all { cellCount ->
        cellCount == 0
    }
}
```

## 3. No scope-function chains, short call chains

No `let`, `also`, `apply`, `run`, `takeIf` chains and no `?.let { }`; use `if (x != null) { }`
and named local variables instead. At most about two chained collection calls in one statement;
split a longer chain into named `val`s.

Wrong:

```kotlin
shot.sunkShip?.let { ship ->
    knownWater += ship.cells().flatMap { it.edgeNeighbours() }.filter { it !in cells }
}
```

Right:

```kotlin
val sunkShip = shot.sunkShip
if (sunkShip != null) {
    val shipCells = sunkShip.cells()
    val aroundShip = shipCells.flatMap { cell ->
        cell.edgeNeighbours()
    }
    knownWater += aroundShip.filter { cell ->
        cell !in shipCells
    }
}
```

## 4. Explicit types on the public surface

Every non-`private` function declares its parameter types and return type; a property declares
its type when the initializer does not make it obvious.

Wrong:

```kotlin
override fun placeShip(ownFleet: List<ShipPlacement>, remainingShipSizes: List<Int>) =
    fleet[ownFleet.size]
val results = mutableListOf<Shot>()
```

Right:

```kotlin
override fun placeShip(
    ownFleet: List<ShipPlacement>,
    remainingShipSizes: List<Int>,
): ShipPlacement {
    return fleet[ownFleet.size]
}

val results: MutableList<Shot> = mutableListOf()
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
list.map { p -> p.size }
```

Right:

```kotlin
// PlayerId.kt, EndReason.kt, GameResult.kt, GameListener.kt: one type each
val random = Random(seed)
ships.map { ship ->
    ship.size
}
```

## 6. KDoc on every class and public function

One to three lines in English: what it does, not how. Test methods are described by their
backtick name; test classes and test helper classes still get a KDoc.

Wrong:

```kotlin
class Ocean(val ships: List<ShipPlacement>) {
    fun allSunk(): Boolean {
```

Right:

```kotlin
/** One player's board as seen by the opponent's shots. */
class Ocean(val ships: List<ShipPlacement>) {

    /** True when every cell of every ship has been hit. */
    fun allSunk(): Boolean {
```

## 7. No clever operators

No `?:` with `return` or `throw` inside an expression, no nested elvis, no `!!`. Write a plain
`if`.

Wrong:

```kotlin
val index = shipIndexAt[position] ?: return Shot(position, ShotResult.MISS)
val target = nextToHit.randomOrNull(random)
    ?: unknown.randomOrNull(random)
    ?: available.random(random)
val text = resource!!.readText()
```

Right:

```kotlin
val index = shipIndexAt[position]
if (index == null) {
    return Shot(position, ShotResult.MISS)
}

if (nextToHit.isNotEmpty()) {
    return nextToHit.random(random)
}
if (unknown.isNotEmpty()) {
    return unknown.random(random)
}
return available.random(random)

val resource = javaClass.getResource("/sample.log")
if (resource == null) {
    fail("sample log missing")
}
val text = resource.readText()
```

A plain elvis with a default value is allowed and preferred over `var` + `if (x != null)`:

```kotlin
val size = remainingSizes.maxOrNull() ?: FLEET_SIZES.last()
```

## 8. Kotlin idioms instead of Java habits

- `if`, `when` and `try` as expressions when they produce a value
  (`val x = if (...) { ... } else { ... }`), instead of `val x: T` assigned in branches.
- `val` instead of `var`; read-only collections outside a class
  (`private val _items` + `val items: List<T>`).
- `when (subject)` without `else` on enums and `sealed` types, so the compiler checks every case.
- `repeat(n) { }` instead of a loop with an unused variable; `kotlin.time.Duration`
  (`500.milliseconds`).
- `require` / `check` / `checkNotNull` for input and state conditions; `internal` / `private`
  where nothing outside uses it; no `lateinit` when the value can be passed to the constructor.
- Tests: `assertContains`, named constants instead of magic numbers, randomness always seeded.
