---
name: players-versus
description: How to work on the Players Versus Fabric mod (frootloops.versus, Minecraft 26.4, Mojang names, Java 25): where things are, how to build and test, the project's rules and its known traps. Use for any task in this repository.
---

# Players Versus

Read `ARCHITECTURE.md` first: the layout, the systems table (which classes and data make each feature), the world
type, the generators in `tools/`, and the porting checklist. The README says what the mod does.

## Commands

    export JAVA_HOME=/usr/lib/jvm/java-25-openjdk-amd64
    ./gradlew build                                   # compile, unit tests, jar
    ./gradlew runGameTest -Ppv.acceptEula=true        # game tests; one class: JAVA_TOOL_OPTIONS=-Dfabric-api.gametest.filter=*:name*
    ./gradlew runWorldgenSmoke -Ppv.acceptEula=true   # worldgen benchmark and maps
    tools/gallery.sh @/absolute/path/shots.txt out/   # real client screenshots (xvfb)

After any game run, restore the tracked `logs/latest.log` (`git checkout logs/latest.log`) and delete `logs/*.log.gz`.

## Rules

- Tunables go in `VersusSettings`. New mixins go in `players-versus.mixins.json` or the client one, or they do nothing.
- Prefer a Fabric API event or registry, then a targeted injection, to a mixin `@Overwrite`. Private members go
  through `players-versus.accesswidener`, not accessor mixins.
- Never hand-edit a file a generator in `tools/` writes: change the generator and rerun it. Every generator rewrites
  its outputs byte for byte when nothing changed. Tags keep `tools/tagfiles.py`'s rules, which `TagAuditTest` checks.
- `data/minecraft/...` overrides change vanilla's own world types too, not only the Players Versus one.
- Unit tests cannot create `ItemStack`s (components bind only when data loads): use a game test, and list a new game
  test class in `src/gametest/resources/fabric.mod.json`.
- Known failures on the base: `BlightTest.theShakeBeginsBeforeItsFullAndPeaksWhenItIs`,
  `EndermanShulkerCarrierTest.twoToFourInAHundredCarryAShulker`, the game test
  `a_fully_blighted_player_is_blighted_to_death_and_rises`.

## Known issues (not fixed: each changes behaviour, so it is the owner's call)

- `VersusModServer` is not an entry point in `fabric.mod.json`, so the respawn-nearby request is never received.
  Registering it would also need `RespawnNearLastDeath`'s unchecked `Optional.get()` guarded.
- `VanillaItems.modifyVanillaStackSizes`: the loop over all items `return`s at the first stack-of-one item with
  durability, where `continue` was meant, so later items never get their stack size.
- `WildfireEntity` is registered and rendered but never spawns naturally.
- The Cleaving enchantment exists (`data/players-versus/enchantment/cleaving.json`) with empty effects and no code: it
  does nothing.
