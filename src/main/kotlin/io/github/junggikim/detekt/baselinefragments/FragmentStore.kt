package io.github.junggikim.detekt.baselinefragments

import java.nio.charset.StandardCharsets.UTF_8
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.channels.FileChannel
import java.nio.file.Files
import java.nio.file.LinkOption.NOFOLLOW_LINKS
import java.nio.file.Path
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import java.nio.file.StandardOpenOption.CREATE
import java.nio.file.StandardOpenOption.WRITE
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.locks.ReentrantLock
import kotlin.io.path.createDirectories
import kotlin.io.path.deleteIfExists
import kotlin.io.path.extension
import kotlin.io.path.inputStream
import kotlin.io.path.isDirectory
import kotlin.io.path.name
import kotlin.io.path.outputStream
import kotlin.io.path.relativeTo

class FragmentStore {
    fun read(directory: Path): Set<String> {
        if (Files.notExists(directory, NOFOLLOW_LINKS)) return emptySet()
        require(directory.isDirectory()) { "Fragment path must be a directory: $directory" }
        require(!Files.isSymbolicLink(directory)) { "Fragment directory must not be a symbolic link: $directory" }
        return withDirectoryLock(directory) {
            requireNoSymbolicLinks(directory)
            val ids = verifiedFragments(directory).map { it.id }
            require(ids.size == ids.toSet().size) { "Fragment directory contains duplicate IDs: $directory" }
            ids.toSet()
        }
    }

    fun write(directory: Path, ids: Set<String>) {
        val fragments = ids.associate { id -> FragmentPath.forId(id).resolveUnder(directory) to id }
        require(fragments.size == ids.size) { "Fragment path collision." }
        directory.createDirectories()
        require(!Files.isSymbolicLink(directory)) { "Fragment directory must not be a symbolic link: $directory" }
        withDirectoryLock(directory) {
            requireNoSymbolicLinks(directory)
            val existing = verifiedFragments(directory).associateBy(VerifiedFragment::path)
            fragments.forEach { (path, id) -> writeAtomically(path, "${FragmentXml.canonicalElement(id)}\n") }
            existing.keys.filterNot(fragments::containsKey).forEach(Path::deleteIfExists)
            deleteEmptyDirectories(directory)
        }
    }

    private fun fragmentFiles(directory: Path): List<Path> =
        Files.walk(directory).use { paths ->
            paths.filter { path ->
                Files.isRegularFile(path, NOFOLLOW_LINKS) && path.extension == "xml"
            }.toList()
        }

    private fun verifiedFragments(directory: Path): List<VerifiedFragment> = fragmentFiles(directory).map { path ->
        val id = path.inputStream().use(FragmentXml::read)
        require(path.relativeTo(directory) == FragmentPath.forId(id).resolveUnder(directory).relativeTo(directory)) {
            "Fragment path does not match its content hash: $path"
        }
        VerifiedFragment(path, id)
    }

    private fun writeAtomically(target: Path, content: String) {
        requireNotNull(target.parent).createDirectories()
        val temporary = Files.createTempFile(target.parent, ".${target.name}.", ".tmp")
        try {
            temporary.outputStream().bufferedWriter(UTF_8).use { it.write(content) }
            try {
                Files.move(temporary, target, ATOMIC_MOVE, REPLACE_EXISTING)
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(temporary, target, REPLACE_EXISTING)
            }
        } finally {
            temporary.deleteIfExists()
        }
    }

    private fun deleteEmptyDirectories(directory: Path) {
        Files.walk(directory).use { paths ->
            paths.filter { it != directory && it.isDirectory() }
                .sorted(compareByDescending(Path::getNameCount))
                .forEach { path ->
                    Files.list(path).use { children ->
                        if (!children.findAny().isPresent) path.deleteIfExists()
                    }
                }
        }
    }

    private fun requireNoSymbolicLinks(directory: Path) {
        Files.walk(directory).use { paths ->
            paths.forEach { path ->
                require(!Files.isSymbolicLink(path)) { "Fragment directory must not contain symbolic links: $path" }
            }
        }
    }

    private fun <T> withDirectoryLock(directory: Path, action: () -> T): T {
        val identity = runCatching { directory.toRealPath() }
            .getOrElse { directory.toAbsolutePath().normalize() }
        val processLock = processLocks.computeIfAbsent(identity) { ReentrantLock() }
        processLock.lock()
        try {
            val lockFile = lockFile(identity)
            FileChannel.open(lockFile, CREATE, WRITE).use { channel ->
                channel.lock().use { return action() }
            }
        } finally {
            processLock.unlock()
        }
    }

    private fun lockFile(identity: Path): Path {
        val lockDirectory = System.getProperty(LOCK_DIRECTORY_PROPERTY)
            ?.let(Path::of)
            ?: Path.of(System.getProperty("user.home"), ".detekt", "baseline-fragment-locks")
        lockDirectory.createDirectories()
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(identity.toString().toByteArray(UTF_8))
            .joinToString("") { "%02x".format(it) }
        return lockDirectory.resolve("$digest.lock")
    }

    private data class VerifiedFragment(val path: Path, val id: String)

    private companion object {
        const val LOCK_DIRECTORY_PROPERTY = "dev.detekt.baseline.lock.directory"

        val processLocks = ConcurrentHashMap<Path, ReentrantLock>()
    }
}
