# Changelog

All notable changes to this project are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project uses [Semantic Versioning](https://semver.org/) (`MAJOR.MINOR.PATCH`).

## [Unreleased]

### Added

- `.github/pull_request_template.md`: What/Verified/Checklist, matching
  the PR checklist in `CONTRIBUTING.md`.
- `.github/CODEOWNERS`: auto-requests `@DevBytAmir` as reviewer on every PR.
- `.editorconfig`: 4-space indentation by default, 2-space for YAML
  (`.yml`/`.yaml` can't use tabs). The frozen `eduni`/`simu.framework`
  packages are scoped to keep their original tab indentation.
- `.github/ISSUE_TEMPLATE.md`: Depends on / Context / Scope / Acceptance
  criteria, matching the shape every existing issue already uses.

### Changed

- Reformatted every file in the project, including the frozen
  `eduni`/`simu.framework` packages, from tabs to 4-space indentation,
  per the new `.editorconfig`. The frozen packages' *logic* is
  untouched, only indentation changed (they're no longer byte-identical
  to the original zip, see issue #2).

## [0.1.0] - 2026-11-12

### Added

- Frozen course framework files (`eduni.distributions`, `simu.framework`)
  moved in verbatim and unmodified, plus the console entry point
  (`test/Simulator.java`).
- Maven project layout and `pom.xml` (JavaFX, JUnit 5, SQLite JDBC
  driver, `maven-shade-plugin` for a runnable fat jar,
  `maven-checkstyle-plugin` bound to the `validate` phase).
- `config/checkstyle.xml`: tailored to this project's tab-indented style
  rather than a default ruleset; excludes the frozen
  `eduni`/`simu.framework` packages.
- `.gitignore` covering build output, native packaging artifacts, IDE
  files, and OS junk across Windows/macOS/Linux.
- `.github/workflows/build.yml`: runs `mvn test` (which also runs
  Checkstyle) on every PR into `main`.
- `.github/workflows/release.yml`: on a published GitHub Release,
  packages a self-contained native build (via `jpackage`) for Windows,
  macOS (x64 + arm64), and Linux (x64 + arm64), attached to the release.
- Simulation core scaffolding (`simu.model`): `Replicator`, the
  `Station` interface and `AbstractStation` base, the 4 stations
  (`SpawnStation`, `MutationStation`, `ArenaStation`,
  `RecoveryStation`), `EventType`, `MyEngine`, and the
  `SimulationConfig`/`LineageRegistry` singletons: stub classes only,
  no simulation logic implemented yet.
- JavaFX UI scaffolding (`simu.ui`): `SimulatorApp`,
  `SimulationController`, `SimulationListener`, `SimulationSnapshot`,
  `PopulationChartView`, `VoidView`, `ControlPanel`: stub classes only.
  `SimulationController` includes `step()` (single-event advance while
  paused) alongside start/pause/resume/stop, and treats simulation
  speed as a live-read value rather than read once at Start. Together
  these satisfy the course requirement that a running simulation be
  influenceable (speed up/slow down/step) while running.
- `src/main/resources/simu/ui/` placeholder, mirroring the `simu.ui`
  package for future CSS/FXML/images.
- SQLite persistence layer (`simu.data`): `SimulationRepository`
  interface, `SqliteSimulationRepository` implementation,
  `PopulationSample`/`ConfigSnapshot` data classes: stub only, no
  logic implemented yet.
- README, ROADMAP, and CONTRIBUTING docs, matched 1:1 to a set of
  fine-grained GitHub issues (see `ROADMAP.md` checkboxes).

[Unreleased]: https://github.com/DevBytAmir/replicator-battle/compare/v0.1.0...HEAD
[0.1.0]: https://github.com/DevBytAmir/replicator-battle/releases/tag/v0.1.0
