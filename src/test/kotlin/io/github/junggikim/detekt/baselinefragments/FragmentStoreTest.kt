package io.github.junggikim.detekt.baselinefragments

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class FragmentStoreTest {

    @TempDir
    lateinit var directory: Path

    @Test
    fun `writes each ID to its deterministic hash path and reads it back`() {
        val ids = setOf(
            "LongMethod:Example.kt${'$'}Example${'$'}execute()",
            "TooManyFunctions:Other.kt${'$'}Other",
        )

        FragmentStore().write(directory, ids)

        assertEquals(ids, FragmentStore().read(directory))
        assertEquals(2, Files.walk(directory).filter(Files::isRegularFile).count())
    }

    @Test
    fun `reconciles fragments absent from the new ID set`() {
        val initial = setOf("LongMethod:Example.kt${'$'}Example${'$'}execute()", "TooManyFunctions:Other.kt${'$'}Other")
        val replacement = setOf("LongMethod:Example.kt${'$'}Example${'$'}execute()")

        FragmentStore().write(directory, initial)
        FragmentStore().write(directory, replacement)

        assertEquals(replacement, FragmentStore().read(directory))
        assertEquals(1, Files.walk(directory).filter(Files::isRegularFile).count())
    }

    @Test
    fun `rejects a fragment whose content does not match its hash path`() {
        val wrongPath = directory.resolve("aa").resolve("${"a".repeat(64)}.xml")
        Files.createDirectories(wrongPath.parent)
        Files.writeString(wrongPath, "<ID>LongMethod:Example.kt${'$'}Example${'$'}execute()</ID>")

        val exception = assertFailsWith<IllegalArgumentException> {
            FragmentStore().read(directory)
        }

        assertTrue(exception.message.orEmpty().contains("hash"))
    }

    @Test
    fun `rejects XML with a doctype declaration`() {
        val id = "LongMethod:Example.kt${'$'}Example${'$'}execute()"
        val path = FragmentPath.forId(id).resolveUnder(directory)
        Files.createDirectories(path.parent)
        Files.writeString(path, "<!DOCTYPE ID [<!ENTITY value 'unsafe'>]><ID>&value;</ID>")

        assertFailsWith<IllegalArgumentException> {
            FragmentStore().read(directory)
        }
    }

    @Test
    fun `does not delete an unmanaged XML file during reconciliation`() {
        val unmanaged = directory.resolve("notes.xml")
        Files.writeString(unmanaged, "<notes>keep me</notes>")

        assertFailsWith<IllegalArgumentException> {
            FragmentStore().write(directory, emptySet())
        }

        assertTrue(Files.exists(unmanaged))
    }

    @Test
    fun `treats a missing fragment directory as an empty baseline`() {
        assertEquals(emptySet(), FragmentStore().read(directory.resolve("missing")))
    }

    @Test
    fun `rejects an ID with an XML forbidden control character`() {
        assertFailsWith<IllegalArgumentException> {
            FragmentStore().write(directory, setOf("LongMethod:Example.kt\u0000Example"))
        }
    }

    @Test
    fun `rejects a symbolic link shard before writing`() {
        val id = "LongMethod:Example.kt${'$'}Example${'$'}execute()"
        val shard = FragmentPath.forId(id).resolveUnder(directory).parent
        val outside = directory.resolve("outside")
        Files.createDirectories(outside)
        Files.createSymbolicLink(shard, outside)

        assertFailsWith<IllegalArgumentException> {
            FragmentStore().write(directory, setOf(id))
        }
    }

    @Test
    fun `rejects a symbolic link shard while reading`() {
        val id = "LongMethod:Example.kt${'$'}Example${'$'}execute()"
        val shard = FragmentPath.forId(id).resolveUnder(directory).parent
        val outside = directory.resolve("outside")
        Files.createDirectories(outside)
        Files.createSymbolicLink(shard, outside)

        assertFailsWith<IllegalArgumentException> {
            FragmentStore().read(directory)
        }
    }

    @Test
    fun `uses the configured lock directory`() {
        val lockDirectory = directory.resolve("locks")
        val previous = System.getProperty("dev.detekt.baseline.lock.directory")
        System.setProperty("dev.detekt.baseline.lock.directory", lockDirectory.toString())
        try {
            FragmentStore().write(directory.resolve("fragments"), setOf("LongMethod:Example.kt${'$'}Example"))
        } finally {
            if (previous == null) {
                System.clearProperty("dev.detekt.baseline.lock.directory")
            } else {
                System.setProperty("dev.detekt.baseline.lock.directory", previous)
            }
        }

        assertTrue(Files.list(lockDirectory).use { it.findAny().isPresent })
    }
}
