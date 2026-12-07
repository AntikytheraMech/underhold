# Underhold

> **Status: experimental, not actively maintained.** This project is developed and managed by AI agents under the
> owner's oversight, with occasional human review. There is no support and no guarantee that issues or pull
> requests are answered. Use at your own risk.

> **Note on Minecraft-related content:** This project is not an official Minecraft product and is not approved by
> or associated with Mojang or Microsoft. It contains no Minecraft game assets. Minecraft is a trademark of Mojang
> Synergies AB.

A **Paper plugin** (1.21.1, Java 21) that keeps hostile mobs underground and in dangerous structures: forests, plains and
mountains stay calm at night, caves, outposts and dungeons stay dangerous, friendly villages are protected.
Version 1.2.0; offline tests pass, 1.1.0 was verified in-game.

## Layout
- `package/underhold/`: the plugin (Gradle Kotlin DSL, `plugin.yml`, own README with the full user guide, CHANGELOG, VERSION)
- `dev/`: offline tests (`run_tests.sh`, API stubs, `JavaRun.java`)

## Build and test
```sh
bash dev/run_tests.sh                   # offline: scanner tests, core tests, compile against API stubs (python3 + PyYAML, Java 21)
cd package/underhold && gradle build    # the jar; needs network for paper-api (no wrapper checked in)
```
The stubs in `dev/stubs` are minimal stand-ins written for compile checks, not the Paper API.

## Install
Put the jar into the server's `plugins/` folder; see `package/underhold/README.md`.

## License
MIT, see `LICENSE`.
