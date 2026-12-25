# Benchmarks: before and after the state rewrite

Medians of 3 runs, 2026-12-25. Windows 11, AMD Ryzen 5 5600X, JDK 21, `-Xms512m -Xmx512m`.

- **Before**: old state handling on the new toolchain, with only the blank canvas fix.
- **After**: single `SimulatorViewModel` / `StateFlow`, immutable position, nothing started from drawing.
- The window is rendered off screen; commands go to the view models. One command is one move.
  The old app ran the key handler on press and on release, so real old usage was worse than measured.

## Manual driving, 200 commands

| Metric | Before | After |
|---|---|---|
| Live coroutines: after setup / after 200 commands | 72 / 1072 | 72 / 70 |
| Allocated MB per command: commands 1-50 / 151-200 | 0.216 / 0.530 | 0.155 / 0.138 |
| Latency median ms: commands 1-50 / 151-200 | 9.2 / 7.3 | 8.5 / 5.9 |
| Latency p95 ms: commands 151-200 | 9.5 | 7.5 |
| CPU ms per command: commands 151-200 (noisy) | 12.5 | 5.6 |
| Lidar scans per command | 2 | 1 |
| Frames per command | 2 | 1 |
| Wall queries per command | 2.6 | 2.6 |
| Displayed-ray builds per command | 1 | **2 (worse)** |
| Heap after 200 commands, MB | 15.4 | 13.4 |

## Autopilot, third location to (-15, 0)

| Metric | Before | After |
|---|---|---|
| Lidar scans | 642 | 321 |
| Frames | 643 | 322 |
| Allocated MB | 81 | 44 |
| CPU ms | 5200 | 3840 |
| Live coroutines at the end | 1358 | 70 |
| Wall queries | 822 | 824 |
| Path searches | 6 | 6 |
| Time, s (dominated by the 100 ms step delay) | 33.3 | 33.2 |

## Algorithms alone (not changed yet)

| Metric | Before | After |
|---|---|---|
| Lidar scan, µs / KB | 5.6 / 11.2 | 5.6 / 11.6 |
| A* around a wall, ms / KB | 19.6 / 783 | 20.6 / 765 |
| A* unreachable goal, ms / KB | 907 / 3784 | 906 / 3774 |

## Idle, 5 s

No scans and no frames before or after.

## Run again

```bash
JAVA_HOME=<jdk 21> benchmarks/run.sh <label>
```

Results go to `benchmarks/raw/`. Only `presenter/src/jvmTest/kotlin/benchmark/Driver.kt` depends on the view models.
