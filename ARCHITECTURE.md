# Players Versus: how it is built

What the mod does is in the README. This is how it is put together, how to build and test it, and how to port it.

## Building, running, testing

Minecraft 26.4 (snapshot 4), Mojang's names, Fabric Loader 0.20, Fabric API 0.164, Java 25:

    export JAVA_HOME=/usr/lib/jvm/java-25-openjdk-amd64

| Command | What it does |
|---|---|
| `./gradlew build` | Compiles, runs the unit tests, builds `build/libs/*.jar` |
| `./gradlew test` | Unit tests (`src/test`, JUnit 5) |
| `./gradlew runGameTest -Ppv.acceptEula=true` | Game tests (`src/gametest`) on a test server; report in `build/run/gameTest/report.xml`. One class: add `JAVA_TOOL_OPTIONS=-Dfabric-api.gametest.filter=*:name*` |
| `./gradlew runWorldgenSmoke -Ppv.acceptEula=true` | Headless worldgen benchmark: generates `-Ppv.benchRadius` (12) chunks around `-Ppv.benchCenter`, writes timings and maps to `run/worldgen-smoke/pvwg/`. `-Ppv.census=<biomes>` counts what those biomes are made of instead |
| `tools/gallery.sh @<absolute path to shots file> <out dir>` | The real client under a virtual display, screenshots of what the shots ask for (see `WorldgenGallery` for the shot kinds; `tools/gallery-*.txt` are ready-made) |
| `tools/rock-preview.sh` | Renders a rock formation to a PNG without the game |
| `python3 tools/certificate.py [check ...]` | After a build: fails if a reduction applies again (a file nothing names, a duplicate, an override equal to vanilla's, a regional language file or generated JSON in the sources, an unused class, an unlisted mixin, an accessor mixin, a mixin on a Fabric event's hook, an unexplained or implicit `@Overwrite`, a clone, a function over complexity 25, an unoptimised PNG). What stays is in `tools/certificate-allow.txt`, each with why. Needs `pip install lizard pyoxipng` and Node for jscpd; CI runs it after the build |
| `python3 tools/size-report.py` | Files, lines, information, mixins and complexity, by kind |

Unit tests start the game's registries through `TestGame.start()` but cannot make item stacks (components are bound
only when data loads): anything needing an `ItemStack` is a game test. A new game test class is listed in
`src/gametest/resources/fabric.mod.json`. Known failures on the base: `BlightTest.theShakeBeginsBeforeItsFullAndPeaksWhenItIs`,
`EndermanShulkerCarrierTest.twoToFourInAHundredCarryAShulker`, and the game test
`a_fully_blighted_player_is_blighted_to_death_and_rises`.

## Layout

- `src/main` runs on both sides; `src/client` only on the client; `src/test` and `src/gametest` are tests;
  `src/datagen` writes data at build time (below).
- Entry points: `VersusMod` (common: registries, payloads, events) and `VersusModClient` (renderers, HUD, client
  events). `VersusModServer` is not registered as an entry point (see "Loose ends").
- `frootloops.versus.mod.*` holds the mod's own code, `frootloops.versus.mixin.*` its mixins, both under the same
  taxonomy: `players`, `enchantments`, `environment/{blocks,worldgen,sleeping,archeology}`,
  `items_and_effects/{blight,brewing,containers,equipment,fruit,inventory,recipes,throwing}`,
  `mobs/{hostile/{end,nether,overworld,illager},passive,melee}`.
- `VersusSettings` holds every tunable number and switch, by system. Look there before assuming a behaviour is
  unconditional, and add new tunables there.
- Mixins are listed in `players-versus.mixins.json` (common) and `players-versus.client.mixins.json`. A mixin class
  that is not listed does nothing. Reach private members through `players-versus.accesswidener`, not accessor mixins.
  Prefer a Fabric API event, then a targeted injection, to an `@Overwrite`: an overwrite silently drops whatever a new
  version of the game changes in the method.

## The systems

