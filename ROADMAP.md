# Roadmap

What's done vs. still a stub. Check the box in the same PR that finishes
it. Each item maps 1:1 to an issue in the **Issues** tab.

## 1. Build & framework migration

- [x] #1 Set up Maven project layout and `pom.xml`
- [x] #2 Move frozen framework files into the Maven layout
- [ ] #3 Add CI build workflow (file exists, unverified on a real PR)
- [ ] #4 Get the console smoke test building and running

## 2. Simulation core

- [ ] #5 Implement the `Replicator` entity
- [ ] #6 Implement `Station` interface support in `AbstractStation`
- [ ] #7 Implement `SpawnStation`
- [ ] #8 Implement `MutationStation`'s per-stat mutation roll
- [ ] #9 Implement `LineageRegistry` singleton
- [ ] #10 Implement `ArenaStation`'s camouflage-filtered pairing
- [ ] #11 Implement `ArenaStation`'s damage/evasion/death resolution
- [ ] #12 Implement `ArenaStation`'s offspring creation and routing
- [ ] #13 Implement `RecoveryStation`
- [ ] #14 Implement the passive death timer
- [ ] #15 Implement `SimulationConfig` singleton
- [ ] #16 Implement `MyEngine`'s constructor and `initialize()`
- [ ] #17 Implement `MyEngine`'s `runEvent()` and `tryCEvents()`
- [ ] #18 Implement the carrying-capacity throttle
- [ ] #19 Write headless unit tests for the simulation core

## 3. JavaFX visualization

- [ ] #20 Define the `SimulationSnapshot` data shape
- [ ] #21 Implement `PopulationChartView`
- [ ] #22 Implement `VoidView`
- [ ] #23 Implement `SimulatorApp` layout and wiring

## 4. JavaFX controls & config

- [ ] #24 Implement `ControlPanel` (includes a live speed slider and a
      Step button, not just Start/Pause/Resume/Stop)
- [ ] #25 Implement `SimulationController`'s background thread loop
      (includes live-speed reading and single-event `step()`)
- [ ] #26 Wire `ControlPanel` → `SimulationController` → `MyEngine`

## 5. Persistence

- [ ] #27 Define `SimulationRepository` interface and data classes (`simu.data`)
- [ ] #28 Wire persistence into `SimulationController` and `SimulatorApp`
- [ ] #29 Implement `SqliteSimulationRepository`

## Backlog / stretch (not required for a working v1, no issue drafted yet)

- [ ] `scavengeRate` (loser's resources converted to bonus offspring)
- [ ] `senseRate`/evasion-before-pairing, `aggression`
- [ ] `cooperation`/kin-bonus between same-species replicators
- [ ] Lineage-tree view (walking `LineageRegistry`'s parent map)