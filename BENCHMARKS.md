# Villager Lullaby 2.1.0 server benchmarks

## 500 distant villagers on stone

Mean milliseconds per server tick. Lower is better.

Minecraft | 2.0.0 | 2.1.0 Auto | 2.1.0 forced Maximum | Reduction from 2.0 to Maximum
---|---:|---:|---:|---:
26.1.2 | 3.4032 | 3.6971 | 2.1891 | 35.7%
26.2 | 3.5351 | 3.5888 | 2.1465 | 39.3%
26.3 | 3.366 | 3.5306 | 2.1948 | 34.8%
26.4.1 | 3.5177 | 3.4661 | 2.2139 | 37.1%

[Full results for all 48 samples](bench/results.csv) include mean, median and p95. Each row measures 600 ticks after 400 warm-up ticks. Stages 0–2 use 100, 250 and 500 villagers in individual open-topped stone cells. Stage 3 replaces the floor with Emerald Blocks under the same 500 villagers.

These are whole-server tick durations measured inside tickServer during a tick sprint. Each version and profile used a separate seeded flat world, Java 25, Fabric Loader 0.20.1, a 2 GB heap and four JVM-visible processors. No players were online. The test forces nine chunks and uses Peaceful difficulty. The first Maximum run used the same host as the tail end of local regression testing during startup. The three profiles ran sequentially.

Auto stayed below the 25 MSPT threshold and used normal intervals. Forced Maximum updates distant AI every 100 ticks instead of every 20. This reduces responsiveness. The test does not show how often a production server would switch profiles. Small differences in one run per condition may be noise. No free-roaming pathfinding, active raids, large hostile populations, live player trades or third-party modpacks were benchmarked.

## Reproduce

Build all four versions following the README. Place the published 2.0.0 JARs in build/verify, retaining their original names. Review and accept the Minecraft EULA before setting MC_EULA=true. Run the following from the repository root with PowerShell 7.4 and JDK 25. Use a new round number for subsequent runs.

~~~powershell
./benchmark.ps1 maximum 3
./benchmark.ps1 auto 3
./benchmark.ps1 baseline 3
~~~

Each run writes a local console.log under build/<version>/bench-<profile>-<round>. VLRESULT lines contain stage, villager count, mean, median and p95 in milliseconds. The benchmark helper is loaded only in those isolated test worlds.
