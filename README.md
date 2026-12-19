# Tachibana Client

Tachibana Client is being rebuilt for **Minecraft Java 1.12.2**, using a Vanilla-client approach with integrated client-side features.

## Architecture

- No Forge dependency and no Forge mod entrypoint.
- Java 8 source compatibility.
- LaunchWrapper tweaker bootstrap with SpongePowered Mixin hooks.
- The Minecraft 1.12.2 game runtime and libraries are supplied by the user's legitimate Minecraft installation; this repository does not redistribute Minecraft files.
- Features will be added as client-only patches/modules and must not require a server-side mod.

## Current status

This is the clean bootstrap foundation, not a finished playable client yet. The first build verifies that the Java bootstrap compiles. The HUD, module menu, CPS, keystrokes, armor display, zoom, crosshair settings, and performance options still need to be implemented and tested in a real 1.12.2 client.

## Build

Requires JDK 8 and Gradle 4.10.3:

```bash
gradle clean build
```

The output JAR is created in `build/libs/`.

## Launch integration

The client launcher must start Minecraft 1.12.2 through LaunchWrapper and register
`com.tachibana.client.TachibanaTweaker` as the tweak class. Merely copying this JAR
into a Vanilla `mods` folder will not load it; Vanilla has no mods folder loader.
