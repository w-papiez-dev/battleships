# detekt and kover in the build, CI on every push

**Context.** ktlint checks only formatting; code smells (long functions, too many returns, magic
numbers) were caught only in review, and nothing measured which code the tests reach.

**Decision.** `build.gradle.kts` adds detekt `2.0.0-alpha.7` (plugin `dev.detekt`) and kover
`0.9.11`. detekt runs in `./gradlew build` on `src/main/kotlin` and `src/test/kotlin` with its
default rules plus `config/detekt/detekt.yml` (only `MaxLineLength` 100); it excludes
`tournament/api/Bot.kt`. `check` depends on `detektMain` and `detektTest` as well as `detekt`:
the plain `detekt` task has no type resolution, so rules such as `UnsafeCallOnNullableType`
(`!!`) run only in the per-source-set tasks, which resolve types against each source set.
A finding the documented style requires is suppressed on its declaration with `@Suppress` and a
comment naming the ADR. kover reports coverage through `./gradlew koverHtmlReport` with no
threshold. `.github/workflows/ci.yml` runs `./gradlew build` on Temurin 21 for every push and
pull request.
Rejected: detekt's ktlint wrapper, because ktlint already runs in the build. Rejected: the
stable detekt 1.23.8, because it is built on Kotlin 2.0 and the project uses Kotlin 2.4.21.

**Consequences.** Part of what was review-only now fails the build, and CI repeats the check
outside the laptop. The build depends on an alpha release of detekt; its rules or plugin API may
change before 2.0.0. Coverage is reported, never enforced.
