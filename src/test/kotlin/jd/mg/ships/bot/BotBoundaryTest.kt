package jd.mg.ships.bot

import java.nio.file.Files
import java.nio.file.Path
import java.util.stream.Stream
import kotlin.io.path.extension
import kotlin.io.path.name
import kotlin.io.path.readLines
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The bot is copied into the organisers' engine with only `Bot.kt` beside it (ADR 04), so its
 * production files may use nothing but the tournament contract and the Kotlin standard library.
 * One Gradle project no longer stops an import of the engine at compile time; this test does.
 */
class BotBoundaryTest {

    // Gradle runs tests with the project directory as the working directory.
    private val mainSources: Path = Path.of("src/main/kotlin")

    // Kotlin does not tie a file's directory to its package, so files are picked by package.
    private val botPackage: String = "jd.mg.ships.bot"

    private val allowedImportPrefixes: List<String> = listOf(
        "jd.mg.ships.tournament.api.",
        "kotlin.",
    )

    // A fully qualified name such as jd.mg.ships.game.Rules bypasses the import list.
    private val projectReference: Regex = Regex("""\bjd\.mg\.ships\.([\w.]+)""")

    private val allowedReferencePrefixes: List<String> = listOf(
        "bot.",
        "tournament.api.",
    )

    @Test
    fun `bot code uses only the tournament contract and the Kotlin standard library`() {
        // given
        val files: List<Path> = botSourceFiles()
        assertTrue(files.isNotEmpty(), "no files of package $botPackage under $mainSources")

        // when
        val forbidden: MutableList<String> = mutableListOf()
        for (file in files) {
            forbidden.addAll(forbiddenLines(file))
        }

        // then
        assertEquals(emptyList(), forbidden, "bot code must not reach outside its boundary")
    }

    /** Every import and project reference of [file] outside the bot's boundary. */
    private fun forbiddenLines(file: Path): List<String> {
        val forbidden: MutableList<String> = mutableListOf()
        for (line in file.readLines()) {
            val trimmed: String = line.trim()
            if (trimmed.startsWith("package ")) {
                continue
            }
            if (trimmed.startsWith("import ") && !isAllowedImport(trimmed)) {
                forbidden.add("${file.name}: $trimmed")
            }
            forbidden.addAll(outsideReferences(file.name, line))
        }
        return forbidden
    }

    private fun botSourceFiles(): List<Path> {
        val paths: Stream<Path> = Files.walk(mainSources)
        try {
            val files: MutableList<Path> = mutableListOf()
            for (path in paths.iterator()) {
                if (path.extension == "kt" && isInBotPackage(path)) {
                    files.add(path)
                }
            }
            return files
        } finally {
            paths.close()
        }
    }

    private fun isInBotPackage(file: Path): Boolean {
        for (line in file.readLines()) {
            val trimmed: String = line.trim()
            if (trimmed.startsWith("package ")) {
                val packageName: String = trimmed.removePrefix("package ").trim()
                return packageName == botPackage || packageName.startsWith("$botPackage.")
            }
        }
        return false
    }

    private fun outsideReferences(fileName: String, line: String): List<String> {
        val outside: MutableList<String> = mutableListOf()
        for (match in projectReference.findAll(line)) {
            if (!isAllowedReference(match.groupValues[1] + ".")) {
                outside.add("$fileName: ${match.value}")
            }
        }
        return outside
    }

    private fun isAllowedReference(referenced: String): Boolean {
        for (prefix in allowedReferencePrefixes) {
            if (referenced.startsWith(prefix)) {
                return true
            }
        }
        return false
    }

    private fun isAllowedImport(importLine: String): Boolean {
        val imported: String = importLine.removePrefix("import ").trim()
        for (prefix in allowedImportPrefixes) {
            if (imported.startsWith(prefix)) {
                return true
            }
        }
        return false
    }
}
