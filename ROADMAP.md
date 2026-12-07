# Roadmap

What's done vs. still a stub. Check the box in the same PR that finishes
it. Each item maps 1:1 to an issue in the **Issues** tab.

## 1. Build & framework migration

- [x] #1 Set up Maven project layout and `pom.xml`
- [x] #2 Move frozen framework files into the Maven layout
- [ ] #3 Add CI build workflow (file exists, unverified on a real PR)
- [ ] #4 Get the console smoke test building and running

## 2. Simulation core

Tick-based: `MutationStation` → `SpawnStation` → `ArenaStation` →
`DeathStation`, the whole population runs through all 4 every tick.

- [ ] #5 Implement the `Replicator` entity
- [ ] #6 Confirm the `Station` interface and the 4 stations
- [ ] #7 Implement `SpawnStation`
- [x] #8 Implement `MutationStation` (both mutation modes)
- [ ] #9 Implement `LineageRegistry` singleton
- [x] #10 Implement `ArenaStation` (capacity-triggered random pairing + combat)
- [x] #14 Implement `DeathStation`
- [x] #15 Implement `SimulationConfig` singleton
- [x] #16 Implement `MyEngine`'s constructor and `initialize()`
- [x] #17 Implement `MyEngine`'s tick processing
- [x] #19 Write headless unit tests for the simulation core
- [x] #30 Implement `ArenaFormula`

## 3. JavaFX visualization

- [x] #20 Define the `SimulationSnapshot` data shape
- [x] #21 Implement `PopulationChartView`
- [x] #22 Species leaderboard (replaces the planned `VoidView`)
- [ ] #23 Implement `SimulatorApp` layout and wiring

## 4. JavaFX controls & config

- [x] #24 Implement `ControlPanel` (includes a live speed slider and a
      Step button, not just Start/Pause/Resume/Stop)
- [x] #25 Implement `SimulationController`'s background thread loop
      (includes live-speed reading and single-event `step()`)
- [ ] #26 Wire `ControlPanel` → `SimulationController` → `MyEngine`

## 5. Persistence

- [x] #27 Define `SimulationRepository` interface and data classes (`simu.data`)
- [ ] #28 Wire persistence into `SimulationController` and `SimulatorApp`
- [x] #29 Implement `SqliteSimulationRepository`

## Backlog / stretch (not required for a working v1, no issue drafted yet)

- [ ] `scavengeRate` (loser's resources converted to bonus offspring)
- [ ] `senseRate`/evasion-before-pairing, `aggression`
- [ ] `cooperation`/kin-bonus between same-species replicators
- [x] Lineage-tree view (walking `LineageRegistry`'s parent map)
