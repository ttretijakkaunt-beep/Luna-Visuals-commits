# Luna Visuals Fabric (Minecraft 1.21.11)

Client-side Fabric mod bundled with Luna Visuals Client. When the user presses Play for Minecraft 1.21.11, the launcher installs a compatible Fabric profile and this mod automatically, then starts the Fabric profile. Other Minecraft versions keep their selected launch behavior until compatible builds are added.

## Current prototype modules

Open the mouse-driven Click GUI with **Right Control**; press Escape to close. It has HUD, Visuals, Effects, Player and Themes sections, with persisted module switches. Click **Edit HUD**, then drag widget cards to move them and use the lower-right handle to resize; Escape returns to the Click GUI. Layout, size and module settings persist. Click the Theme card to cycle Violet, Mint, Rose and Amber panel accents.

Working HUD modules: FPS/ping; visible crosshair target name, distance, armor and health; keystrokes/CPS; player health/armor; dimension, XYZ and facing; active effects; armor durability; and main/off-hand names. Additional effects: jump rings/sparkles, movement particle trail, orbiting head particles, heart particles with a brief damage number on observed target health loss, a hit flash and a subtle ambience tint.

Rebindable keys in Options → Controls: Right Shift toggles all HUD, F6 target, F7 keystrokes/CPS, F8 performance, F9 world info, F10 effects, F11 armor durability, F12 held items, Right Control opens Click GUI. Module settings and theme choice persist in `config/luna-visuals.properties`.

ViewModel, BabyMode, SwingAnimations, MenuSettings and cape/cosmetic rendering are listed as planned integrations and are not implemented yet. No aim assistance, automated attacks/clicking, packet manipulation, through-wall information, or server-side behavior.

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
