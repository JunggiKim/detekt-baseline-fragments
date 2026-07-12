package io.github.junggikim.detekt.baselinefragments

import dev.detekt.api.Config
import dev.detekt.api.ReportingExtension
import dev.detekt.api.SetupContext
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.net.URI
import java.nio.file.Path
import java.util.ServiceLoader
import kotlin.test.assertContains
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class BaselineFragmentsReportingExtensionTest {

    @TempDir
    lateinit var basePath: Path

    @Test
    fun `is discoverable through the ReportingExtension service contract`() {
        val extensions = ServiceLoader.load(ReportingExtension::class.java).toList()

        assertTrue(extensions.any { it is BaselineFragmentsReportingExtension })
    }

    @Test
    fun `requires a directory when activated`() {
        val exception = assertFailsWith<IllegalArgumentException> {
            BaselineFragmentsReportingExtension().init(contextOf(mapOf("active" to true)))
        }

        assertContains(exception.message.orEmpty(), "directory")
    }

    @Test
    fun `rejects an unsupported mode`() {
        val exception = assertFailsWith<IllegalArgumentException> {
            BaselineFragmentsReportingExtension().init(
                contextOf(mapOf("active" to true, "directory" to "baseline.d", "mode" to "invalid")),
            )
        }

        assertContains(exception.message.orEmpty(), "mode")
    }

    @Test
    fun `rejects a directory outside the detekt base path`() {
        val exception = assertFailsWith<IllegalArgumentException> {
            BaselineFragmentsReportingExtension().init(
                contextOf(mapOf("active" to true, "directory" to "../outside")),
            )
        }

        assertContains(exception.message.orEmpty(), "inside")
    }

    private fun contextOf(values: Map<String, Any>): SetupContext = object : SetupContext {
        override val config: Config = object : Config {
            override val parent: Config? = null
            override fun subConfig(key: String): Config = this
            override fun subConfigKeys(): Set<String> = emptySet()

            @Suppress("UNCHECKED_CAST")
            override fun <T : Any> valueOrNull(key: String): T? = values[key] as? T
        }
        override val configUris: Collection<URI> = emptyList()
        override val basePath: Path = this@BaselineFragmentsReportingExtensionTest.basePath
        override val outputChannel: Appendable = StringBuilder()
        override val errorChannel: Appendable = StringBuilder()
        override val properties: Map<String, Any?> = emptyMap()
        override fun register(key: String, value: Any) = Unit
    }
}
