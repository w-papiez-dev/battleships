package jd.mg.ships.bot

import java.nio.file.Files
import java.nio.file.Path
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
        val files = botSourceFiles()
        assertTrue(files.isNotEmpty(), "no files of package $botPackage under $mainSources")

        // when
        val forbidden = mutableListOf<String>()
        for (file in files) {
            for (line in file.readLines()) {
                val trimmed = line.trim()
                if (trimmed.startsWith("package ")) {
                    continue
                }
                if (trimmed.startsWith("import ") && !isAllowedImport(trimmed)) {
                    forbidden.add("${file.name}: $trimmed")
                }
                forbidden.addAll(outsideReferences(file.name, line))
            }
        }

        // then
        assertEquals(emptyList(), forbidden, "bot code must not reach outside its boundary")
    }

    private fun botSourceFiles(): List<Path> {
        Files.walk(mainSources).use { paths ->
            val files = paths.filter { path ->
                path.extension == "kt" && isInBotPackage(path)
            }
            return files.toList()
        }
    }

    private fun isInBotPackage(file: Path): Boolean {
        val packageLine = file.readLines().firstOrNull { line ->
            line.trim().startsWith("package ")
        }
        if (packageLine == null) {
            return false
        }
        val packageName = packageLine.trim().removePrefix("package ").trim()
        return packageName == botPackage || packageName.startsWith("$botPackage.")
    }

    private fun outsideReferences(fileName: String, line: String): List<String> {
        val outside = projectReference.findAll(line).filter { match ->
            !isAllowedReference(match.groupValues[1] + ".")
        }
        return outside.map { match ->
            "$fileName: ${match.value}"
        }.toList()
    }

    private fun isAllowedReference(referenced: String): Boolean {
        return allowedReferencePrefixes.any { prefix ->
            referenced.startsWith(prefix)
        }
    }

    private fun isAllowedImport(importLine: String): Boolean {
        val imported = importLine.removePrefix("import ").trim()
        return allowedImportPrefixes.any { prefix ->
            imported.startsWith(prefix)
        }
    }
}
