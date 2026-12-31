# Lodestar (Minecraft 1.21.11, Fabric)

A small client-side mod for finding bases. Builds on GitHub Actions. Not yet tested in game.

| Key | Feature |
|-----|---------|
| Right Shift | Settings menu: block types, colors, box style, range, freecam speed, base finder |
| M | Sound Detector: rainbow tracers to machine activity and lit TNT (sounds within about 16 blocks, pistons within about 64) |
| (menu) | Spawners (on by default): spawners show as solid white blocks through walls, with a chat alert |
| B | Villager Detector: boxes on villagers and zombie villagers, with a chat alert (tracers follow the Y toggle) |
| K | Anchor Detector: respawn anchors in yellow, with a chat alert (tracers follow the Y toggle) |
| R | Chest ESP: boxes through walls on chests, barrels, shulkers, ender chests, hoppers, furnaces, dispensers, spawners |
| Y | Tracers to those blocks (needs Chest ESP on) |
| V | Freecam (WASD, Space up, Shift down, Sprint to go fast) |
| N | Base Finder: scores each chunk (storage, player blocks, anchors, villagers, activity) and lists the best five |
| J | Search Map: chunks already searched (green), bases (red), you (white) |
| (menu) | Player blocks: orange boxes on beacons, enchanting and crafting tables, anvils and brewing stands |

Keys can be changed under Options > Controls.

## Build without installing anything
1. Make a new GitHub repository and upload the contents of this folder, including `.github`.
2. Open the Actions tab and wait for the "build" run.
3. Download `lodestar-jar`, unzip it, and use the jar without "sources" in its name.

## Build on your PC
Install JDK 21 and Gradle 9.2.1, then run `gradle build`. The jar is in `build/libs`.

## Install
Install Fabric Loader for 1.21.11, then put the Lodestar jar and Fabric API in your `mods` folder.

## Notes
- ESP only sees chunks the server has sent you, within your render distance.
- Freecam cannot load new chunks.
- Many servers ban these features. Check the rules before using it online.
