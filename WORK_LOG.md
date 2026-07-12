# WORK_LOG

## Basic Info

- Feature: detekt baseline fragment extension and converter
- Branch: main
- Start time: 2026-07-12
- Assignee: JunggiKim

## Feature / API Spec

### Priority

- High

### Endpoint

- `detektPlugins` `ReportingExtension` service entry
- `baseline-fragments import <baseline.xml> <fragment-directory>` command

### Request Schema

- `BaselineFragments.directory` / path / required when active
- Import source baseline XML path / required

### Response Schema

- Matching baseline findings are removed from the reported issue list.
- Import creates one SHA-256-addressed XML fragment per `CurrentIssues` baseline ID.

### Exception Cases

- Fragment XML is malformed, unsafe, duplicate, or stored at a mismatched hash path.
- The configured directory is not a directory.
- An imported baseline has an unsupported structure.

### Dependencies

- detekt API 2.0.0-alpha.3
- Kotlin/JVM and JUnit 5

### Impact Scope

- `src/main/kotlin` fragment codec, filesystem store, reporting extension, and import command
- `src/test/kotlin` unit and detekt integration contracts
- Gradle build, publishing metadata, CI, documentation

## TDD Plan Gate

### Design Exploration Results

- Option A: add the feature to `detekt/detekt`; rejected because the maintainer requested a third-party extension.
- Option B: external `ReportingExtension` that reads fragments only; selected for analysis filtering because detekt's public `Issue` fields reproduce the current baseline ID format.
- Option C: external extension plus an XML import command; selected because it preserves standard `detekt --create-baseline --baseline` generation without changing detekt CLI or Gradle APIs.
- The extension is a single Kotlin/JVM artifact. Pure ID/path/XML logic is separated from filesystem I/O; the ReportingExtension is a thin configuration and filtering adapter.

### Task Decomposition

- Write failing fragment path/XML round-trip and validation tests.
- Implement the pure codec and filesystem store until those tests pass.
- Write failing reporting-extension filtering contract tests.
- Implement service registration and filtering adapter until they pass.
- Write failing import-command reconciliation tests.
- Implement import command until they pass.
- Add packaged-JAR CLI/Gradle consumer integration tests, publishing metadata, and documentation.

### Worktree Creation/Initialization Plan

- The project is a newly created repository checked out directly on `main`; the repository hook blocks `git worktree` and explicitly requires the main checkout.
- No existing branch will be switched. All work is confined to `/Users/kjg/workspace/detekt-baseline-fragments`.

### Convention Pass Plan

- Run Gradle test, check, and detekt tasks after implementation.
- Address all failures and record the exact commands and results below.

### AI Cross Review Pass Plan

- Run the required cross-review tool against this plan before implementation completion.
- Run code review after tests pass; fix every critical or high finding and rerun the affected gates.

## Verification Summary

- Build: PASS (`./gradlew check publishToMavenLocal --no-daemon`)
- Tests: PASS (unit, SPI discovery, and packaged-JAR Gradle consumer write/read integration)
- Convention: PASS (`git diff --check`)
