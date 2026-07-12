package io.github.junggikim.detekt.baselinefragments

import java.nio.file.Path

internal object BaselineId {
    fun of(ruleId: String, path: Path, signature: String): String = "$ruleId:${path.fileName}:$signature"
}
