<h1 align="center">Replicator Battle Simulator</h1>

<p align="center">
  <a href="https://github.com/DevBytAmir/replicator-battle/releases/tag/v0.1.0"><img alt="Version" src="https://img.shields.io/badge/version-0.1.0-blue?style=flat-square"></a>
  <a href="https://github.com/DevBytAmir/replicator-battle/actions/workflows/build.yml"><img alt="Build" src="https://github.com/DevBytAmir/replicator-battle/actions/workflows/build.yml/badge.svg"></a>
</p>

A JavaFX simulation of competing self-replicating entities (replicators)
that mutate, reproduce, and compete for limited resources, built on top
of a given three-phase discrete-event simulation (DES) framework.
Natural selection acts at the level of the gene/replicator here, not the
individual or the group.

## Project Layout

```
src/main/java/
  eduni/distributions/      Frozen: random number distributions (given framework)
  simu/framework/           Frozen: Engine, Clock, EventList, Event, Trace, ArrivalProcess
  simu/model/               Ours: Replicator, the 5 stations, ArenaFormula,
                            MyEngine, EventType
  simu/ui/                  Ours: JavaFX app, controller, views, controls
  simu/data/                Ours: SQLite persistence (SimulationRepository)
  test/                     Console entry point (Simulator.java)
src/main/resources/
  simu/ui/                  CSS/FXML/images for simu.ui, mirroring its package
                            path (JavaFX convention: a view loads its
                            co-located stylesheet via getResource("file.css"))
src/test/java/simu/model/   JUnit tests for the simulation core (headless, no JavaFX)
```

## Where to find things

| Doc | What's in it |
|---|---|
| [`ROADMAP.md`](./ROADMAP.md) | Checklist of what's implemented vs. still a stub, the place to look for what to work on next. The full mechanics for every item are already written into the relevant class's javadoc and the matching GitHub issue, so start there. |
| [`CONTRIBUTING.md`](./CONTRIBUTING.md) | Branching convention, PR workflow, and the changelog/versioning process. |
| [`CHANGELOG.md`](./CHANGELOG.md) | History of notable changes, by version. |

## Architecture

The simulation is tick-based: once per tick, the whole population moves
through all 5 stations in order.

```mermaid
flowchart LR
    Mutation[MutationStation] --> Spawn[SpawnStation]
    Spawn --> Arena[ArenaStation]
    Arena -->|at/under capacity: no-op| Cull[CullStation]
    Arena -->|over capacity, loses| Removed([removed])
    Arena -->|over capacity, wins| Cull
    Cull -->|culling modes only: over capacity| Removed
    Cull --> Death[DeathStation]
    Death -->|rolls death rate, dies| Removed
    Death -->|survives| Mutation
```

- **`Station` interface**: all 5 stations (`MutationStation`,
  `SpawnStation`, `ArenaStation`, `CullStation`, `DeathStation`) implement
  `process(List<Replicator>, SimulationConfig)`, operating on the whole
  population per tick. `MyEngine` holds them as an ordered, swappable
  list, reordering or adding a station is a list edit, not an engine change.
- **Ceiling modes** (`SimulationConfig.CeilingMode`, switchable mid-run): how
  the population is kept at the carrying capacity. Arena fights (default),
  reproduction throttle, hard cap, random cull, weakest-first cull, and
  density-dependent death. Each mode is handled by the station it affects;
  the others leave the population alone.
- **`ArenaFormula`**: a small, swappable interface scoring a replicator
  for combat, kept separate from `ArenaStation` so the formula itself can
  change independently.
- **Two singletons**: `SimulationConfig` (every tunable parameter) and
  `LineageRegistry` (species → parent-species genealogy + colors), following
  the same pattern as the frozen `Clock` singleton.
- **`SimulationRepository` interface + `SqliteSimulationRepository`**:
  persists population history per run, the last-used config and resumable simulation states to an
  embedded SQLite database, so the UI/engine code depends only on the
  interface, not on JDBC/SQLite specifics.

## Building & running

```bash
mvn test             # once there's something to test
mvn javafx:run       # launches simu.ui.SimulatorApp (once implemented)
mvn compile exec:java -Dexec.mainClass=test.Simulator   # console smoke test
```