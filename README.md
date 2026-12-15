<div align="center">

# Replicator Battle

### A live simulation of self-replicating entities that mutate, compete and evolve

[![Release](https://img.shields.io/github/v/release/DevBytAmir/replicator-battle?style=for-the-badge&color=FF8C00&labelColor=1a1a1a)](https://github.com/DevBytAmir/replicator-battle/releases)
[![Build](https://img.shields.io/github/actions/workflow/status/DevBytAmir/replicator-battle/build.yml?branch=main&style=for-the-badge&label=Build&labelColor=1a1a1a)](https://github.com/DevBytAmir/replicator-battle/actions/workflows/build.yml)
[![Tests](https://img.shields.io/badge/Tests-144%20passing-3DDC97?style=for-the-badge&labelColor=1a1a1a)](#testing)
<br/>
[![Java](https://img.shields.io/badge/Java-17-2f6f9f?style=for-the-badge&labelColor=1a1a1a)](#building-and-running)
[![JavaFX](https://img.shields.io/badge/UI-JavaFX%2021-1f7a5a?style=for-the-badge&labelColor=1a1a1a)](#architecture-notes)
[![Storage](https://img.shields.io/badge/Storage-SQLite-455A64?style=for-the-badge&labelColor=1a1a1a)](#saving-and-exporting)
[![Platforms](https://img.shields.io/badge/Platforms-Linux%20%7C%20macOS%20%7C%20Windows-455A64?style=for-the-badge&labelColor=1a1a1a)](https://github.com/DevBytAmir/replicator-battle/releases)

<picture>
  <source media="(prefers-color-scheme: light)" srcset="docs/images/simulation-light.png">
  <img src="docs/images/simulation-dark.png" alt="The Arena with several species fighting, the leaderboard, the population chart and the event log" width="900">
</picture>

Replicator Battle is a JavaFX application that simulates competing self-replicating entities. Each replicator copies itself, mutates into new species, fights for a limited supply and dies. Natural selection acts on the replicators themselves, not on individuals or groups, so you can watch a lineage rise, split, take over or go extinct.

It runs on a three-phase discrete-event simulation (DES) framework we were given and left untouched. Everything on top of it is ours: the model, the Arena, the controller, the UI and the persistence.

</div>

> **A toy model, not biology.** The rules are deliberately simple and the numbers are made up. The point is to see selection, mutation and crowding interact, and to tune the knobs until something interesting happens.

## Contents

1. [Screenshots](#screenshots)
2. [Features](#features)
3. [Building and running](#building-and-running)
4. [How the simulation works](#how-the-simulation-works)
5. [Using the app](#using-the-app)
6. [Measured results](#measured-results)
7. [Saving and exporting](#saving-and-exporting)
8. [Project layout](#project-layout)
9. [Architecture notes](#architecture-notes)
10. [Testing](#testing)
11. [API documentation](#api-documentation)
12. [Contributing](#contributing)
13. [Credits](#credits)

## Screenshots

### The Arena

Every living replicator is drawn. The shape and color show its species, the size shows its strength, a line and rings mark each fight, and a newborn appears beside its parent. Each effect can be switched off from the **Effects** menu.

![The Arena in the dark theme](docs/images/simulation-dark.png)

### Soap

**Mods > Soap** sends a hand across the Arena that wipes a share of the replicators. It can also turn up as a bar of soap you have to click.

![The hand sweeping across the Arena](docs/images/soap.png)

<details open>
<summary>More screenshots</summary>

### Light theme

Two themes, switchable from the **View** menu.

![The light theme](docs/images/simulation-light.png)

### Lineage tree and results

<table>
  <tr>
    <td width="38%" valign="top">
      <b>Lineage tree.</b> Every species ever created, as a tree of who mutated from whom.<br/><br/>
      <img src="docs/images/lineage-tree.png" alt="The lineage tree" />
    </td>
    <td width="62%" valign="top">
      <b>Run results.</b> A podium, the winner's evolved traits against the seed, and run totals. It updates while the run goes on and appears by itself when a run ends.<br/><br/>
      <img src="docs/images/run-results.png" alt="The run results window" />
    </td>
  </tr>
</table>

### Startup splash

A skippable poster with music (click or press any key).

![The startup splash](docs/images/splash.png)

</details>

## Features

| Area | What you get |
| --- | --- |
| Simulation | Reproduction, mutation, death and Arena fights in a fixed five-station pipeline, with exact ticks and a smooth speed control from 1 to 200 ticks a second |
| Population control | Six ceiling modes that hold the population at a carrying capacity, switchable while the run is going |
| Evolution limits | A cap on how far one mutation can move a trait, and an optional soft ceiling on attack, defense and HP |
| Coexistence | An optional diversity mode that lets a weak, rare species survive next to a strong, common one |
| Arena view | One shape per species, size by strength, fight lines, culls, births and mutations, each an optional effect |
| Inspection | Species leaderboard, a details panel per species, a filterable event log, a lineage tree and a live results window |
| Run endings | Stop at a tick, on extinction, or when one species has dominated for a long stretch, followed by a results screen with a podium and awards |
| Persistence | Saves the run history and the last settings to SQLite, resumable saves under a name, and CSV export of runs and the event log |
| Mods | The soap: a hand animation that wipes part of the population |
| Interface | Dark and light themes, a menu bar, shortcuts, tooltips on every setting and an adjustable layout |

## Building and running

**Download.** Each [release](https://github.com/DevBytAmir/replicator-battle/releases) has a single installer per system, with its own Java runtime built in:

| System | File |
| --- | --- |
| Windows | `ReplicatorBattle-<version>-windows-x64.exe` |
| macOS (Apple silicon) | `ReplicatorBattle-<version>-macos-arm64.dmg` |
| macOS (Intel) | `ReplicatorBattle-<version>-macos-x64.dmg` |
| Linux (Debian, Ubuntu) | `ReplicatorBattle-<version>-linux-x64.deb` |
| Linux (Fedora, openSUSE) | `ReplicatorBattle-<version>-linux-x64.rpm` |

The installers are not signed, so Windows and macOS may warn before running them. There is no Linux ARM build.

**From source.** You need JDK 17 or newer and Maven.

```bash
mvn clean test       # clean matters: a stale class built by an IDE can otherwise be skipped
mvn javafx:run       # launches simu.ui.SimulatorApp
                     # add -Dreplicator.skipSplash=true to skip the startup splash
mvn compile exec:java -Dexec.mainClass=test.Simulator   # console smoke test, no UI
```

## How the simulation works

The simulation is tick-based. Once per tick the whole population moves through five stations in order.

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

Each replicator carries a reproduction rate, a mutation rate, a death rate and three combat traits: attack, defense and HP. Its **strength** is the three added together, and the higher strength wins a fight.

- **Mutation.** A mutating replicator changes by a random amount of up to the *mutation cap* (25% by default). A mutation that changes a trait creates a **new species** that remembers its parent, so the whole ancestry is recorded. The mutation mode picks whether all traits mutate together or each rolls on its own.
- **Reproduction.** A replicator may spawn a copy of itself, which appears beside it.
- **Arena.** Over capacity, the population is shuffled and paired off (never a parent against its own child, unless you allow it), and the loser of each fight is removed.
- **Death.** Each replicator also has a chance per tick to die of natural causes.

### Ceiling modes

How the population is held at the carrying capacity. Switchable while running.

| Mode | What it does |
| --- | --- |
| Arena fights (default) | Over capacity, everyone is paired off and each fight's loser is removed. Births are unchecked |
| Reproduction throttle | The reproduction rate shrinks as the population nears capacity, reaching zero at it |
| Hard cap | Spawning stops at capacity |
| Random cull | Over capacity, random replicators are removed until the population fits |
| Weakest-first cull | Over capacity, the weakest are removed until it fits |
| Density-dependent death | The death rate rises toward the reproduction rate with crowding, so births and deaths balance at capacity |

### Keeping growth under control

Left alone, the strongest lineage can grow without limit: in our runs, traits passed 1e110 in a few thousand ticks. Two settings tame that.

- **Mutation cap %**: the most a single mutation can change a trait, as a percentage of its value.
- **Soft ceiling**: as a trait gets close to the ceiling its mutation gains shrink, and at the ceiling it stops growing. Losses are unaffected. 0 turns it off.

### Letting several species coexist

In long runs one lineage usually takes over. The **Diversity** setting (off by default) offers *Protect rare species*: in an Arena fight, when the loser's species is the smaller of the two, the fight goes the other way with a probability of one minus that species' share of the population. A species holding 2% of the population escapes 98% of the time, one holding 90% only 10%. One replicator still dies per fight, so the population stays at capacity; the deaths just fall more on the common species. It only applies to the Arena fights ceiling mode.

## Using the app

| Control | What it does |
| --- | --- |
| **Start / Pause / Resume** | Pause freezes the run in place; nothing is saved |
| **Stop** | Ends the run: saves its population history, then clears the board |
| **Step** | Advances exactly one tick |
| **Reset** | Discards the run without saving (asks first) |
| **Speed** | Ticks simulated per real second, with presets from 1 to 200 |
| **Stop at tick** | A run pauses itself at this tick and shows its results (0 = no limit) |
| **End on dominance** | Pauses with results once one species holds 90% of the population for 250 ticks |
| **Ceiling mode / Carrying capacity** | How, and at what size, the population is held |
| **Mutation cap % / Soft ceiling / Diversity** | The evolution limits and the coexistence mode, all live |
| **Setup > Seed values** | Starting traits of the first replicator; locked while a run is active |
| **File > Save simulation** | Saves the full state (population, lineage, clock) under a name |
| **File > Resume saved simulation** | Reopens a save, paused at its saved time |
| **File > Export...** | Run history and the event log as CSV |
| **View > Run results** | Live window: the winner so far, its evolved traits, run totals and top species |
| **View > Lineage tree** | Every species as a tree of who mutated from whom |
| **Effects** | Switch each Arena animation on or off |
| **Mods > Soap** | Use soap now, pick its strength, or let a bar of soap turn up now and then |

A value typed into a numeric field is clamped to its valid range, and a red message under the field says what was used.

**Shortcuts:** `Space` start, pause or resume, `S` step, `R` reset, `Ctrl+S` save, `Ctrl+O` resume a save, `Ctrl+E` setup, `Ctrl+L` lineage tree, `Ctrl+R` run results.

## Measured results

What we measured, and how far to trust it.

| | Result |
| --- | --- |
| Soft ceiling off, 3,000 ticks, both mutation modes, three runs each | The largest trait reaches **1e110 to 1e126** |
| Soft ceiling at 50, same runs | The largest trait is **exactly 50.0** every time |
| Diversity off, a strong common species against a weak rare one, no mutation, 40 seeded runs | The rare species survives in **0 of 40** |
| Diversity on, same setup | The rare species survives in **40 of 40** |

These are controlled experiments on the mechanisms, written as tests where they are stable. They show that each setting does what it says, not how it behaves in a long run with random mutation: there, every mutant is its own species, so a population is mostly a crowd of tiny species whether the diversity mode is on or off. With the soft ceiling on, nearly the whole population ends up at the cap (in three 3,000-tick runs, 188 of the 190 living replicators had all three traits within 10% of it), so fights have almost no strength difference left to decide them.

## Saving and exporting

- The **run history** (the population of every species, tick by tick) is saved when you press **Stop**, and the **last settings** are restored on the next launch. Both live in `replicator-battle.db`, an SQLite file next to where the app is started (an installed copy keeps it in `.replicator-battle` in your home folder).
- A **save** stores the complete state of a simulation under a name so you can resume it exactly. Saves are kept in the same database.
- **File > Export...** writes the run history and the event log as CSV.

## Project layout

```
src/main/java/
  eduni/distributions/      Provided, untouched: random number distributions
  simu/framework/           Provided, untouched: Engine, Clock, EventList, Event, Trace
  simu/model/               Ours: Replicator, the five stations, ArenaFormula,
                            MyEngine, SimulationConfig, LineageRegistry
  simu/ui/                  Ours: the JavaFX app, controller, views and controls
  simu/data/                Ours: SQLite persistence (SimulationRepository)
  test/                     Console entry point (Simulator.java)
src/main/resources/
  simu/ui/                  Images, the splash poster and music; mirrors the package path
  style.css, style-light.css  The two themes
src/test/java/              JUnit tests
docs/images/                The screenshots used in this README
```

## Architecture notes

- **`Station` pipeline.** The five stations (`MutationStation`, `SpawnStation`, `ArenaStation`, `CullStation`, `DeathStation`) all implement `process(List<Replicator>, SimulationConfig)` and work on the whole population per tick. `MyEngine` holds them as an ordered, swappable list, so reordering or adding a station is a list edit, not an engine change.
- **Exact ticks.** The provided `Engine.run()` always finishes the event that crosses its end time. `MyEngine.runUntil` processes only the events up to a target, and the controller paces them against the wall clock, so the tick rate follows the speed setting exactly.
- **One swappable combat formula.** `ArenaFormula` scores a replicator for a fight and is kept separate from `ArenaStation`; `StrengthFormula` is the current one.
- **Two singletons.** `SimulationConfig` holds every tunable setting, and `LineageRegistry` holds the species genealogy and colors, like the provided `Clock`.
- **Events, not polling.** Stations report what happens (`KILL`, `DEATH`, `MUTATION`, `CULL`, `WIPE`, `EXTINCTION`) to an `EventSink`. The event log, the details panel, the Arena animations and the results all consume the same stream.
- **UI thread discipline.** The simulation runs on its own thread; `SimulationController` hands snapshots to listeners on the JavaFX thread. The Arena draws everything on one `Canvas`, because thousands of scene-graph nodes made CSS re-matching stall the frame.
- **Persistence behind an interface.** The UI and engine depend on `SimulationRepository`, not on JDBC; `SqliteSimulationRepository` is one implementation.

## Testing

```bash
mvn clean test       # 144 tests and the checkstyle rules
```

The simulation core is tested headless, with no JavaFX. The tests cover each station, the ceiling and diversity modes, the soft ceiling, saving and loading, the controller's pacing and the event stream. Checkstyle runs as part of the build and is enforced in CI on every pull request.

## API documentation

Every public class and member has Javadoc. To export it:

```bash
mvn javadoc:javadoc  # writes target/site/apidocs/index.html
```

## Contributing

Branching, the pull request workflow and the changelog and versioning process are in [CONTRIBUTING.md](CONTRIBUTING.md). Notable changes are in [CHANGELOG.md](CHANGELOG.md), and [ROADMAP.md](ROADMAP.md) lists what is done and what is next.

## Credits

Built by Amir, Stefan, Olga and Tara for a university programming course. The simulation framework underneath it was provided with the course.
