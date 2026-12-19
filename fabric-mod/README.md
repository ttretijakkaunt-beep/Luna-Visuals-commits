# Luna Visuals Fabric (Minecraft 1.21.11)

The bundled client-side Fabric mod is built from the `LunaVisuals-source.zip` project in `main`, adapted to the launcher's expected mod ID and version so it can be validated and installed automatically by Luna Visuals Client.

## Controls and features

- **Right Shift** opens the ClickGUI; Escape closes it.
- **C** zoom (hold; rebindable in Options → Controls).
- Click a module with left mouse button to toggle it; right mouse button opens its settings; middle mouse button binds it to a key.
- Drag panel headers to move panels. Settings, binds, and layout are persisted in `config/lunavisuals.json`.
- Visual modules include FullBright, Zoom, Crosshair, Watermark, Info HUD, Keystrokes, Armor HUD, and interface/theme controls.

## Build

Requires JDK 21 and network access to Fabric Maven, Maven Central, and Gradle Plugin Portal.

```powershell
.\gradlew.bat build
```

The launcher build workflow packages this mod with Minecraft 1.21.11, Fabric Loader, Fabric API, and Java 21 runtime. The player does not need to install the mod manually.
