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

## Second round (from a real launch log: Prism / Java 21 / Forge 36.2.42)

| # | File | Change |
|---|------|--------|
| 9 | `GraphicsAdapterProbe.java` | **Fixes the startup crash** (`Exception reading field 'cb' in class ...GraphicsAdapterProbe$DisplayDevice`). The Windows GPU probe used a JNA `Structure` subclass; JNA reflects over its fields and gets `IllegalAccessException` when the mod sits in its own module layer on Java 9+. It now reads `DISPLAY_DEVICEW` through a raw `Memory` buffer. Also, probing is wrapped in `catch (Throwable)`: the old `catch (LinkageError \| RuntimeException)` let `java.lang.Error` from JNA escape and abort the game. |
| 10 | `MixinTaintDetector.java` | `initialize()` is now non-fatal (it pokes Mixin internals; Forge 1.16.5 ships Mixin 0.8.4). `LinkageError` is caught in the static initialiser too. |
| 11 | `assets/minecraft/shaders/core/*` | Actually removed this time (item 7 above claimed it, but `clouds.*` were still present). |
| 12 | `embeddium-*-fixes.patch` | Deleted; they were already applied and would conflict if applied again (the `UNSUPPORTED_MIXINS` hunk would also skip the now-valid `ClientLevelMixin`). |
| 13 | `settings.gradle.kts` | Removed the dead NeoForge ModDevGradle PR #118 repository. |
| 14 | `ProjectVersioner.java` | No stack trace when `.git` is missing; prints a one-line notice instead. |

Still not verified by compiling or in-game. Known remaining risks: five injectors use `require = 0` (they fail silently),
`TransformationMixin` relies on SRG names, JOML/vanilla matrix type mix, MixinExtras 0.3.5 vs Mixin 0.8.4.
Recommended runtime: Java 8 (Forge 36.x is not tested on Java 21).
