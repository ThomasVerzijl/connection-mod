# Connected Building

Connected Building is an experimental server-authoritative Fabric mod for Minecraft Java Edition. In the Overworld, players can place blocks only beside the world anchor or a player-placed block connected to it.

## Download and install

- Download the latest mod JAR from the project's GitHub **Releases** page.
- Install Fabric Loader for Minecraft 26.4.1 and add Fabric API.
- Put the Connected Building JAR in the `mods` folder.
- The host and every player joining must install the mod.
- Start the game with the Fabric profile. The anchor is created at the Overworld spawn when a world is first opened with the mod.

If there is no GitHub Release yet, download the JAR from the `connectedbuilding-mod` artifact attached to a successful run of the **Build mod** workflow.

## Development

Requirements: Java 25.

```shell
./gradlew build
```

On Windows, use `.\gradlew.bat build`. The build runs the unit tests. To launch a local development client, run `./gradlew runClient` (Windows: `.\gradlew.bat runClient`).

## Current limitations

This is an early development build. Water and lava buckets are restricted to valid connections, and only player-poured source fluid is tracked as a foundation; flowing fluid is not registered. Those paths still need in-game testing. Pistons, explosions, command-driven block changes, and unusual modded multi-block layouts need further support. The restriction currently applies in the Overworld; other dimensions are not restricted. Back up worlds before testing.

## License

See [LICENSE](LICENSE).
