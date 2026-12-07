# Changelog

## Unreleased

- Author and package metadata: author `AntikytheraMech`, URL `github.com/AntikytheraMech/underhold`, group and Java package `io.github.antikytheramech.underhold` (`plugin.yml` main class changed). No behaviour change; data folder, command and permissions unchanged. The next release must get a new version number (a rebuilt 1.2.0 would differ from the released one).

## 1.2.0 · 2026-10-25

- New option `block-village-sieges` (default `true`; `false` = vanilla): `true` cancels zombie siege spawns (`VILLAGE_INVASION`) in the filtered worlds, in generated and player-built villages alike. Raids, patrols and phantoms stay with their vanilla gamerules.
- Startup log line ends with `village sieges=vanilla|blocked`; `/underhold check` shows the siege setting; `debug` also logs blocked siege zombies.
- Upgrading: the new key is added to existing configs with its default `true`, so sieges stop after the update; set it to `false` and `underhold reload` to keep vanilla sieges.

## 1.1.0 · 2026-10-25

- Default `fluids-count-as-cover` is now `false`: open water counts as open sky, so drowned spawn only in underwater caves and under overhangs. Existing configs keep their value.
- `minecraft:monument` added to the default `dangerous-structures` (guardians are structure spawns; with fluids not cover they would be blocked in the water around the monument).
- Dungeons and Taverns preset: `nova_structures:hamlet` (a Nether structure) and `nova_structures:underground_house` (no villagers) removed from `village-structures`; they now count as dangerous through `nova_structures:*`, which is how they already behaved without villagers.
- Upgrading: list entries aren't merged into existing configs. Add `minecraft:monument` to `dangerous-structures` if you set `fluids-count-as-cover: false`; removing the two village entries is optional (no behaviour change).

## 1.0.1 · 2026-10-25

- Fix: standing on a partial block (dirt path, farmland, slab, soul sand, chest) under the open sky counted as covered ("covered by minecraft:dirt_path", `ALLOW_UNDERGROUND`). The cover scan now starts above the block underfoot when the feet are inside a block cell.

## 1.0.0 · 2026-10-25

First public release (internally developed as "SurfaceSpawnFilter" 1.0–1.6).

- Natural hostile spawns only underground and in dangerous structures; friendly villages safe; phantoms and non-natural spawns untouched.
- Cover scan: tree canopy and (configurable) glass don't count as cover; fluids count as cover by default.
- Structure classification with wildcard patterns; presets for Towns and Towers and Dungeons and Taverns.
- Commands `/underhold check | list [filter] | reload` (alias `/uh`, tab completion), permission `underhold.admin`; `list` writes `structures.txt`.
- `tools/scan-structures.py` lists the monster `spawn_overrides` of a world's data packs.
- Core logic separated from the server API and covered by tests.
