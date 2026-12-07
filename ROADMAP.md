# Roadmap

What's done vs. still a stub. Check the box in the same PR that finishes
it. Each item maps 1:1 to an issue in the **Issues** tab.

## 1. Build & framework migration

- [x] #1 Set up Maven project layout and `pom.xml`
- [x] #2 Move frozen framework files into the Maven layout
- [x] #3 Add CI build workflow (runs on every PR)
- [x] #4 Get the console smoke test building and running

## 2. Simulation core

Tick-based: `MutationStation` → `SpawnStation` → `ArenaStation` → `CullStation` →
`DeathStation`, the whole population runs through all 5 every tick.

- [x] #5 Implement the `Replicator` entity
- [x] #6 Confirm the `Station` interface and the 5 stations
- [x] #7 Implement `SpawnStation`
- [x] #8 Implement `MutationStation` (both mutation modes)
- [x] #9 Implement `LineageRegistry` singleton
- [x] #10 Implement `ArenaStation` (capacity-triggered random pairing + combat)
- [x] #14 Implement `DeathStation`
- [x] #15 Implement `SimulationConfig` singleton
- [x] #16 Implement `MyEngine`'s constructor and `initialize()`
- [x] #17 Implement `MyEngine`'s tick processing
- [x] #18 Carrying-capacity throttle (as the reproduction-throttle and hard-cap ceiling modes)
- [x] #19 Write headless unit tests for the simulation core
- [x] #30 Implement `ArenaFormula`

## 3. JavaFX visualization

- [x] #20 Define the `SimulationSnapshot` data shape
- [x] #21 Implement `PopulationChartView`
- [x] #22 Species leaderboard (replaces the planned `VoidView`)
- [x] #23 Implement `SimulatorApp` layout and wiring

## 4. JavaFX controls & config

- [x] #24 Implement `ControlPanel` (includes a live speed slider and a
      Step button, not just Start/Pause/Resume/Stop)
- [x] #25 Implement `SimulationController`'s background thread loop
      (includes live-speed reading and single-event `step()`)
- [x] #26 Wire `ControlPanel` → `SimulationController` → `MyEngine`
- [x] #54 Fast-forward control: no button; the speed slider covers 1 to 200 ticks per second with presets

## 5. Persistence

- [x] #27 Define `SimulationRepository` interface and data classes (`simu.data`)
- [x] #28 Wire persistence into `SimulationController` and `SimulatorApp`
- [x] #29 Implement `SqliteSimulationRepository`

## 6. Shipped without a separate issue (PR #65)

- [x] Selectable ceiling modes (Arena fights, reproduction throttle, hard cap, random cull,
      weakest-first cull, density-dependent death) with `CullStation`
- [x] Event reporting (`EventSink`) and per-species trait averages (`SpeciesStats`)
- [x] Resumable saves (`EngineState` in SQLite) and CSV export of runs and the event log
- [x] Speed in exact ticks per second (`MyEngine.runUntil`, wall-clock pacing)
- [x] Results screen with podium, per-stat awards and automatic endings (tick limit, extinction,
      dominance)
- [x] Leaderboard, species details, event log with filters, lineage tree, menus and shortcuts

## 7. Open work

- [x] #55 Expose per-replicator state in the snapshot for the Arena
- [x] #56 Arena view: replicator appearance (shape per species, size by strength)
- [x] #57 Arena view: show fights and removals (fight lines, fading removals)
- [x] #58 Arena view: show replication (newborns appear beside their parent with a linking line)
- [x] #60 Soft ceiling on unbounded traits (the mutation cap is done)
- [x] #61 `ControlPanel`: mutation cap and soft ceiling fields, clamp message for seed values
- [x] #62 Bound the samples list in `SimulationController`
- [x] #66 Let several species coexist (species diversity)
- [ ] #67 Investigate a reported freeze around tick 25,000 (not reproduced)

## Backlog / stretch (not required for a working v1, no issue drafted yet)

- [ ] `scavengeRate` (loser's resources converted to bonus offspring)
- [ ] `senseRate`/evasion-before-pairing, `aggression`
- [ ] `cooperation`/kin-bonus between same-species replicators
- [x] Lineage-tree view (walking `LineageRegistry`'s parent map)
