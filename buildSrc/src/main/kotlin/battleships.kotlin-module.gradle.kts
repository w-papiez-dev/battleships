// Shared build of every module: Kotlin on JDK 21, kotlin-test on JUnit 5, ktlint, detekt, kover.
plugins {
    kotlin("jvm")
    id("org.jlleitschuh.gradle.ktlint")
    id("dev.detekt")
    id("org.jetbrains.kotlinx.kover")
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

tasks.test {
    useJUnitPlatform()
    maxHeapSize = "512m"
}

ktlint {
    version.set(BuildVersions.KTLINT)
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
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
    source.setFrom("src/main/kotlin", "src/test/kotlin", "src/testFixtures/kotlin")
}

tasks.withType<dev.detekt.gradle.Detekt>().configureEach {
    // The tournament contract must stay byte-identical to the organisers' file.
    exclude("**/tournament/api/Bot.kt")
}

tasks.named("check") {
    // The plain `detekt` task has no type resolution, so rules such as UnsafeCallOnNullableType
    // (`!!`) never run; the per-source-set tasks (detektMain, detektTest, detektTestFixtures)
    // resolve types against each source set.
    val typeResolvedTasks = setOf("detektMain", "detektTest", "detektTestFixtures")
    dependsOn(
        tasks.withType<dev.detekt.gradle.Detekt>().matching { task ->
            task.name in typeResolvedTasks
        },
    )
}