| System | Where | Data |
|---|---|---|
| Combat (reach, charge, crits, hold to attack, aim) | `mod/Combat`, `mixin/players`, `mixin/client/players/attacking` | |
| Mob melee you can read and dodge (wind-up, strike, brows) | `mod/mobs/melee` (`MobMelee`, `MeleeState`, `MobMeleePayload`), client `MeleeAnimation` | |
| Food and regeneration | `mixin/players/HungerManagerMixin`, `VanillaItems` (food values) | |
| Placing blocks (turned to match, strokes, quick undo, preview) | `mod/players/building` (`PlacementRules`, `RecentPlacements`), client `ClientPlacement`, `PlacementPreview` | |
| Hands (what a right-click does with each hand) | `mod/players/HandPlan`, client `HandSelection` | |
| Inventory sorting, dumping, hotbar refill and cycling | `mod/items_and_effects/inventory/sorting` (`InventorySorter`, lists, groups, `MovePlanner`), client `InventorySorting`, `ContainerDumping`, `HotbarRefill` | |
| Recipe book (collections, popups, ordering) | `mod/items_and_effects/recipes`, client `inventory/recipe_book` | |
| Recipes changed by rule as they load | `RecipeRules` (and the vanilla recipe overrides) | `data/*/recipe` |
| Bundles (5 by 4) and shulker boxes (tooltip grid, clicks, the peek) | `mod/items_and_effects/containers`, client `ContainersClient`, `ShulkerPeek` | |
| Items replaced by the mod's (copper gear that oxidises, ladder, clays and muds, concentrates, recovery compass) and vanilla items' properties | `VanillaItems`, `CustomEquipment`, `CustomBlockItems`, `RegisteringCustomItems` | |
| Brewing (nether wart only, concentrates, biles, the new effects) | `mod/items_and_effects/brewing` (`BrewingSystem`, `CustomPotions`, effects) | |
| Blight (the Wither's replacement: blighted hearts, undeath, player zombies) | `mod/items_and_effects/blight`, client `PaleSight`, `UndeathShaking` | |
| Fruit (lemons, Sour) | `mod/items_and_effects/fruit` | |
| Enchanting table, anvil, the mod's enchantments | `mixin/enchantments`, `mod/enchantments` | `data/*/enchantment`, `enchantment_provider` |
| Leaves (move through them, litter, reach) | `mod/environment/blocks/leaves`, client `LeavesRustling`, `LeavesView` | |
| Trees (tree blocks, felling, toppling, roots) | `mod/environment/blocks/trees`, client `ClientTopples` | tree blocks' models and loot from `tools/tree-blocks.py` |
| Mud and clay moisture | `mod/environment/blocks/clays` | |
| Mushrooms (staged, rings, blight exposure) | `mod/environment/blocks/mushrooms` | |
| Sulfur pools and spikes | `mod/environment/blocks/sulfur`, `features/PoolGeysersFeature` | `worldgen/feature/sulfur_pool` |
| Torches burning out, crops, sugar cane, ladders, dripstone and other blocks | `mixin/environment/blocks` | |
| Weather and fog, sleep and the moon | `mixin/environment/ServerWorldWeatherMixin`, `mixin/environment/sleeping`, `LunarDarkness`, `WorldTime` | |
| Archaeology | `mixin/environment/archeology` | `loot_table/archaeology` |
| Spawning (light, natural ground, the pale kin below y 0) | `mod/mobs/MobSpawning`, `PaleKin`, `mixin/mobs` | `tags/block/natural_ground`, biome spawn lists |
| The pale and the warped (pale mobs, watchlings, gaze) | `mod/mobs/hostile/overworld/Pale*`, `mod/mobs/hostile/end` (`Watchling*`, `Gaze`) | |
| Spiders that crawl on walls and ceilings | `mod/mobs/hostile/overworld/crawling` | |
| Wardens, endermen, the dragon, raids, phantoms and other mobs | `mixin/mobs/hostile/**`, `mod/mobs/hostile/**` | |
| Villagers and the wandering trader (trades, gossip, restocking) | `mod/mobs/passive` (`RevampedVillagerOffers`, `RevampedTradeFactories`, `TradeKeys`), `mixin/mobs/passive` | `enchantment/trades` tags |

## The world type and worldgen

- The Players Versus world type ("Improved", preset `players-versus:better_world`) is registered in `PvWorldgen`.
  It uses its own chunk generator (`PvChunkGenerator`: vanilla's noise generator with the mod's carvers) and biome
  source (`PvBiomeSource` over `PvBiomeLayout`: vanilla's overworld layout cut by the mod's replacements and
  transition rows).
- `PvAquifer` and its rules decide water and lava by sea floodedness and basin floodedness. Those are computed by
  the density types `aquifer_floodedness` and `aquifer_spread`. Numbers shared by the aquifer, the density functions
  and the surface rules live in `PvWorldgenConstants`.
- The mod's feature types are in `worldgen/features`: marsh, mud patches, mushroom rings, stalactites, pool geysers.
  Rocks (`worldgen/rocks`) are drawn from templates: noise, voxels, light painted from above.
- Placement filters `players_versus_world` and `rock_ground` keep a feature to this world type.
- `VanillaBiomes` changes eight of vanilla's biomes for every world type, not only this one, with one Fabric biome
  modification (`players-versus:0_vanilla_biomes`). Fabric applies a phase's modifications in order of id path, so
  that one runs first and the spawns and features others add land on top of it.
- Debugging: `/pvwg probe` (what the generator thinks of where you stand), `/pvwg bench <radius>`, `/pvwg rock <id>`;
  headless `runWorldgenSmoke` and its census.

## Data, assets and the generators

- `data/players-versus` is the mod's own data. `data/minecraft` overrides vanilla's files (loot, worldgen, tags) or
  adds to its tags.
- Data written by code (`src/datagen`, Fabric's data generation): every recipe, one line each in `VersusRecipes`, the
  advancements that unlock them, one line each in `RecipeUnlocks`, and what blocks drop, in `VersusBlockLoot` (but the
  tree blocks' and cypress leaves', written by `tools/`). Also the assets that only fill in a template, in
  `VersusModels`: block states, models and item definitions, a loop for each family (biles, cobblestone looks,
  terracotta, concentrates, copper tools and trims) and one line for each of the rest. The irregular ones (multipart
  and per-property block states, models with their own elements, items that switch model) stay in `assets/`. And the
  worldgen: features and where they are placed (`VersusFeatures`, `VersusPlacedFeatures`), structures and their pieces
  (`VersusStructures`), the terrain's noises, density functions, carvers and noise settings (`VersusTerrain`) and what
  the ground is made of (`VersusMaterialRules`); the enchantments; the other loot tables (`VersusLoot`). The build
  runs it (`runDatagen`, skipped when nothing changed) into `build/generated/datagen`, a resource set of its own
  (`generated`) that the jar and every run include; none of it is committed.
- Some data is written by generators in `tools/`. Each is run from the repository root, most with vanilla's extracted
  data as an argument, and each rewrites its outputs identically when nothing changed:
  - `transition-biomes.py`, `wetlands.py`, `refine-biomes.py`: the transition, wetland and refined biomes and their
    features, from their parents and `animals.py`'s table;
  - `rocks.py`: rock features and formations;
  - `tree-blocks.py`, `cypress.py`, `lemons.py`: tree blocks, the cypress, the lemon;
  - `post-effects.py`: the Blight's screen effects;
  - `tagfiles.py`: the rules every tag file keeps (no entry twice, none a nested tag holds). `TagAuditTest` checks
    them.
- Textures and sounds made by script (`blight-art`, `watchling*`, `wolves`, `undead-animals`, `pale-villager`,
  `mushroom-mobs`, `staged-mushrooms`, `pale-wolf-howl`) need Pillow, numpy or ffmpeg. Their outputs are committed.
- Language: `en_us` and `fr_fr` are the sources; the build writes the regional copies (en_au, en_ca, en_gb, en_za, en_ud,
  fr_ca).
- Textures are stored losslessly optimised (`oxipng -o max --strip safe`): run it on a new or edited texture. The three
  the data generators write (cypress leaves, lemon, Sour) are left as they write them.

## Porting to a new version

1. Update `gradle.properties` (Minecraft, Loader, Loom, Fabric API) and `fabric.mod.json`'s `depends`.
2. Build and fix what no longer compiles.
3. Diff every `@Overwrite`'s method against the new game's source: the compiler does not catch what they drop.
   `tools/certificate.py overwrites events vanilla unreferenced` then finds mixin methods that now replace a vanilla
   method by name, hooks Fabric API took over, overrides vanilla now matches, and overrides vanilla's renames left
   behind.
4. The CI workflows `api-probe` and `api-diff` list what changed in the classes the mod imports and its mixins
   target, between two versions.
5. Run the unit tests, the game tests and `runWorldgenSmoke` against the previous version's numbers. Look through the
   gallery.

## Loose ends

- `VersusModServer` (the dedicated server's respawn-nearby receiver) is not an entry point in `fabric.mod.json`, so
  that receiver never registers.
