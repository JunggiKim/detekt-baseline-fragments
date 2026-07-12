package io.github.junggikim.detekt.baselinefragments

import java.nio.charset.StandardCharsets.UTF_8
import java.nio.file.Path
import java.security.MessageDigest
import java.util.Locale

class FragmentPath private constructor(
    private val relativePath: Path,
) {
    fun resolveUnder(directory: Path): Path = directory.resolve(relativePath)

    companion object {
        fun forId(id: String): FragmentPath {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(FragmentXml.canonicalElement(id).toByteArray(UTF_8))
                .joinToString("") { byte -> "%02x".format(Locale.ROOT, byte) }
            return FragmentPath(Path.of(digest.take(SHARD_LENGTH), "$digest.xml"))
        }

        private const val SHARD_LENGTH = 2
    }
}
