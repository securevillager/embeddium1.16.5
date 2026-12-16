# Fixes applied after code review

| # | File | Change |
|---|------|--------|
| 1 | `SodiumMixinPlugin.java` | Plugin only scanned `mixin/core` and `mixin/modcompat`; now also scans `features` and `workarounds` (51 mixin classes were never applied). |
| 2 | `META-INF/accesstransformer.cfg` | Removed identifiers that do not exist in 1.16.5 (`f_*`/`m_*` IDs, `PalettedContainer$Data`, `FogData`, `FrameInfo`, ...); converted `ModelPart$Vertex/Polygon` and `Biome$ClimateSettings` to their 1.16.5 (MCP) class names. |
| 3 | `build.gradle.kts` | `downgradeJar` now consumes `shadowJar` (so relocated JOML/MixinExtras + `compat` classes are in the final jar); `publishMods` publishes the remapped jar; removed `neoforge` loader and the non-existent `legacy` source set. |
| 4 | `mods.toml` | Added `minecraft` / `forge` dependency declarations; removed the 1.20-era Oculus version range. |
| 5 | `pack.mcmeta` | `pack_format` 15 -> 6 (1.16.5). |
| 6 | `MinecraftClientMixin.java` | `lambda$null$1` injector got `require = 0` so a shifted lambda name no longer crashes the game. |
| 7 | `assets/minecraft/shaders/core/*` | Removed (core shaders do not exist in 1.16.5; the files were dead). |
| 8 | `build-release.yml`, `gradle.properties`, `README.md` | Release asset path (`LICENSE` -> `COPYING*`), stray indentation, port notice. |

Not verified by compiling (build tooling was unavailable). Run `./gradlew build` and check the log for
"Loaded N mixins"-style output and Access Transformer warnings.
