# Changelog

All notable changes to this project are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project uses [Semantic Versioning](https://semver.org/) (`MAJOR.MINOR.PATCH`).

## [Unreleased]

### Added

- A short recording of a run, ending with the soap, at the top of the README (`docs/demo.gif`).

## [0.2.2] - 2026-12-16

### Fixed

- An installed copy stopped after the poster with "Could not open SQLite database" when it was started from a folder it
  may not write to, as happens on macOS. Installed copies now keep `replicator-battle.db` in `.replicator-battle` in the
  user's home folder; running from the source or the jar is unchanged.

## [0.2.1] - 2026-12-07

### Changed

- The release workflow now builds one native installer per platform instead of a zipped folder: a `.exe` for Windows, a `.dmg`
  for macOS (Apple silicon and Intel), and a `.deb` and `.rpm` for Linux. Each bundles its own Java runtime. The Linux job
  also checks that the jar starts and keeps running, and a change to the workflow builds the installers on the pull request.
- Dropped the Linux ARM build: JavaFX 21 has no ARM Linux jars on Maven Central (they start at JavaFX 23, which needs Java 21).
  The Intel macOS job moved from the retired `macos-13` runner to `macos-15-intel`.

### Fixed

- The runnable jar and the packaged apps refused to start with "JavaFX runtime components are missing". They now start
  from `simu.ui.Launcher`, a class that does not extend `Application`; running from the IDE or `mvn javafx:run` is unchanged.

## [0.2.0] - 2026-12-07

### Added

- API documentation: every public class and member of `simu.model`, `simu.ui` and `simu.data` now has Javadoc with its
  `@param`, `@return` and `@throws` tags, and issue references were removed from it. `mvn javadoc:javadoc` exports it to
  `target/site/apidocs/index.html` with no warnings under full doclint for our packages (the provided framework is documented
  as given).
- Species diversity mode (`SimulationConfig.DiversityMode`, off by default, switchable while running, saved with the config,
  with a "Diversity" dropdown in the control bar) (#66). "Protect rare species": in an Arena fight, when the loser's species
  is the smaller of the two, the fight goes the other way with a probability of one minus the loser species' share of the
  population. One replicator still dies per fight, so the population stays at capacity; the deaths fall more on the common
  species. In a controlled test (a strong common species against a weak rare one, no mutation, 40 seeded runs) the rare species
  survived in 0 runs without it and in all 40 with it. It only affects the Arena fights ceiling mode.
- `ControlPanel` fields for the mutation cap and the soft ceiling, both live (the engine reads them every tick). When a value
  is clamped (for example Death % 150 becomes 100) or isn't a number, a red message under the field says what was used, instead
  of the field silently changing (#61). The mutation cap is now saved with the config too; it was lost on restart before.
- Optional soft ceiling for attack, defense and HP (`SimulationConfig.softCeiling`, off by default, saved with the config).
  The closer a trait gets to the ceiling, the smaller its mutation gains, and a trait at or above it stops growing; losses are
  unaffected. Over 3,000 ticks a run that otherwise reaches traits of 1e110 and beyond stays at the ceiling. Tara's work
  (#60); `ControlPanel` gets the field in #61.
- Seed replicator settings in `SimulationConfig` (reproduction, mutation and
  death rates, attack, defense, HP), clamped in the setters, and fields for
  them in `ControlPanel`.
- `SimulatorApp` builds the engine and controller and places `ControlPanel`
  at the bottom, replacing the placeholder buttons.
- `LineageRegistry`: added species lineage tracking.
- `MutationStation`: implemented the second mutation mode `ALL_TOGETHER`.
- Added mutation magnitude configuration and trait validation.
- Added SQLite-backed simulation run persistence.
- Added saving and loading of the last-used configuration.
- Added automatic database schema creation and connection cleanup.
- Selectable ceiling modes (`SimulationConfig.CeilingMode`, changeable while running): Arena fights
  (the default), reproduction throttle, hard cap, random cull, weakest-first cull and
  density-dependent death, with a new `CullStation` and a `CULL` event.
- Stations report what happens through `EventSink` (`SimulationEvent`: kill, cull, death, mutation,
  extinction), and `MyEngine.speciesStats()` gives per-species trait averages (`SpeciesStats`).
- `MyEngine.captureState()` / `restoreState()` with `EngineState`, so a run can be resumed exactly.
- `MyEngine.runUntil(time)` runs every event up to a time and none after it; `Engine.run()` always
  finishes the event that crosses its end time.
- `SimulationConfig.maxTicks` (tick limit, 0 = none) and `endOnDominance`, both saved with the config.
- `LineageRegistry`: a species' color is derived from its parent's with a small hue shift; added
  `reset()`, `restore()` and accessors so the registry can be saved.
- `SimulationRepository.saveState` / `listStateNames` / `loadState`: resumable `EngineState` saves in
  SQLite (`saved_states`, `saved_replicators`, `saved_species`).
- `CsvExport`: run history and event logs as CSV, with tick and time columns.
- `SimulationController` delivers events, per-species stats and a tick-limit notification to listeners, and
  adds `finishRun()` (save, then clear), `reset()` (discard), `saveNow()`, `saveState()`, `restoreState()`
  and `snapshotSamples()`. Engine slices run under a lock so saves and exports see a consistent state.
- Run statistics and a results screen: podium (winner, second and third with their specs), how the winner
  evolved against the seed, who did best at each stat, and run totals. A run can end by itself at a
  "Stop at tick", when every species dies out, or when one species holds 90% of the population for 250
  ticks ("End on dominance").
- Stats are shown compactly (`StatFormat`), since unbounded traits can reach values like 1e39.
- Leaderboard (species ranked by population with trend arrows), species details (live trait averages,
  Arena kills and losses, ancestry), an event log filterable by type and species with CSV export, a lineage
  tree window, a status header and a live "Run results" window.
- Menu bar (File, Setup, View, Help), keyboard shortcuts (Space, S, R, Ctrl+S/O/E/L/R), save and resume of
  full simulation state, run-history and event-log CSV export, a resizable `SplitPane` layout, dark (teal)
  and light themes, and speed presets up to 200 ticks per second.
- Controls for ceiling mode, "Stop at tick" and "End on dominance"; a confirmation before Reset.
- Events name the individuals involved (`SimulationEvent.replicatorId` / `otherReplicatorId`), and listeners receive a
  per-replicator view of the population (`ReplicatorInfo`, `SimulationListener.onReplicators`), sampled evenly above
  500 replicators so a huge population can't flood the UI. (#55)
- The Arena draws one shape per living replicator: a shape and color per species, a size that shows its strength
  relative to the rest, and a short line from the killer to its victim when a fight happens. (#56, #57)
- `SimulationRepository.appendRunSamples` and `deleteRun`, so a run can be written in pieces. (#62)
- Arena animations for every kind of change: fights get a brighter, longer line with a green ring on the winner and a red ring
  on the loser, culled replicators flash a ring, a newborn pops out beside its parent with a line between them, and a replicator
  that mutates takes on its new species' shape and color with a pulse. (#58)
- Effects menu in the menu bar: fight lines and rings, cull flashes, births, mutation pulses and explosions can each be switched off,
  with "Turn all on" and "Turn all off". The Explosions checkbox moved there from the control bar.
- Startup splash: a poster with music shows for 3 seconds before the main window, and a click or any key skips it. Based on Tara's
  original, with a screen-fit poster, a fade-out, no crash if the poster or music is missing or can't be played (the splash is then
  silent or skipped), and `-Dreplicator.skipSplash=true` to skip it. The music is a 6-second WAV: JavaFX's MP3 support needs codecs
  many Linux systems lack, and the original 108-second MP3 was 4 MB for a 3-second splash.
- Soap wipe: `MyEngine.wipe` / `SimulationController.wipe` remove about a given share of the living replicators at random (never the
  last one) and report each as a `WIPE` event, so the event log, results screen and Arena show them. Run results count them as
  "Wiped by soap".
- Mods menu with the soap mod (by Olga, reworked): "Use soap now" plays a hand sweeping across the Arena and, as it reaches the far
  side, wipes a share of the replicators (light 25%, medium 50% or strong 75%). "Soap bonus" lets a pulsing bar of soap turn up by
  itself now and then, only while the simulation runs, to be clicked. Off by default.

### Changed

- `ROADMAP.md` synced with the shipped simulator: finished items ticked, a section for what shipped
  without an issue, and the open issues listed (#55 to #58, #60 to #62, #66, #67).
- Stop saves the run and clears the board before showing its results (Pause only freezes it, Reset
  discards it). Every dialog has the main window as its owner.
- `SimulatorApp` is now wiring and layout only; menus, the header and dialogs are separate classes, and
  cleanup happens in `Application.stop()`.
- Removed `VoidView` (superseded by the leaderboard) and the duplicated `SpeciesColors` palette; all views
  take species colors from `LineageRegistry`.
- The UI uses ticks everywhere (header, chart axis, event log, CSV) instead of a tick count next to a
  mm:ss clock that showed the same number.
- Removed the unused `TestRepository` stub.
- `ArenaStation` only runs in the Arena fights ceiling mode; `SpawnStation` and `DeathStation` honour
  the other modes. `SpawnStation` now reads the config, so its tests pass a real one.
- `MyEngine.initialize()` runs only once, so repeated `run()` slices do not
  reseed the population. The first tick is one interval in.
- `SimulatorApp` window layout (header, Top Species, Arena, Statistics,
  controls) with placeholder panels and a dark `style.css` theme.
- `.github/pull_request_template.md`: What/Verified/Checklist, matching
  the PR checklist in `CONTRIBUTING.md`.
- `.github/CODEOWNERS`: auto-requests `@DevBytAmir` as reviewer on every PR.
- `.editorconfig`: 4-space indentation everywhere (including the frozen
  `eduni`/`simu.framework` packages), 2-space for YAML (`.yml`/`.yaml`
  can't use tabs). The frozen packages keep their original CRLF line
  endings, only indentation changed project-wide.
- `.github/ISSUE_TEMPLATE.md`: Depends on / Context / Scope / Acceptance
  criteria, matching the shape every existing issue already uses.
- `ArenaFormula`: a small, swappable interface scoring a replicator for
  combat, kept separate from `ArenaStation` so the formula can change
  independently. Exact ties are decided by a coin flip via `winner(...)`.
- `StrengthFormula`: default `ArenaFormula`, score = `attack + defense + hp`,
  with unit tests.
- `ArenaStation`: when population exceeds `SimulationConfig.carryingCapacity`
  (default 100), pairs replicators at random, resolves each pair with
  `ArenaFormula`, and removes the loser. `SimulationConfig.pairingMode` sets
  who can fight: `NO_PARENT_CHILD` (default, never a parent against its own
  child) or `ANY`.
- `Replicator`: `attack`, `defense` and `hp` stats with getters and setters.
- `MutationStation`: also mutates `attack`, `defense` and `hp`, each rolled
  against the replicator's mutation rate.
- `DeathStation`: the passive death roll, now an ordinary pipeline
  station instead of an async per-replicator timer.
- `MutationStation`: rolls each replicator's mutation rate and, on success,
  mutates its mutation, death and reproduction rates by up to 25% of their
  original value (random direction).
- `SimulationConfig`: getter and setter for the `MutationMode` enum.
- MyEngine tick loop and SimulationConfig.tickInterval (#16, #17)
- `DeathStation` implemented by using the same rolling logic as we do in `MutationStation`
- `SimulationConfig` the mutation mode to be `ALL_TOGETHER` and added some methods surrounding mutation
- `MutationStation`: rates are kept within 0–100 and stats never go below 0.
  `ALL_TOGETHER` mode is implemented: one roll per replicator, and every trait
  is scaled by the same signed factor. Death and reproduction rolls are unchanged.
- `MyEngine`: the default constructor wires the four stations in order
  (`MutationStation` → `SpawnStation` → `ArenaStation` → `DeathStation`).
  A package-private constructor takes a custom station list for tests.
- `DeathStation`, `MutationStation`: the random source can be injected for tests.
- Headless unit tests for the simulation core (`MyEngineTest`, plus extended
  `MutationStationTest`, `DeathStationTest` and `ArenaStationTest`).

- Reformatted every file in the project, including the frozen
  `eduni`/`simu.framework` packages, from tabs to 4-space indentation,
  per the new `.editorconfig`. The frozen packages' *logic* is
  untouched, only indentation changed (they're no longer byte-identical
  to the original zip, see issue #2).
- Reworked the simulation model (v2) after design discussion with the
  team: tick-based instead of per-replicator async events, combat
  decoupled from reproduction, carrying capacity enforced entirely in
  `ArenaStation` instead of a separate throttle. Station order is now
  `MutationStation` → `SpawnStation` → `ArenaStation` → `DeathStation`.
  `RecoveryStation` and `AbstractStation` are removed (no HP depletion
  to recover from, no per-replicator queue). `EventType` collapsed to a
  single recurring `TICK`. Full rationale in the design doc and in each
  station's updated GitHub issue.

### Fixed

- The speed slider now sets `simulationSpeed`, the value the controller reads
  on every slice, so it changes the pace of a running simulation.
- `SimulationController` background loop: start, pause, resume, stop and
  step. Speed is read from `SimulationConfig` on every slice, and `step()`
  advances exactly one event. Listeners are notified on the UI thread.
- `SimulationConfig.simulationSpeed` (simulated time per wall-clock second).
- `MyEngine` end-of-slice observers with per-species live counts.
- Speed was not honoured below about 20 ticks per second: every slice finished at least one tick. The
  controller now paces itself against the wall clock with `MyEngine.runUntil`, so speed is ticks per second
  (1 tick/s and up), and the run can stop itself at the tick limit.
- The controller re-reported every species that ever existed on every tick, slowing long runs; each
  extinct species is now reported once.
- The leaderboard rebuilt its rows constantly, so the first click on a species never registered.
- The population chart showed a 2-second window and redrew every frame, so it flickered and had no readable
  axis; it now shows a 120-tick window of the biggest species, redrawn about 8 times a second.
- Arena dots moved a fixed distance per frame, so their speed followed the monitor's refresh rate; they now
  move by elapsed time and fade in and out. Explosions play on death only.
- Arena dots were proportional stand-ins (at most 100) rather than the replicators themselves.
- The controller kept every population sample in memory until a run ended; it now writes them to the repository every
  5,000 samples, so memory stays bounded on long runs. Exports, checkpoints and Stop still see the whole run, and Reset
  or resuming a save removes the part already written. (#62)
- The Arena stalled the UI with a few hundred replicators: every replicator was its own scene-graph node, so each birth and
  death triggered a CSS pass over the whole stylesheet. It is now painted on one canvas, and event log cells reuse their
  nodes instead of building new ones for every update.
- Density-dependent death let the population run far past the carrying capacity: it only doubled the death rate at capacity, so
  with the default rates the population levelled off near 9 times the capacity (and never with faster reproduction). The death rate
  now rises toward the reproduction rate as the population nears capacity, so births and deaths balance at the capacity.
- Per-replicator samples for the UI are taken from the population directly (`MyEngine.replicators(max)`) instead of copying
  every replicator first, so a very large population costs no more per slice than a small one.
- Arena dots kept their original species' shape and color after mutating into a new species; they now change with it.
- The event log's filter checkboxes wrap onto a second line instead of being cut off.
- Soap and hand images moved to `/simu/ui/` like the other Arena resources, and a missing image no longer stops the app starting.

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

[Unreleased]: https://github.com/DevBytAmir/replicator-battle/compare/v0.2.2...HEAD
[0.2.2]: https://github.com/DevBytAmir/replicator-battle/compare/v0.2.1...v0.2.2
[0.2.1]: https://github.com/DevBytAmir/replicator-battle/compare/v0.2.0...v0.2.1
[0.2.0]: https://github.com/DevBytAmir/replicator-battle/compare/v0.1.0...v0.2.0
[0.1.0]: https://github.com/DevBytAmir/replicator-battle/releases/tag/v0.1.0
