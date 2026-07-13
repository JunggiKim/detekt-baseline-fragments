package io.github.junggikim.detekt.baselinefragments

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CliConsumerIntegrationTest {

    @TempDir
    lateinit var projectDirectory: Path

    @Test
    fun `loads the packaged extension through the detekt CLI and reuses generated fragments`() {
        val config = projectDirectory.resolve("config/detekt/detekt.yml")
        val source = projectDirectory.resolve("src/Example.kt")
        config.parent.createDirectories()
        source.parent.createDirectories()
        Files.writeString(source, "fun example() { println(\"baseline fragment\") }\n")

        writeConfig(config, "write")
        runDetekt(config, source)

        val fragments = projectDirectory.resolve("config/detekt/baseline.d")
        assertTrue(
            Files.walk(fragments).use { paths ->
                paths.anyMatch { it.fileName.toString().endsWith(".xml") }
            },
        )

        writeConfig(config, "read")
        runDetekt(config, source)
    }

    private fun writeConfig(config: Path, mode: String) {
        Files.writeString(
            config,
            """
            complexity:
              LongMethod:
                active: true
                allowedLines: 0
            config:
              excludes:
                - 'BaselineFragments.*'
            BaselineFragments:
              active: true
              directory: config/detekt/baseline.d
              mode: $mode
            """.trimIndent(),
        )
    }

    private fun runDetekt(config: Path, source: Path) {
        val java = Path.of(System.getProperty("java.home"), "bin", "java").toString()
        val process = ProcessBuilder(
            java,
            "-cp",
            System.getProperty("java.class.path"),
            "dev.detekt.cli.Main",
            "--plugins",
            System.getProperty("pluginJar"),
            "--config",
            config.toString(),
            "--input",
            source.toString(),
            "--base-path",
            projectDirectory.toString(),
        )
            .redirectErrorStream(true)
            .start()

        val output = process.inputStream.bufferedReader().readText()
        assertEquals(0, process.waitFor(), output)
    }
}
