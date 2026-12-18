# Luna Visuals Fabric (Minecraft 1.21.11)

Separate client-side Fabric mod prototype. It does not patch the Electron launcher; it is loaded by Minecraft after the launcher starts a Fabric profile.

## Current demo

- Minimal Luna HUD: branded panel with block coordinates and health.
- Right Shift toggles the HUD; the key can be rebound under Options → Controls.
- No aim assistance, automation, packet manipulation, or server-side behavior.

## Build

Requires JDK 21 and network access to Fabric Maven, Maven Central, and Gradle Plugin Portal.

Windows:

```powershell
.\gradlew.bat build
```

Linux/macOS:

```sh
./gradlew build
```

The mod JAR will be in `build/libs/`. Install it together with Fabric API into the Minecraft 1.21.11 Fabric profile's `mods` folder.

## Version pins

Based on FabricMC's official 1.21.11 example project: Minecraft 1.21.11, Fabric Loader 0.20.1, Fabric API 0.141.7+1.21.11, Loom 1.19-SNAPSHOT, Java 21, official Mojang mappings.
