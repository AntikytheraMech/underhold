# Underhold

Version 1.2.0 · Paper 1.21.1 · Java 21 · MIT License · by AntikytheraMech

Hostile mobs spawn underground and in dangerous structures, not on the open surface. Forests, plains and mountains stay calm at night; caves, outposts and dungeons stay dangerous. Friendly villages are safe, zombie villages are not. Phantoms, patrols, raids and spawners work as in vanilla; zombie sieges are switched off (configurable).

**Outline:** 1 What it does · 2 Requirements · 3 Installation · 4 How it decides · 5 Configuration · 6 Commands and permissions · 7 Structure packs · 8 Related vanilla settings · 9 Testing · 10 Troubleshooting · 11 Building from source · 12 License

## 1. What it does

Underhold only looks at **natural spawns of hostile mobs** in the worlds you list. For each one it decides:

| Situation | Natural hostile spawn |
| --- | --- |
| Open surface: nothing but air, plants, tree canopy (logs, leaves, huge mushrooms, …) or glass above | Blocked |
| Underground, under overhangs, under any other solid block (stone, dirt, planks, …) | Allowed |
| In rivers and oceans, open water above | Blocked by default (water isn't cover); allowed with `fluids-count-as-cover: true` |
| Inside a structure listed as dangerous (outposts, witch huts, temples, dungeons, …), including its special mobs such as pillagers and witches | Allowed |
| Friendly village (at least one living villager inside): houses, roads, fields, open ground | Blocked |
| Zombie village or depopulated village | Allowed |
| Other structures | Normal surface rule |

Zombie sieges: cancelled in the listed worlds by default; `block-village-sieges: false` restores them (section 5).

Never touched: phantoms, pillager patrols, raids, spawners and trial spawners, zombie reinforcements, conversions (e.g. husk to zombie), spawn eggs, commands, and mobs that already exist or walk out of caves. Cancelled spawns don't count toward the mob cap, so underground spawn density stays vanilla.

## 2. Requirements

- Paper 1.21.1 (built against `paper-api 1.21.1-R0.1-SNAPSHOT`), Java 21. Other Paper versions, Spigot and Folia are untested.
- Works with any terrain or biome generator, and with Bedrock players via Geyser: the rule depends only on the blocks above a spawn position.

## 3. Installation

1. Put `underhold-1.2.0.jar` into `plugins/` and restart the server (no `/reload`).
2. Check the log: `[Underhold] worlds=[world] dangerous=… village patterns=… canopy blocks=58 transparent blocks=35 (not cover) village sieges=blocked`, with no warnings.
3. If your overworld isn't called `world`, set `worlds` in `plugins/Underhold/config.yml` and run `underhold reload`.
4. If you use structure packs, do section 7.

**Updating:** replace the jar and restart. New config keys are added to your existing `config.yml` with their defaults; new **list entries** in a newer default are not merged, so compare your lists with the new defaults (CHANGELOG lists the changes).

## 4. How it decides

**Cover scan.** Underhold walks up the block column from the spawn position to the terrain top (the heightmap without leaves). It starts at the block the feet are in; a partial block underfoot (dirt path, farmland, slab, soul sand) is skipped, because it is ground, not cover. The first block that counts as cover makes the position "underground":

| Block above | Treated as |
| --- | --- |
| Air, non-solid blocks (grass, flowers, vines, torches) | Not cover, keep scanning |
| `canopy-blocks` (default: logs, leaves, huge mushroom blocks, mangrove roots, bee nests, cocoa, bamboo, snow layers) | Not cover |
| `transparent-blocks` (default: glass, stained and tinted glass, glass panes) | Cover only if `transparent-blocks-count-as-cover: true` |
| Water, lava | Cover only if `fluids-count-as-cover: true` (default `false`) |
| Any other solid block | Cover |

If no cover is found, the position is sky-exposed.

**Structures.** For every generated structure whose bounding box contains the position:

1. `village-structures` match first. With at least one living villager inside the structure's bounding box (checked at most every `village-cache-seconds`), spawns inside its pieces and on open ground are blocked; caves below follow the normal rule. Without villagers the structure counts as dangerous.
2. `dangerous-structures`: spawns are allowed anywhere in the bounding box.
3. Any other structure: normal surface rule.

Listing an uncertain structure as a village is safe: without villagers it behaves like a dangerous one.

## 5. Configuration

`plugins/Underhold/config.yml`; apply changes with `underhold reload`.

| Key | Default | Meaning |
| --- | --- | --- |
| `worlds` | `[world]` | World names (folder names) that are filtered |
| `canopy-blocks` | logs and leaves tags, huge mushroom blocks and stems, mangrove roots, bee nest, cocoa, bamboo, snow layer | Blocks that don't count as cover |
| `transparent-blocks` | `#minecraft:impermeable` (glass, stained and tinted glass), `minecraft:*glass_pane` | Transparent blocks; optional additions: `minecraft:iron_bars`, `minecraft:ice`, `minecraft:barrier` |
| `transparent-blocks-count-as-cover` | `false` | `false`: glass roofs count as open sky. `true`: glass is cover like any solid block (mob farms with glass roofs) |
| `fluids-count-as-cover` | `false` | `false`: open water counts as open sky; drowned spawn only in underwater caves and under overhangs. `true`: drowned keep spawning in rivers and oceans |
| `dangerous-structures` | vanilla outpost, swamp hut, desert and jungle pyramid, mansion, igloo, stronghold, ocean monument; presets for Towns and Towers and Dungeons and Taverns | Structures whose bounding box stays dangerous |
| `village-structures` | vanilla villages; presets for Towns and Towers and Dungeons and Taverns | Villages: safe while inhabited, dangerous when not |
| `village-cache-seconds` | `10` | How long a village's friendly/zombie verdict is cached |
| `block-village-sieges` | `true` | `true`: zombie sieges (a midnight village event with no gamerule of its own) don't spawn zombies in the listed worlds, in generated and player-built villages alike. `false`: vanilla sieges |
| `debug` | `false` | Logs every decision for natural hostile spawns and every blocked siege zombie (noisy; testing only) |

**Patterns** (structures and blocks): exact ID `namespace:path`, or `*` wildcards anywhere (`somepack:*`, `*:village_*`, `ns:*tavern*`); without a namespace, `minecraft:` is assumed. Block lists also accept tags (`#minecraft:leaves`). The presets for structure packs are harmless when those packs aren't installed.

**YAML quoting:** entries starting with `#` or `*` must be quoted (`"#minecraft:logs"`, `"*:village_*"`); otherwise quotes are optional. A quoting error shows as a YAML error in the log after a reload or restart.

## 6. Commands and permissions

| Command | Effect |
| --- | --- |
| `/underhold check` | At your position: world filtered or not, sky exposure or the covering block with its height, structures with their classification, the verdict for a natural hostile spawn, and whether zombie sieges are blocked |
| `underhold list [filter]` | Writes all loaded structures with their classification (`village` / `dangerous` / `ordinary`) to `plugins/Underhold/structures.txt`, optionally filtered by text (`underhold list mypack`). The console shows counts per class, and the rows when there are 25 or fewer (RCON truncates long responses) |
| `underhold reload` | Re-reads `config.yml` and clears the village cache |

Alias: `/uh`. Permission `underhold.admin` (default: op) for all subcommands; `list` and `reload` also work from the console.

## 7. Structure packs

Structures from packs aren't classified until you list them. Every structure with **monster `spawn_overrides`** (custom outposts, witch huts, dungeons) must be in `dangerous-structures` or `village-structures`; otherwise its special mobs are blocked on open ground like any surface spawn.

1. List the overrides of all data packs in a world (Python 3, no dependencies; the script is in the source repository under `tools/`):

   ```bash
   python3 tools/scan-structures.py /path/to/server/world/datapacks | grep -v $'\t-$'
   ```

   Columns: pack, structure ID, overrides. `(none: suppresses spawns)` needs nothing.
2. Run `underhold list` and read `plugins/Underhold/structures.txt`.
3. Every ID with `monster[…]: <mobs>` from step 1 must show as `dangerous` or `village`. Structures with villagers (villages, taverns, ships) go into `village-structures`.
4. Edit the config, `underhold reload`, repeat step 2.

## 8. Related vanilla settings

Underhold decides **where** natural hostile mobs may spawn, and blocks zombie sieges (switchable), which have no gamerule. **Whether** other spawns happen is vanilla; Underhold has no settings for anything a gamerule controls:

| Item | Setting |
| --- | --- |
| Phantoms | gamerule `doInsomnia` |
| Raids | gamerule `disableRaids` |
| Pillager patrols | gamerule `doPatrolSpawning` |
| Zombie sieges | no gamerule (only `doMobSpawning` for all spawns); Underhold `block-village-sieges` (section 5) |
| Wandering trader, warden | gamerules `doTraderSpawning`, `doWardenSpawning` |
| Block damage by creepers and endermen | gamerule `mobGriefing` |
| Mob caps, spawn rate | `bukkit.yml` (`spawn-limits`, `ticks-per`) |

Don't change biome spawn lists or `monster_spawn_light_level` for this purpose: they can't tell surface from caves and conflict with worldgen packs.

## 9. Testing

At night, in areas visited for the first time (existing mobs aren't removed), with `/underhold check` on each spot:

| Where | Expected |
| --- | --- |
| Open plain, mountain slope | `BLOCK_SURFACE` |
| Dense forest floor (dark oak, jungle, giant spruce, under huge mushrooms) | `BLOCK_SURFACE` |
| Under a glass roof | `BLOCK_SURFACE` (default) |
| Inside a house with a plank or stone roof; cave | `ALLOW_UNDERGROUND` |
| Pillager outpost, open ground | `ALLOW_STRUCTURE`; pillagers spawn |
| Friendly village, inside a dark house and on open ground | `BLOCK_VILLAGE` |
| Zombie village, witch hut | `ALLOW_STRUCTURE` |
| River or ocean, open water | `BLOCK_SURFACE` (default); with `fluids-count-as-cover: true`: `ALLOW_UNDERGROUND`, drowned spawn |
| Ocean monument, in the water around it | `ALLOW_STRUCTURE`; guardians spawn |
| A world not in `worlds` | "not filtered" |
| Zombie sieges (default `block-village-sieges: true`) | Log line ends with `village sieges=blocked`; `/underhold check` shows "zombie sieges: blocked"; with `debug: true`, siege zombies log `-> siege blocked` (sieges start at midnight with a player inside a village, so they are rare) |

## 10. Troubleshooting

| Symptom | Cause and fix |
| --- | --- |
| `/underhold check` says "covered by" a block you're standing on | Fixed in 1.0.1 (partial blocks underfoot, e.g. dirt paths) |
| Mobs on the surface | `/underhold check` on the spot. "covered by X" with X part of a tree or plant: add X to `canopy-blocks`. "BLOCK_SURFACE": the mob came from elsewhere (cave opening, spawner, before installation) |
| No pillagers at a custom outpost | The outpost isn't in `dangerous-structures`: section 7 |
| No drowned in rivers and oceans | Default since 1.1.0 (`fluids-count-as-cover: false`); set it to `true` for vanilla drowned |
| No guardians outside an ocean monument's walls | `minecraft:monument` missing in `dangerous-structures` (configs created before 1.1.0): add it |
| Zombies attack a village at midnight | Zombie siege with `block-village-sieges: false`: set it to `true` (default) |
| Mob farm stopped | Glass roof with `transparent-blocks-count-as-cover: false`: use a solid roof or set it to `true` |
| Village not safe | No living villager inside (counts as zombie village), or its ID isn't in `village-structures` |
| `unknown block` / `pattern matches no block` in the log | Typo or a block from another version in a block list |
| A village at the edge of view distance counts as zombie village | Its villagers are in unloaded chunks; rare, spawns happen near players |
| Plugin doesn't load, YAML error | Quote entries starting with `#` or `*` (section 5) |

## 11. Building from source

```bash
gradle build            # Gradle 8.10+, JDK 21; runs the core tests too
python3 tools/test_scan_structures.py
```

The jar is `build/libs/underhold-<version>.jar`. Without a local JDK, build in a container (for example Docker):

```bash
docker run --rm -v "$PWD":/project -w /project docker.io/library/gradle:8.10.2-jdk21 gradle build --no-daemon
```

Layout: `core/` holds the server-independent logic (patterns, cover scan, decision) with framework-free tests in `src/test/java`; `UnderholdPlugin` adapts it to the Paper API.

## 12. License

MIT, see `LICENSE`. Copyright (c) 2026 AntikytheraMech.
