package io.github.junggikim.detekt.baselinefragments

import org.gradle.testkit.runner.GradleRunner
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.test.assertTrue

class GradleConsumerIntegrationTest {

    @TempDir
    lateinit var projectDirectory: Path

    @Test
    fun `loads the packaged extension and reuses generated fragments`() {
        writeProject(mode = "write")

        runDetekt()

        val fragments = projectDirectory.resolve("config/detekt/baseline.d")
        assertTrue(
            Files.walk(fragments).use { paths ->
                paths.filter { it.fileName.toString().endsWith(".xml") }
                    .anyMatch { Files.readString(it).contains("LongMethod:Example.kt") }
            },
        )

        writeConfig(mode = "read")
        runDetekt()
    }

    private fun runDetekt() {
        GradleRunner.create()
            .withProjectDir(projectDirectory.toFile())
            .withArguments("detekt", "--stacktrace")
            .forwardOutput()
            .build()
    }

    private fun writeProject(mode: String) {
        Files.writeString(
            projectDirectory.resolve("settings.gradle.kts"),
            "rootProject.name = \"consumer\"\n",
        )
        Files.writeString(
            projectDirectory.resolve("build.gradle.kts"),
            """
            plugins {
                kotlin("jvm") version "2.4.0"
                id("dev.detekt") version "2.0.0-alpha.5"
            }

            repositories {
                mavenCentral()
            }

            dependencies {
                detektPlugins(files("${pluginJar()}"))
            }
            """.trimIndent(),
        )
        val source = projectDirectory.resolve("src/main/kotlin/Example.kt")
        source.parent.createDirectories()
        Files.writeString(source, "fun example() { println(\"baseline fragment\") }\n")
        writeConfig(mode)
    }

    private fun writeConfig(mode: String) {
        val config = projectDirectory.resolve("config/detekt/detekt.yml")
        config.parent.createDirectories()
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

    private fun pluginJar(): Path =
        Path.of(System.getProperty("pluginJar"))
}
