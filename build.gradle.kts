// One project: the organisers' contract, the engine (referee), the tournament bot and the program.
plugins {
    kotlin("jvm") version "2.4.21"
    application
    id("org.jlleitschuh.gradle.ktlint") version "14.2.0"
    id("dev.detekt") version "2.0.0-alpha.7"
    id("org.jetbrains.kotlinx.kover") version "0.9.11"
}

group = "jd.mg.ships"
version = "1.0.0"

repositories {
    mavenCentral()
}

dependencies {
    testImplementation(kotlin("test"))
}

kotlin {
    // Compile, test and run on JDK 21: a local one if Gradle detects it, otherwise one the
    // foojay resolver (settings.gradle.kts) downloads.
    jvmToolchain(21)
}

application {
    mainClass.set("jd.mg.ships.app.MainKt")
}

tasks.named<JavaExec>("run") {
    // The game log is written to the working directory; keep it at the project root.
    workingDir = rootDir
}

tasks.test {
    useJUnitPlatform()
    maxHeapSize = "512m"
}

// Thousands of seeded games take minutes, so the measurement is its own task and stays out of
// `check` and `build` (and CI); the program's `run` still plays exactly one game.
tasks.register<JavaExec>("measureBot") {
    group = "verification"
    description = "Seeded bot measurement against every opponent type (slow, not part of build)."
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("jd.mg.ships.measure.MeasureBotKt")
    workingDir = rootDir
    val measureArgs: String? = project.findProperty("measureArgs") as String?
    if (measureArgs != null) {
        args(measureArgs.split(" "))
    }
}

ktlint {
    version.set("1.8.0")
    filter {
        // The tournament contract must stay byte-identical to the organisers' file.
        exclude { element ->
            element.file.path.endsWith("tournament/api/Bot.kt")
        }
    }
}

detekt {
    // Only deviations live in the file; every other rule keeps detekt's default setting.
    buildUponDefaultConfig = true
    config.setFrom(file("config/detekt/detekt.yml"))
    source.setFrom("src/main/kotlin", "src/test/kotlin")
}

tasks.withType<dev.detekt.gradle.Detekt>().configureEach {
    // The tournament contract must stay byte-identical to the organisers' file.
    exclude("**/tournament/api/Bot.kt")
}

tasks.named("check") {
    // The plain `detekt` task has no type resolution, so rules such as UnsafeCallOnNullableType
    // (`!!`) never run; the per-source-set tasks (detektMain, detektTest) resolve types against
    // each source set.
    val typeResolvedTasks = setOf("detektMain", "detektTest")
    dependsOn(
        tasks.withType<dev.detekt.gradle.Detekt>().matching { task ->
            task.name in typeResolvedTasks
        },
    )
}
