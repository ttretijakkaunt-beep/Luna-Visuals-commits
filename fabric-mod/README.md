# ANGEL VISUALS Fabric (Minecraft 1.21.11)

The bundled client-side Fabric mod is built from the `fabric-mod/src` sources in this repository (ported from the `ttretijakkaunt-beep/newproject` client; see `PORTING_STATUS.md`), adapted to the launcher's expected mod ID and version so it can be validated and installed automatically by ANGEL VISUALS Client.

## Controls and features

- **Right Shift** toggles the ClickGUI; Escape closes it.
- While in-game chat is open, drag Watermark, Info (FPS/Ping/XYZ), or Keystrokes with the left mouse button. Widgets stay inside the screen; positions are saved to `.minecraft/AngelVisuals/files/drag.file` on release.
- **C** zoom (hold; rebindable in Options → Controls).
- Click a module with left mouse button to toggle it; right mouse button opens its settings; middle mouse button binds it to a key.
- Drag panel headers to move panels. Settings, binds, and layout are persisted under `.minecraft/AngelVisuals/config/`.
- Visual modules include FullBright, Zoom, Crosshair, Watermark, Info HUD, Keystrokes, Armor HUD, and interface/theme controls.
- In-world cosmetic effects (client-side particles only, gameplay is not changed): **Trails** while moving, **Sword Trail** while attacking, **Hit FX** (burst on every hit you land and a bigger one on a kill), **Placement FX** (effect where you place a block).
- HUD cards: Target ESP (only the entity under the crosshair), Block Overlay, Ambience: Eye.

## Build

Requires JDK 21 (CI uses 25) and network access to Fabric Maven, Maven Central, and Gradle Plugin Portal.

```powershell
.\gradlew.bat build
```

The launcher build workflow packages this mod with Minecraft 1.21.11, Fabric Loader, Fabric API, and Java 21 runtime. The player does not need to install the mod manually.
