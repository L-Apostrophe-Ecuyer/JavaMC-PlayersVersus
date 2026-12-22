# A smaller project: the plan, with Fabric API doing what the mod does by hand

Asked (2026-12-21): "plan an update that reduces the complexity and size of this project by at least 50% while
maintaining all features and having at least as good performance. You should be able to prove that it can't be reduced
further." Then: "Take a look at fabric API and see what you can use to simplify and improve even further."

Measured on `claude/warm-transitions-lemons` at `2e68e2d9`, against Fabric API `0.164.0+26.4` (the version in
`gradle.properties`). The base `26.4---Winter-Drop` has two newer commits (19 lines and three textures), merged first.

## The answer first

| Measure | Now | Stage 1 | Stage 2 | Ceiling with every feature and test kept |
|---|---|---|---|---|
| Text lines | 187,320 | ~142,500 (-24%) | **~91,600 (-51%)** | none fixed: depends on how data is written |
| Files | 4,064 | ~2,620 (-35%) | **~1,390 (-66%)** | |
| Mixins (each a hook into vanilla internals) | 200 | 172 | **~156 (-22%)** | |
| `@Overwrite`s (vanilla code copied in) | 34 | ≤5 | ≤5 | |
| Toolchains to build | Java + Python run by hand | Java + Python run by hand | **Java only** | |
| Text information (xz -9 of all text) | 898 KB | ~645 KB (-28%) | ~620 KB (-31%) | -36% |
| Repository bytes | 34.8 MB | ~21.6 MB (-38%) | ~21.2 MB (-39%) | -39% |
| Shipped jar | 20.8 MB | ~17.6 MB (-15%) | ~17.6 MB (-15%) | -31% |

Figures with `~` are estimates from measured parts. Stage 2's line count assumes Java data generation takes a third
of the lines of the pretty-printed JSON it produces; Task 8 measures that ratio on one registry before the rest is
ported.

- **Lines and files can be halved**, with Stage 2: Fabric's data generation writes the mod's JSON at build time from
  Java. That includes the recipe-unlock advancements derived from the recipes, the block loot, the models and
  blockstates, and the worldgen. Most of the mixins Fabric has events for become event handlers.
- **Information, the measure of what the code actually says, cannot be halved.** The features and their tests are
  64% of it. Production Java alone is 41%, and it is lean: 1.9% duplicated, 169 dead lines, mean function 8.3 lines.
  Data generation changes how the data is written more than what it says: only about a fifth of the mod's data
  information is vanilla's, measured by compressing it beside vanilla's (worldgen 22%, recipes 18%, loot 18%).
- **Bytes cannot be halved without loss.** The music the mod plays is 14.8 MB, 43% of the repository and 69% of the jar,
  in Ogg Vorbis, which no lossless tool shrinks. Data generation does not help here: Java is shorter than pretty-printed
  JSON in lines, not in bytes.

### Stage 1, measured

At `d176b41b` (2026-12-22), against the baseline `863725ae`, with `tools/size-report.py` and the jars:

| Measure | Baseline | Stage 1 estimate | Stage 1 measured |
|---|---|---|---|
| Text lines | 187,529 | ~142,500 | **144,296 (-23%)** |
| Files | 4,066 | ~2,620 | **2,487 (-39%)** |
| Mixins | 200 | 172 | **176** (13 accessors to 0) |
| Methods replacing vanilla's whole | 67: 33 `@Overwrite`s and 34 unmarked (same name and descriptor) | ≤5 | **31**, each marked with why; 0 unmarked |
| Functions over complexity 25 | 32 | | **3**, all in the worldgen benchmark |
| Text information | 907 KB | ~645 KB | **670 KB (-26%)** |
| Repository bytes | 34.8 MB | ~21.6 MB | **21.8 MB (-38%)** |
| Shipped jar | 20.8 MB | ~17.6 MB | **17.9 MB (-14%)** |

The overwrites stay above the estimate because the estimate took them all for copied vanilla. 11 of the marked ones
and 20 of the unmarked are the mod's own algorithms (the melee swing, warden anger, the enchanting offers, spawn
rules, leaf decay, ...): an injection there would hold the whole method all the same.

