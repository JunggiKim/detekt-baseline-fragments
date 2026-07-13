# detekt baseline fragments

A detekt plugin that replaces one conflict-prone `baseline.xml` file with
deterministic, one-finding-per-file baseline fragments.

## Why this exists

detekt's standard baseline stores all known findings in one XML file. When two
independent refactoring pull requests remove unrelated findings, they still
edit that same file and can conflict during merge.

This plugin stores each baseline ID in its own SHA-256-addressed XML fragment.
Removing unrelated findings therefore usually changes different files instead
of different lines in one shared document.

```text
config/detekt/baseline.d/
  f6/
    f6f64310ee1820784e256d1b39fceb0d2db7d5e0ef423361c820c03fe713374c.xml
```

## Install

The plugin is published on Maven Central.

```kotlin
repositories {
    mavenCentral()
}

dependencies {
    detektPlugins("io.github.junggikim:detekt-baseline-fragments:0.1.0")
}
```

For the detekt CLI, download the same JAR from Maven Central and pass it with
`--plugins`.

```bash
detekt \
  --plugins detekt-baseline-fragments-0.1.0.jar \
  --config config/detekt/detekt.yml \
  --input src
```

## Use it

Add the plugin configuration to your detekt YAML file.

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

### 1. Generate fragments

Temporarily change `mode` to `write` and run detekt once.

```yaml
BaselineFragments:
  active: true
  directory: config/detekt/baseline.d
  mode: write
```

The plugin creates or updates one fragment for every current finding and
removes fragments for findings that no longer exist. The same run suppresses
those findings from its result.

### 2. Commit the fragments

```bash
git add config/detekt/baseline.d
git commit -m "chore: add detekt baseline fragments"
```

### 3. Return to read mode

Set `mode` back to `read` for normal analysis. detekt then suppresses only
findings whose IDs exist in the committed fragment directory.

## Fragment format and safety

Each fragment contains one detekt baseline ID.

```xml
<ID>complexity:LongMethod:Example.kt:Example$execute()</ID>
```

The path is derived from the SHA-256 hash of that canonical XML element. The
plugin rejects malformed XML, duplicate IDs, mismatched hash paths, and
symbolic links.

Reads and writes use a process-safe lock outside the managed fragment
directory. The default location is `~/.detekt/baseline-fragment-locks`. When a
Gradle build runs with a read-only user home, provide a writable location:

```bash
./gradlew -Ddev.detekt.baseline.lock.directory=/writable/detekt-locks detekt
```

## Compatibility and limitations

- Supports detekt `2.0.0-alpha.5`.
- The baseline ID format is derived from detekt's current finding fields. It is
  not a separately versioned public detekt contract.
- The plugin represents current findings only. It does not import, migrate, or
  round-trip the standard single-file baseline format.

## License

Apache-2.0. See [LICENSE](LICENSE).
