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

## Third round (make it work on Forge 1.16.5)

| # | File | Change |
|---|------|--------|
| 15 | `OptionsScreenMixin.java` (deleted) -> `impl/VideoSettingsScreenReplacer.java` | The video settings screen was replaced by injecting into an `OptionsScreen` lambda via its SRG name (`func_213059_g`) with `require = 0`, so it failed silently. Replaced by a Forge `GuiOpenEvent` handler (no obfuscated names). Embeddium's own "vanilla settings" button still opens the vanilla screen. |
| 16 | `BufferSourceMixin.java` | Removed the `@ModifyVariable` on the lambda `func_228464_c_` / `lambda$endBatch$0` (`require = 0`). A normal `@Inject` at the head of `endBatch()` now flushes the pending batch, so the last batch is no longer lost when the lambda was not patched. Mixin is now `abstract` (shadows `endBatch(RenderType)`). |
| 17 | `MinecraftClientMixin.java` | Removed the `lambda$null$1` injector: it only called the core-shader scanner, which is disabled on 1.16.5 (no core shaders). |
| 18 | `TransformationMixin.java` | `@Unique(silent = true)`: if vanilla/Forge already has the method, the mixin copy is discarded instead of aborting the mixin. |
| 19 | `SodiumMixinPlugin.java` | Removed `CompatibilityLevel.JAVA_17` (does not exist in Mixin 0.8.4) and the Java 17 check. Logs how many mixin classes were registered, and an error if none were found. |
| 20 | `SodiumClientMod.java` | Registered `ExtensionPoint.DISPLAYTEST` (`FMLNetworkConstants.IGNORESERVERONLY`) so the client-only mod does not trigger server mod-list mismatches. |
| 21 | `IncompatibleModManager.java` | OptiFine (`optifine`) is now reported as incompatible. |
| 22 | `build.gradle.kts` | `loom.mixin.defaultRefmapName = "embeddium-refmap.json"` so the generated refmap matches `embeddium.mixins.json` (the project is named `embeddium-1.16.5`, which would otherwise produce `embeddium-1.16.5-refmap.json`). |
| 23 | `ProjectVersioner.java` | Without a `.git` directory the version is now `0.3.31+mc1.16.5` instead of `...-beta.9999`. |

Still NOT verified by compiling or launching (no Minecraft/Forge artifacts were available when these edits were made).

### How to run
* Build with Java 17: `./gradlew build` -> use `build/libs/embeddium-<version>.jar` (the remapped, Java 8 downgraded jar; not the `-dev-shadow` or `-sources` jars).
* Run the game with **Java 8** and Forge 1.16.5-36.2.x. `runClient` from Gradle uses the Java 17 toolchain and the non-downgraded classes, so it is not a supported way to test; install the built jar into a launcher instead.
* Check `latest.log` for `Registering N mixin classes for Embeddium`, and for Mixin/AccessTransformer warnings.