Parity, the whole stage at once:
- **The jar:** 3,965 entries to 3,627. Of the 3,618 in both, 3,173 are the same bytes, parsed JSON or decoded pixels.
  325 JSON files are written differently by data generation (`count: 1` left out, ids with their namespace). The
  server loads the same 6,686 recipes, advancements and loot tables from them, compared through their codecs, apart
  from a ruled change: 59 block loot tables draw from their own random sequence, as vanilla's do (the same odds).
  118 classes changed, which is the code that changed. 347 entries were removed (the unused folder, the unreferenced
  assets, the biome copies, dead classes, accessors, vanilla's own files). 9 classes and one model template were added.
- **Tests:** unit 392 to 390, game 202 to 205. The mangrove swamp's foliage test moved to the game tests, with the
  biome now changed in code; the recipe-category test went, since the generator now fails the build on a wrong
  category. Two game tests pin the Fabric hooks. The base's known failures are the only failures.
- **Worldgen:** the terrain hash is identical in every run.
- **The client:** the same atlas sizes. The same warnings, apart from five that say Minecraft's online services are
  unreachable from this machine.
- **Performance:** the machine changed between the baseline and now (the baseline's own runs got 15% slower), so
  the baseline commit and Stage 1 were benchmarked alternately, 6 runs each, on the same machine. Median worldgen
  time per status, baseline to Stage 1: noise biomes -0.1%, biomes +0.6%, terrain +0.5%, features +1.8%, full -1.5%,
  total +0.3%, all within the runs' own spread (about ±3%). The server's time to "Done": 4.12 s to 4.09 s. The game
  tests, alternately, twice each: 41.7 s and 41.7 s, then 41.8 s and 40.1 s with three more tests.

### Stage 2, measured

At `a887d5c93` (2026-12-22), against the same baseline:

| Measure | Baseline | Stage 1 | Stage 2 | Change | Ceiling |
|---|---|---|---|---|---|
| Text lines | 187,529 | 144,296 | **82,005** | **-56%** | none fixed |
| Files | 4,066 | 2,487 | **1,367** | **-66%** | |
| Mixins | 200 | 176 | **159** | -21% | |
| Methods replacing vanilla's whole | 67 | 31 | **28**, each marked with why | -58% | |
| Functions over complexity 25 | 32 | 3 | **3**, all in the worldgen benchmark | -91% | |
| JSON files committed in the resources | 2,500 | | **37**: configurations, languages, sounds and one-of-a-kind files | -99% | |
| Text information | 907 KB | 670 KB | **649 KB** | **-28%** | -36% |
| Repository bytes | 34.8 MB | 21.8 MB | **20.4 MB** | **-41%** | -39%, passed (below) |
| Shipped jar | 20.8 MB | 17.9 MB | **17.9 MB** | **-14%** | -31%: the music alone is the rest |

So the project is less than half its size in lines and files. It is not in information or bytes, and the proofs below say
why it can't be. `src/datagen` is 7,182 lines of Java that write the 2,244 JSON files no longer committed. The ceiling on
bytes assumed that Java takes as many as the JSON it writes; it takes fewer, so the repository went two points past it.
The music and the structures, 15.7 of its 20.4 MB, are what stays.

Parity, both stages at once:
- **The server** loads the same data. Every registry, recipe, advancement, loot table and tag was written out through the
  game's codecs, by the baseline's code and by this: 9,577 files are in both.
  - 59 block loot tables differ only in the random sequence they draw from (above).
  - 28 say the same thing in other words: empty modifier lists left out, an empty processor list written in place, six of
    vanilla's biomes without the values the overworld gives them anyway, the last digit of four noises' amplitudes
    (read as floats, they are equal), and one patch naming the twin of a feature that was there twice.
  - 14 features and placements that nothing placed are gone.
  - Each mob's default attributes are the same, but for a `tempt_range` on polar bears that nothing reads.
- **Worldgen:** 625 chunks of the same seed, generated by the baseline's code and by this: the reports (terrain hash, water,
  caves, biomes) are the same line for line.
- **The client:** the same block and item models once resolved; mobs drawn with the same poses, tilts and opacities; the
  same 5,006 lines of HUD drawing (the crosshair at every charge, hearts, hunger); the same answers to the wheel.
- **Tests:** unit 392 to 389 (three now checked by the generator or a game test), game 202 to 214 (12 pin the
  hooks that moved). The base's known failures are the only ones.
- **Performance:** six runs each, alternately, on one machine. Medians, baseline to now: noise biomes +2.4%, biomes +1.6%,
  terrain +1.7%, features +0.3%, full -1.9%, total +0.3%. None is significant (Mann-Whitney U at most 27 of 36, where 31
  would be). The server's time to "Done": 3.17 s both. Noting what a mob is drawn by, now with Fabric's render state
  data, takes 1.35 to 1.39 microseconds a mob (+2.5%).

## Why not further: the proofs

Each proof is given two measured facts: the files named are used by a feature, and they are kept losslessly.

- **Shipped jar.** The used music is 14.4 MB of the 20.8 MB jar, so at most 31% can go.
- **Repository bytes.** That music, the used textures at their losslessly optimised size (258 KB), the structures
  (915 KB regzipped) and the source text the features need (5.3 MB) come to 21.2 MB, 61%. So at most 39% can go.
- **Information.** The features' code, their tests and one copy of each data and asset file the game reads come to
  577 KB of 898 KB (64%). Past 36%, either the Java gets written in half its information or the tests go. The first is
  measured to be unlikely (above). The second removes the checks on every feature.
- **Lines** have no hard floor: they depend on how data is written, and data generation already halves them. Their
  floor is the information.

On "prove that it can't be reduced further": that can't be proven for any real program. The shortest program with a
given behaviour is not computable (its Kolmogorov complexity), and "all features" has no formal definition. What is
proven here: the ceilings above, and, after the plan, a fixed point. None of the reductions listed in the last section
applies any more, and CI fails if one ever does.

## What Fabric API replaces

The mod uses a small part of Fabric API: networking, lifecycle, rendering hooks, game tests. These modules of the
version it already depends on do by event or registry what the mod now does by mixin or by hand:

| Fabric API | Replaces | Now | After |
|---|---|---|---|
| Data generation (`FabricRecipeProvider`, `FabricBlockLootSubProvider`, `FabricModelProvider`, `FabricTagsProvider`, `FabricDynamicRegistryProvider`, `FabricLanguageProvider`) | Hand-written and Python-generated JSON | 2,335 files, 89,108 lines of JSON; 10 Python generators (~1,600 lines) | ~20,100 lines of Java; no committed generated JSON |
| `ClientHotbarScrollEvents.ALLOW` | `MouseHandlerPeekMixin` (the peek takes the wheel) | 20 lines | ~5 |
| `ItemClickBehaviorCallback` | `ItemShulkerClicksMixin` (both of `Item`'s click overrides, one event) | 29 | ~10 |
| `ItemTooltipCallback` | `ItemStackShulkerTooltipMixin` (a box's text lines) | 28 | ~8 |
| `ScreenEvents.AFTER_INIT`, `Screens.getButtons`, `ScreenMouseEvents` | The four inventory screens' sort and dump buttons (chest, shulker box, survival, creative) and their accessor | 315 | ~110 |
| `ServerPlayerEvents.ALLOW_DEATH`, `ServerLivingEntityEvents.AFTER_DAMAGE` | `ServerPlayerBlightedDeathMixin`, `MobBlightAttackMixin`, `FelledTreeDamageMixin` | 67 | ~30 |
| `LandPathTypeRegistry` | `LandPathfindingMixin` (mobs avoid the mod's mud) | 26 | 3 |
| The mod's own access widener (5 lines today) | 13 accessor and invoker mixins | 203 | ~13 |
| `BiomeModifications` (in 26.4: features, climate, environment attributes, spawns) | 8 copies of vanilla biomes (dark forest, deep dark, desert, the swamps, savannas, mushroom fields) | 1,453 | ~100 |
| `ItemEvents.USE`/`USE_ON`, `EntityElytraEvents`, `EntitySleepEvents`, `ServerMobEffectEvents`, `FabricDefaultAttributeRegistry`, `HudElementRegistry.replaceElement` | Likely, each to be checked against its event: throwables, potions, flint and steel, fireworks, gliding, sleep, the blight's effect rules, attribute overrides, the hearts, food bar and crosshair | 16 mixins, 847 | ~550 |
| `BlockEvents.USE_WITHOUT_ITEM` (server) | The peek's client-side use hook and its take payload: the server takes when a selection is set | 23 + 30 | ~25 |

Beyond lines, each mixin replaced removes one coupling to vanilla internals that breaks or silently changes on a version
bump. Fabric maintains the events across versions, and they compose with other mods where `@Overwrite`s and `@Redirect`s
conflict. The mod's startup also transforms fewer classes.

What has no Fabric API, and stays a mixin: mob AI (melee wind-ups, spiders, warden, enderman, dragon phases, raids),
block behaviour (crops, leaves, ladders, dripstone, torches), worldgen internals (aquifers, tree features, dungeons),
combat and blocking, food and regeneration, the anvil and enchanting table, item decay, villagers' gossip and restocking,
and the client's models and animations.

## The reductions

**Stage 1: certain and mechanical.**

| Lever | What goes | Files | Lines | Bytes | Information |
|---|---|---|---|---|---|
| A | Regional language files, written at build time from en_us and fr_fr | 12 | 5,978 | 369 KB | ~0 |
| C | `assets/unused` (the mod's own "unused" folder) | 133 | 1,494 | 130 KB | 1 KB |
| D | Other unreferenced assets, 128 candidates checked one by one | ≤128 | ≤615 | ≤2.5 MB | ~0 |
| E | `tools/port-26.3` (the finished 26.3 port's toolkit) | 18 | 4,834 | 256 KB | 45 KB |
| F | `docs/` (34 process files) to one `ARCHITECTURE.md` | 34 → 1 | 5,810 → ~400 | 540 KB | 131 → ~10 KB |
| G | CI's hand-kept class lists (derived from the sources in CI), the finished mappings migration | 3 | 1,376 | 76 KB | 5 KB |
| H | The `.claude` skill (it describes 1.21.10 with Yarn) to a short current one | 14 → 2 | 2,484 → ~250 | 221 KB | 65 → ~8 KB |
| I | The two root screenshots, not linked from the README, to the releases page | 2 | | 7.4 MB | |
| J | A tracked `logs/latest.log`, the notes file in `src/main/java`, the Blockbench Java export | 3 | 156 | 11 KB | |
| K | Dead Java: one class nothing references, four mixins never registered | 5 | 169 | 6 KB | |
| L | 34 `@Overwrite`s (699 lines of copied vanilla) to targeted injections or events | | ~-350 | | |
| M | The 90 code clones (850 lines) merged | | ~-400 | | |
| N | The 81 functions over complexity 15 split (the worst, in inventory sorting: 87, 87, 85) | | ~0 | | |
| O | Every used PNG losslessly optimised (`oxipng -o max`): 1,728 KB to 258 KB, measured | | | -1.4 MB | |
| P1 | Data generation for the formulaic data (below) | 1,072 | 22,072 → ~2,000 | ~0.5 MB | ~-5 KB |
| Q1 | The direct Fabric replacements in the table above, and the access widener | 24 mixins | 676 → ~210 | | |
| R | The 8 vanilla biome copies to `BiomeModifications` | 8 | 1,453 → ~100 | | |

P1 covers:
- the 431 recipes, written by `FabricRecipeProvider`. The 128 recipe-unlock advancements (5,967 lines) are then
  derived from them, as vanilla's own are. 87 of the mod's 90 vanilla advancement overrides exist only because a
  recipe's ingredients changed.
- the 86 block loot tables (52 plain "drop itself");
- the 420 models that only fill a template's textures, the 99 blockstates and the 142 item definitions, from
  `FabricModelProvider`'s family and template calls.

**Stage 2: the rest of the data in Java, and the remaining events.**

| Lever | What goes | Files | Lines |
|---|---|---|---|
| B | The 10 Python data generators become data-generation providers; their 322 output files leave `src`; Python leaves the build | 322 + 10 tools | 16,848 + ~1,600 Python → ~1,400 Java |
| P2 | The remaining hand-made JSON, generated: loot tables (111 files), template pools (53), features (137), biomes (25), placed features (121), density functions (30), material rules, processor lists, enchantments, tags, the remaining models | 941 | 50,188 → ~16,700 |
| Q2 | The likely Fabric replacements, each kept only where its event covers the same behaviour | 16 mixins | 847 → ~550 |

Data generation in Java reuses vanilla's own builders where the mod's data is vanilla's: `BiomeDefaultFeatures`,
`PlacementUtils`, `VegetationPlacements`, `SurfaceRules`, `LootTable.lootTable()`. It is type-checked: a wrong id is a
compile error, not a broken world at load time. The Python generators' work (blending biomes, writing tree blocks'
models and loot, the cypress, the terrain's offset) gets real registry objects to work with instead of re-reading
vanilla's JSON.

## Proof of parity, and performance

- **The jar.** Task 0 records every jar entry's SHA-256. After each lever, the jar is compared:
  - A, B, P1, P2 and R must produce the same resources. Files are compared as parsed JSON, since key order may change.
  - Only D's deletions and O's re-encoded PNGs may differ, and each PNG is compared decoded, pixel for pixel.
- **Tests.** The unit and game tests (now 392 and 202) pass after each lever, the base's three known failures aside
  (two blight tests and the enderman shulker carrier).
- **Performance.** Benchmarks before and after, each median within 3% or better:
  - `./gradlew runWorldgenSmoke -Dpv.worldgen.bench=12`, per-status chunk timings, 3 runs;
  - the game tests' wall time;
  - the dedicated server's time to "Done";
  - the client's resource reload time and atlas sizes, from the log.
- **Why performance can only stay level or improve:**
  - generated data is the same data;
  - removed assets were never loaded, and a smaller atlas uploads faster;
  - Fabric's events are already in the game (Fabric API's own mixins), so handlers add no class transformation, and each
    mixin removed is one fewer at startup;
  - L, M, N and Q change code that runs, and are measured.

## Tasks

**Stage 1**

- **Task 0, the baseline.** Merge the base's two commits. Add `tools/size-report.py` (lines, files, information,
  clones, complexity, mixins, unreferenced files). Record the jar's entries with their SHA-256, and the benchmarks.
- **Task 1, data generation set up.** Loom's `fabricApi.configureDataGeneration` writes into `build/generated`, run
  by `processResources`, never committed. A test compares the generated tree with the committed files as parsed JSON.
- **Task 2: P1 and A,** one kind at a time (recipes and their advancements, block loot, models and blockstates, the
  language copies). After each: the parity test, then the committed copies deleted.
- **Task 3: C, then D,** candidate by candidate: the client loads with no missing-model or missing-texture warning,
  and the gallery's screenshots match. Then O.
- **Task 4: Q1 and R,** handler by handler: the game tests after each.
- **Task 5: E, F, G, H, I, J, K.** CI green.
- **Task 6: L, M, N,** one class at a time: the game tests, then the benchmarks.
- **Task 7, the certificate** (below), in CI. Then the parity and performance check.

**Stage 2**

- **Task 8, the ratio.** Port the placed features (121 files) to Java and measure lines against their JSON. If it is
  worse than 1:2, report before going on: Stage 2's line target depends on it.
  *Measured:* the 109 placed features written by hand (the other 43 are the Python tools', for Task 10) became
  `VersusPlacedFeatures`: 4,324 lines of JSON to 441 of Java, **1:9.8** (bytes 1:2.3). Information goes the other way:
  3.3 KB to 5.0 KB compressed, since the JSON repeats itself and the Java names its builders. The server's decoded
  world registries are the same, 9,594 files.
- **Task 9: P2,** registry by registry: the parity test each time.
- **Task 10: B.** Port the 10 Python generators into providers; parity with their outputs; Python leaves the build
  and CI.
- **Task 11: Q2,** each likely replacement checked against its event's exact point in vanilla's code. Kept only where
  it is the same behaviour: game tests and benchmarks.
- **Task 12.** The certificate again, the parity and performance check, and `ARCHITECTURE.md` brought up to date.

## The certificate: a fixed point CI keeps

After Task 12, none of these applies, and CI fails if one ever does:

- no file that nothing refers to (a reference index, with an allow-list for ids built at run time);
- no two files with the same parsed contents, and no mod file equal to vanilla's at the same path;
- no committed JSON the data generator writes, and no regional language file in the sources;
- no class nothing references, and no mixin left out of the configurations;
- no accessor or invoker mixin (the access widener does it);
- no mixin on a hook in the list of Fabric events above (a table of target method and the event that replaces it,
  updated with each Fabric version);
- no `@Overwrite` without a comment saying why neither an injection nor an event can do it;
- no clone of 70 tokens or more (jscpd);
- no function over complexity 25 outside the worldgen benchmark;
- no PNG that `oxipng -o max` makes smaller.

"Can't be reduced further" then means: no operation on this list applies. That is checkable and re-checked on every
commit.

## A note on the music

Of the jar's 20.8 MB, 16.7 MB is music. Most of it is third-party commercial tracks: C418 album tracks (*Flakes*, *Dog*,
*Chris*, *Ki*, *Battle Mode*), Kevin Penkin, Johan Johnson, and a YouTube channel's piece. Worth checking their licences
before the mod is published. If any must go, the bytes and the jar shrink past half on their own.
