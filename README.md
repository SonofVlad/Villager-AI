# Villager Lullaby

Server-side Fabric mod for the AsceticCraft Minecraft server. Reduce villager AI work in free-roaming villages and trading halls. Players can join with vanilla clients. Fabric API is optional.

## Downloads

Minecraft | Mod | Minimum Fabric Loader | Java
---|---|---|---
[26.4.1 JAR](https://github.com/SonofVlad/Villager-AI/releases/download/v2.1.0-mc26.4.1/Villager_Lullaby_2.1.0_MC26.4.1.jar) | 2.1.0 | 0.20.1 | 25
[26.3 JAR](https://github.com/SonofVlad/Villager-AI/releases/download/v2.1.0-mc26.3/Villager_Lullaby_2.1.0_MC26.3.jar) | 2.1.0 | 0.20.1 | 25
[26.2 JAR](https://github.com/SonofVlad/Villager-AI/releases/download/v2.1.0-mc26.2/Villager_Lullaby_2.1.0_MC26.2.jar) | 2.1.0 | 0.20.1 | 25
[26.1.2 JAR](https://github.com/SonofVlad/Villager-AI/releases/download/v2.1.0-mc26.1.2/Villager_Lullaby_2.1.0_MC26.1.2.jar) | 2.1.0 | 0.20.1 | 25
[1.21.11 JAR](https://github.com/SonofVlad/Villager-AI/releases/download/v1.1.3-mc1.21.11/Villager_Lullaby_Fabric_1.1.3_MC1.21.11.jar) | 1.1.3 | 0.18.4 | 21

## Install

Back up the world and stop the server. Put only the matching JAR in the server's `mods` folder. Start the server and run `/villagerlullaby status`. If migrating from an older datapack, use its uninstall function before removing it. The mod cannot undo saved changes made by datapacks.

## Villager behavior

- **Gold Block** under the center of the villager’s feet keeps vanilla AI at every distance. Use this for iron farms. Trading changes still apply.
- **Emerald Block** under any part of the footprint suspends AI until trading begins or the villager leaves. You can still push villagers. Protect them from zombies because they won't flee in stasis.
- **Free-roaming villagers** run AI every tick within 16 blocks, every 4 ticks out to 32, every 10 ticks out to roughly 48 and every 20 ticks farther away. Player checks are staggered. Trading, damage, fire, remembered threats and active raids restore full AI. Distant villagers may take longer to detect danger.
- **Trades** stay available. Existing sold-out offers need a normal restock first. Demand inflation is suppressed, while reputation adjustments remain. The price hook applies to shared merchant offers. Unlimited uses apply only to villagers.

## Administration

Gamemaster permission is required. Use `/villagerlullaby` with one of these subcommands.

Command | Purpose
---|---
`status` | Show version, features, ranges and config path
`stats` | Count loaded villagers by AI mode
`inspect` | Check the nearest villager within 32 blocks
`reload` | Apply config changes without restarting

Edit `config/villager-lullaby.properties`. Defaults are shown below. Distances use blocks and intervals use ticks.

```properties
emerald_stasis=true
free_range_throttling=true
infinite_villager_trades=true
disable_demand_inflation=true
full_speed_distance=16
medium_distance=32
far_distance=48
medium_ai_interval=4
far_ai_interval=10
dormant_ai_interval=20
player_check_interval=20
```

## Adaptive performance in 2.1

These features are available on the four 26.x builds. The legacy version retains fixed distance settings.

`/villagerlullaby performance` reports the server's rolling MSPT and the share of villager AI calls skipped in the last 200 ticks, followed by loaded counts. Skipped calls include Emerald stasis. They do not measure CPU savings.

`/villagerlullaby hotspots` lists up to ten loaded chunks ranked by villager count with dimension, chunk X/Z and AI breakdown. Both count reports scan only when requested.

`/villagerlullaby adaptive auto|normal|moderate|aggressive|maximum` selects a mode until reload or restart. Set `adaptive_mode` in the properties file for a persistent choice.

Mode | Default threshold | Within 16 | 16–32 | 32–48 | Beyond 48
---|---|---:|---:|---:|---:
Normal | Below 25 ms | 1 | 4 | 10 | 20
Moderate | 25 ms | 1 | 5 | 20 | 40
Aggressive | 35 ms | 1 | 10 | 20 | 50
Maximum | 45 ms | 1 | 20 | 40 | 100

Numbers are ticks between AI updates. Auto samples the server average every 20 ticks after the first 100 ticks. After switching, it waits 200 ticks before changing again. Recovery requires falling more than 2 ms below the threshold. Villagers pick up changes on their staggered player checks. The configured normal intervals are minimums for the other profiles.

```properties
adaptive_mode=auto
cooldown_ticks=200
moderate_mspt=25
aggressive_mspt=35
maximum_mspt=45
moderate_medium_interval=5
moderate_far_interval=20
moderate_dormant_interval=40
aggressive_medium_interval=10
aggressive_far_interval=20
aggressive_dormant_interval=50
maximum_medium_interval=20
maximum_far_interval=40
maximum_dormant_interval=100
wake_radius=12
wake_ticks=100
threat_check_ticks=10
```

Mobs on Minecraft's villager threat list check for villagers within 12 blocks every 10 AI ticks, staggered by entity ID. The alert restores full AI for 100 ticks after the last detection. It works through walls and leaves actual fleeing to vanilla sensors. Set `wake_radius=0` to disable these checks. A nearby zombie in an iron farm may keep free-range villagers awake. Gold and Emerald still take priority.

[2.1 benchmark results and methodology](BENCHMARKS.md)

## Historical performance

The original 1.21.11 free-range mod test with about 73 villagers recorded villager CPU time falling from 2.92 to 2.02 ms per tick (31%). A separate earlier **datapack** test with about 78 villagers on Emerald Blocks recorded 2.12 to 0.35 ms (83.5%). These are individual profiler samples of villager work. Total server performance and 26.x results may differ.

## Build and test

For 26.x use PowerShell 7.4+, JDK 25 and a fresh checkout. Run `./build.ps1 26.4.1` with any supported 26.x version. Find the JAR under `build/<version>/mods`. Shared code lives in `src` with a replacement command hook in `mc264`.

After reviewing and accepting the [Minecraft EULA](https://aka.ms/MinecraftEULA), set `$env:MC_EULA='true'` and run `./test.ps1 26.4.1`. Use a fresh build directory when upgrading from 2.0. The suite starts a local server three times and checks stasis, persistence, commands, movement, simulated trades and distance changes. The test probe runs only on the second launch. Live multiplayer and modpack compatibility require separate testing.

For 1.21.11 use `bash legacy/gradlew -p legacy build` with JDK 24. The legacy workflow checks compilation and packaging only.

[Changelog](CHANGELOG.md) · [MIT license](LICENSE) · [Report a problem](https://github.com/SonofVlad/Villager-AI/issues)
