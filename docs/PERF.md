# Dust / reactor performance baseline

Issue [#24](https://github.com/zack-zzq/Create-Originium-Industry/issues/24). Design-draft budget: about **100 related machines** should add **&lt; 2 ms/tick** of server overhead.

Re-run the GameTests or record a real factory with F3+L or Spark before attributing a timing change to a regression.

Audio, Ponder, and particles are out of scope here.

## Stated load

One Overworld player plus a compact factory:

| Piece | Count / shape | When it runs (defaults) |
|---|---|---|
| Dust active set | `initChunkRadius` 8 → 17×17 = **289** logical chunks | every `diffusionInterval` **20** ticks |
| Emitting machines | **100** recently written chunks in a **10×10** grid inside that radius, checkerboard 4000 / 800 dust | seed, then the same diffusion tick |
| Kinetic filters | **100** SavedData absorbs (`filterAbsorptionRate` each) + one live `absorbAmbient` | every `filterAbsorptionInterval` **20** ticks |
| Power cores | **100** `tickReactor` steps on a fueled, tank-mounted core with a charged cooler | **every tick** |
| Client dust sync | one dirty-set / window flush | every `dustSyncInterval` **20** ticks |

`PerfLoad` (`core/perf/PerfLoad.java`) and `/coi_debug perf seed` build the 10×10 grid. GameTests use the GameTest structure chunk as the center so the grid sits inside the player radius.

**Aligned extra** (worst tick) = dust cycle + 100 reactor steps + 100 filter writes + sync flush, all on the same tick. That is the number compared to 2 ms.

**Amortized extra** ≈ reactors + (dust + filters + sync) / 20, because only the power core ticks every tick at default intervals.

Caveats:

- The aligned benchmark times **COI extra** (SavedData diffusion/decay, reactor simulation, filter writes and the sync planner). The [separate network test](#independent-drive-networks) checks rotation on physical rigs. Use Spark or F3+L for whole-factory timings.
- 100 reactor steps run on **one** placed core (one group of two Fluid Tanks, one cooler and cross-shaft, 100 calls to `tickReactor`). That matches the CPU of the stability/fluid/fuel loop; it under-counts 100 distinct block-entity entries in the world's ticker.
- Filter GameTests write 100 chunks through `OriginiumDustManager` and only call `absorbAmbient` once, so they do not spawn 100 byproduct item entities.

## Independent drive networks

`ReactorNetworkGameTests` lets the server tick four independent reactors in a normal build. Each assembly has two tanks, a cooler, a mounted core, an external shaft and two meshing cogwheels. The test checks actual speeds, opposing gear rotation, network membership and stress capacity. It reverses alternate drives, removes one cooler, then restores cooling with blue ice. A stopped shaft must still leave a hot charge while unaffected drives keep turning.

With `COI_PERF_PROFILE=true`, the same test builds 100 assemblies in four layers and interrupts ten of them. The `loaded_cores` line reports the median and 95th percentile of total time spent in the 100 cores' simulation steps per world tick. It samples 201 consecutive ticks after warm-up and before reversal. Test-only timers wrap each fixture's simulation step so unrelated structures do not affect the samples. Each sampled tick must account for all 100 cores. The test makes no timing assertion.

This measurement excludes other tickers, such as the tanks, cooling chambers, gears and shafts. It also excludes rendering and player traffic. Keep it separate from `aligned_extra`, which already includes 100 simulated core steps.

## How to measure

### 1. GameTest timing (CI / this repo)

```bash
./gradlew runGameTestServer
```

Look for log lines:

```
[COI perf] dust_cycle ...
[COI perf] reactor_x100 ...
[COI perf] filter_x100 ...
[COI perf] aligned_extra ... under_2ms=...
```

Tests live in `PerfBaselineGameTests` (batch `perf`). The timing guard requires each median to stay below **50 ms** (`PerfProbe.CI_GUARD_NANOS`). Shared CI VMs are too noisy to fail the build at 2 ms.

To refresh the comparison, use the extended profile below and report the active-set size.

### 2. In-game sampler (`/coi_debug perf`)

Requires OP 2 and `debug.enableDebugCommands` (default on).

| Command | What it does |
|---|---|
| `/coi_debug perf` | Prints last dust-cycle cost, active-set size, this-tick reactor/filter sums, last sync flush, aligned extra |
| `/coi_debug perf seed` | Writes the 10×10 dusty grid around the player (same as GameTests) |
| `/coi_debug perf run` | Forces one `Oridust.runActiveSetCycle` + client sync flush, then prints |
| `/coi_debug perf clear` | Clears that seeded grid |

Lightweight hooks (`PerfProbe`) wrap the existing tick paths. They are always-on `System.nanoTime()` around work that already ran; they are not a profiler.

Suggested in-game sequence:

1. Stand in the factory (or `/coi_debug perf seed` for a synthetic 100-machine dust field).
2. `/coi_debug perf run` a few times after the JIT warms (walk around, wait ~10 s).
3. Compare **aligned extra** to 2 ms. If intervals are aligned on that tick, this is the spike; otherwise use F3+L / Spark for a 20-tick average.

### 3. F3+L (vanilla pie chart)

1. Open a world with the stated load (real factory or `perf seed` + at least one running power core).
2. Press **F3+L**, wait for the pie, then **F3+L** again if needed so it writes `debug-report-*.txt` / shows the overlay (version-dependent).
3. On 1.21 the pie is **server tick** vs **specified** vs **unspecified**. Drill into:
   - `tick` → `levels` → `blockEntities` (power cores, filters, sieves, meters)
   - `tick` → `entities` / `blockEntities` if byproduct items piled up
   - NeoForge `LevelTickEvent` work (dust diffusion, exposure, dust sync)
4. Record **MSPT** from F3 (`ms ticks`) over ~20 s. Extra vs an empty superflat next to spawn is the COI delta.

F3+L includes Create kinetics, lighting, and other mods. Subtract an empty-world baseline captured the same way.

### 4. Spark

Use the [Spark](https://spark.lucko.me/) standalone or the Spark mod (not bundled here).

Server sampler (~30 s) with the stated load running:

```
/spark profiler --timeout 30
```

Or the standalone JAR against a dedicated server. Search the output for:

- `DustDiffusionEngine` (`core.oridust.internal`)
- `DustCacheManager.snapshotActive`
- `DustSyncTracker`
- `PowerCoreBlockEntity.tickReactor`
- `DustFilterBlockEntity`
- `OriginiumDustManager`

Export the spark viewer link or a screenshot into the PR that changes this baseline.

## Measured comparison

On 26 Dec 2026 the same Linux worker with a four-CPU quota ran six dedicated test servers in alternating order with Temurin 21.0.13, NeoForge 21.1.147 and Create 6.0.4-53. Each side used the same 100-machine fixture and test suite. Both used the corrected checkerboard. The earlier even-width grid alternated only by column. The baseline used the production code at `4746164`. The other runs used the new diffusion and reactor steps. A later integer overflow guard and the added correctness tests were checked separately.

Run the longer local profile with the following command on a full JDK.

```sh
COI_PERF_PROFILE=true ./gradlew runGameTestServer
```

Each process runs 60 warm-ups and 101 timed samples per lane in this mode. The default CI run uses 3 and 5. When the JVM supports it, `allocated_bytes` measures bytes allocated on the server thread during the timed section. It excludes reseeding, log formatting and setup. It includes the test harness inside the timed section. The allocation sampler and GameTests stay outside the distributed jar. The existing lightweight `PerfProbe` counters serve the in-game debug command.

The table shows the median of three process medians per side. There were 182–192 active logical chunks, accounting for the grid, its one-chunk border and other active test chunks. The server had no player expanding the window.

| Work per sample | Before | After | Bytes before | Bytes after |
|---|---:|---:|---:|---:|
| Dust diffusion and decay | 0.176 ms | 0.043 ms | 81,696 | 13,048 |
| 100 reactor steps | 0.239 ms | 0.149 ms | 59,640 | 38,008 |
| 100 filter writes and 1 live absorb | 0.034 ms | 0.028 ms | 8,560 | 11,864 |
| **All four tasks aligned** | **0.722 ms** | **0.443 ms** | **185,528** | **65,584** |

The three aligned medians were 0.688, 0.722 and 1.067 ms before and 0.780, 0.441 and 0.443 ms after. The ranges overlap. The filter-only allocation count increased in this sample, which also constructs a list of 100 chunk positions on each pass. The default short run is noisier. In three short runs per side, the median aligned time went from 1.241 to 0.902 ms and the dust-only median went from 0.246 to 0.363 ms. Use the long profile for comparisons and the 50 ms CI guard to catch major regressions.

### What changed

- A single packed-key snapshot holds active chunks, including clean destinations. Transfers use start-of-cycle pressure. Each changed chunk is saved and marked for sync once, after the transfer cap and natural decay. A transfer of zero delivers zero.
- The original core checked all six faces once per step. The tank-mounted core now checks the controller, the loaded tank footprint and the independent shaft each step. The table above predates the tank and cooler redesign.
- Create's `notifyUpdate()` already calls `setChanged()`, which updates comparators. An unchanged idle core skips both calls. A running core persists each fuel tick and sends updates every ten ticks and on transitions.

For larger factories, profile the actual Create networks, filter byproduct entities, and the larger `AGGRESSIVE` player radius with Spark before changing simulation intervals.

## Manual checklist (non-CI)

- [ ] Superflat Overworld, cheats on, `debug.enableDebugCommands=true`
- [ ] `/coi_debug perf seed` then `/coi_debug perf run` — note aligned extra
- [ ] Place one fueled power core (two Fluid Tanks, charged cooler underneath, coolant and a transverse shaft) and repeat `perf`
- [ ] Optional: 10–20 real mill/mixer/filter machines, F3 MSPT vs empty
- [ ] Optional: Spark 30 s sampler, search the class names above
- [ ] `/coi_debug perf clear` when done

## Code map

| Piece | Where |
|---|---|
| Budget constants | `core/perf/PerfProbe.java` |
| 10×10 seed | `core/perf/PerfLoad.java` |
| Dust cycle hook | `Oridust.runActiveSetCycle` → `DustDiffusionEngine` |
| Reactor hook | `PowerCoreBlockEntity.tickReactor` |
| Filter hook | `DustFilterBlockEntity.absorbAmbient` |
| Sync hook | `Oridust.flushClientSync` → `DustSyncTracker.flush` |
| Aligned and per-step benchmarks | `gametest/PerfBaselineGameTests.java` |
| Independent shafts and meshed gears | `gametest/ReactorNetworkGameTests.java` |
| Debug command | `/coi_debug perf` |
