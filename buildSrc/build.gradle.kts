plugins {
    `kotlin-dsl`
}

repositories {
    gradlePluginPortal()
    mavenCentral()
}

dependencies {
    // The plugin versions live here once; every module applies them through the convention.
    implementation("org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.21")
    implementation("org.jlleitschuh.gradle:ktlint-gradle:14.2.0")
    implementation("dev.detekt:detekt-gradle-plugin:2.0.0-alpha.7")
    implementation("org.jetbrains.kotlinx:kover-gradle-plugin:0.9.11")
}
