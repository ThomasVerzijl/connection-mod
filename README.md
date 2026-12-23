# Connected Building

Connected Building is an experimental server-authoritative Fabric mod for Minecraft Java Edition. In the Overworld, players can place blocks only beside the world anchor or a player-placed block connected to it. Connected portal networks can also extend the restriction into the Nether and End.

## Download and install

### Get the mod

1. Download the latest `connectedbuilding-<version>.jar` from [GitHub Releases](https://github.com/ThomasVerzijl/connection-mod/releases/latest). Download the `.jar` file, not the source-code ZIP.
2. If the release page has no JAR, open the [Build mod workflow](https://github.com/ThomasVerzijl/connection-mod/actions/workflows/build.yml), select a successful run, and download its `connectedbuilding-mod` artifact. Workflow artifacts are available for 30 days.

The JAR is attached to a GitHub Release only when the build succeeds for a version tag named `v<version>` (for example, `v1.0.0`). A release containing only source-code archives does not include a built mod.

### Install it

1. Use a Minecraft **Fabric** profile for Minecraft **26.4.1**, with **Fabric Loader 0.20.1 or later** and **Fabric API** installed. Java 25 or later is required.
2. Open the game instance's folder and put the downloaded JAR in its `mods` folder. If there is no `mods` folder, create one.
   - **Modrinth App:** open the instance's options and choose **Open folder**.
   - **CurseForge App:** open the profile's menu and choose **Open Folder**.
   - Other launchers: open the game directory for the Fabric instance you will play.
3. Start the game using that Fabric instance.

This mod is for Fabric; it is not a Forge or NeoForge mod. The server/host and every player joining that world must have Connected Building installed. Install Fabric API on each as well. The anchor is created at the Overworld spawn when a world is first opened with the mod.

Connected blocks are marked with a small green outline above them. Press **K** to toggle the markers on or off; this setting is local to each player.

Nether portals count as connected only when Minecraft's normal portal linking pairs them with an active Overworld portal whose frame touches the connected network. The linked Nether portal's obsidian frame is a starting point for building. In the End, the obsidian arrival platform is a starting point only when an active End portal has a connected block touching its frame.

## Report a bug

Found a problem? [Open a bug report](https://github.com/ThomasVerzijl/connection-mod/issues/new?template=bug_report.yml) and include the mod, Minecraft, and Fabric versions, steps to reproduce, and what happened. Please remove private information such as access tokens or server addresses before sharing logs.

## FAQ

### What happens if I use another mod that adds blocks?

Normally, its blocks can be placed like other blocks. In each supported dimension, each placement must be next to an anchor or a block Connected Building has recorded as part of the connected structure. A successfully placed modded block is recorded too, so it can extend the structure.

The other block mod must also be installed wherever required by that mod (including the server and players). Unusual multi-blocks or blocks placed through non-standard mechanics may not be tracked correctly; this mod is experimental, so back up your world and test mod combinations before relying on them.

## Development

Requirements: Java 25.

```shell
./gradlew build
```

On Windows, use `.\gradlew.bat build`. The build runs the unit tests. To launch a local development client, run `./gradlew runClient` (Windows: `.\gradlew.bat runClient`).

## Current limitations

This is an early development build. Water and lava buckets are restricted to valid connections, and only player-poured source fluid is tracked as a foundation; flowing fluid is not registered. Those paths still need in-game testing. Basic Nether and End portal connections have been tested, but unusual portal setups, pistons, explosions, command-driven block changes, and unusual modded multi-block layouts need further testing or support. Other dimensions are not restricted. Back up worlds before testing.

## License

See [LICENSE](LICENSE).
