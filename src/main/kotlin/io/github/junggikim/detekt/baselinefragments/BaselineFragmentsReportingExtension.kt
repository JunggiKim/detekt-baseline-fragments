package io.github.junggikim.detekt.baselinefragments

import dev.detekt.api.Detektion
import dev.detekt.api.Issue
import dev.detekt.api.ReportingExtension
import dev.detekt.api.SetupContext
import java.nio.file.Files
import java.nio.file.LinkOption.NOFOLLOW_LINKS
import java.nio.file.Path

class BaselineFragmentsReportingExtension : ReportingExtension {
    override val id: String = "BaselineFragments"

    private var configuration: Configuration? = null

    override fun init(context: SetupContext) {
        val config = context.config.subConfig(id)
        if (!config.valueOrDefault("active", false)) return

        val directory = config.valueOrNull<String>("directory")
            ?: throw IllegalArgumentException("BaselineFragments.directory is required when the extension is active.")
        val mode = Mode.parse(config.valueOrDefault("mode", "read"))
        configuration = Configuration(resolveDirectory(context.basePath, directory), mode)
    }

    override fun onRawResult(result: Detektion) {
        configuration?.takeIf { it.mode == Mode.WRITE }
            ?.let { FragmentStore().write(it.directory, result.issues.map(::baselineId).toSet()) }
    }

    override fun transformIssues(issues: List<Issue>): List<Issue> {
        val configuration = configuration ?: return issues
        val ids = FragmentStore().read(configuration.directory)
        return issues.filterNot { baselineId(it) in ids }
    }

    private fun baselineId(issue: Issue): String =
        BaselineId.of(issue.ruleInstance.id, issue.location.path, issue.entity.signature)

    private fun resolveDirectory(basePath: Path, configuredDirectory: String): Path {
        val configuredPath = Path.of(configuredDirectory)
        require(!configuredPath.isAbsolute) { "BaselineFragments.directory must be relative to detekt's base path." }
        val base = basePath.toRealPath()
        val directory = base.resolve(configuredPath).normalize()
        require(directory != base && directory.startsWith(base)) {
            "BaselineFragments.directory must stay inside detekt's base path."
        }
        requireNoSymbolicLinks(base, directory)
        return directory
    }

    private fun requireNoSymbolicLinks(base: Path, directory: Path) {
        var current = base
        base.relativize(directory).forEach { component ->
            current = current.resolve(component)
            if (Files.exists(current, NOFOLLOW_LINKS)) {
                require(!Files.isSymbolicLink(current)) {
                    "BaselineFragments.directory must not traverse a symbolic link: $current"
                }
            }
        }
    }

    private data class Configuration(val directory: Path, val mode: Mode)

    private enum class Mode {
        READ,
        WRITE,
        ;

        companion object {
            fun parse(value: String): Mode =
                entries.firstOrNull { it.name.equals(value, ignoreCase = true) }
                    ?: throw IllegalArgumentException("BaselineFragments.mode must be read or write.")
        }
    }
}
