plugins {
    id("battleships.kotlin-module")
    application
}

dependencies {
    implementation(project(":engine"))
    implementation(project(":bot"))

    testImplementation(testFixtures(project(":engine")))
}

application {
    mainClass.set("jd.mg.ships.app.MainKt")
}

tasks.named<JavaExec>("run") {
    // The game log is written to the working directory; keep it at the project root.
    workingDir = rootDir
}
