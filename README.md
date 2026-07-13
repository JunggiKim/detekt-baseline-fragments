# detekt baseline fragments

`detekt-baseline-fragments` is a third-party detekt `ReportingExtension` that stores each baseline ID in a deterministic XML fragment. It is intended for repositories where independent refactoring pull requests frequently conflict in one shared `baseline.xml` file.

The project is not part of the detekt distribution. It uses detekt's public plugin loading mechanism and is designed for detekt `2.0.0-alpha.5`.

## Install

```kotlin
dependencies {
    detektPlugins("io.github.junggikim:detekt-baseline-fragments:VERSION")
}
```

For the detekt CLI, pass the built or published JAR with `--plugins`.

```bash
detekt --plugins detekt-baseline-fragments-VERSION.jar --config config/detekt/detekt.yml --input src
```

## Configure

Add this to the detekt configuration file.

```yaml
BaselineFragments:
  active: true
  directory: config/detekt/baseline.d
  mode: read

config:
  excludes:
    - 'BaselineFragments.*'
```

`directory` is resolved relative to detekt's base path.

### Generate fragments

Run detekt once with `mode: write`. The extension writes every raw finding to a canonical, hash-addressed fragment and removes obsolete fragments. The same run then filters those baseline findings from the result.

```yaml
BaselineFragments:
  active: true
  directory: config/detekt/baseline.d
  mode: write

config:
  excludes:
    - 'BaselineFragments.*'
```

Commit the directory, then change `mode` back to `read` for normal analysis.

Each fragment contains exactly one ID.

```xml
<ID>complexity:LongMethod:Example.kt:Example$execute()</ID>
```

Its relative path is `<first two SHA-256 characters>/<full SHA-256 hash>.xml`, where the hash input is the canonical XML element. XML is parsed with external entities and DTDs disabled. Reads reject malformed documents, duplicate IDs, symbolic links, and fragments whose contents do not match their hash path.

Fragment reads and writes use a process-safe lock outside the managed fragment directory. The default location is `~/.detekt/baseline-fragment-locks`. In a read-only home environment, set `dev.detekt.baseline.lock.directory` to a writable directory:

```bash
detekt -Ddev.detekt.baseline.lock.directory=/work/detekt-locks ...
```

## Compatibility

The extension reproduces detekt's current baseline ID convention from the public finding fields: `rule ID:file name:entity signature`. This convention is implemented internally by detekt rather than as a separately versioned public contract. The extension therefore declares support for detekt `2.0.0-alpha.5` and tests the convention as part of its compatibility suite.

## Publish prerequisites

The release workflow retrieves Maven Central and signing credentials from AWS SSM through GitHub Actions OIDC. It does not use GitHub repository secrets. The GitHub `maven-central` Environment protects publication approval, and the release tag must identify the current `main` commit.

The `io.github.junggikim` namespace must also be verified in Maven Central Portal.

Create a GitHub Release from a verified main commit using a non-snapshot tag such as `v0.1.0`. The workflow checks out that exact tag and publishes Maven version `0.1.0`. Maven Central releases are immutable, so correct a failed release with a new version rather than reusing the tag.

## License

Apache-2.0. See [LICENSE](LICENSE).
