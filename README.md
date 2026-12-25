# Angel Visuals Client

Electron launcher prototype with a local offline/development profile. No Microsoft/Xbox/Minecraft Services sign-in or license/entitlement check is performed. The offline identity uses a deterministic local UUID, access token `0`, and legacy user type; it is intended for local development/testing and servers that allow offline-mode accounts.

## Run

Requires Node.js LTS (Node 22 recommended).

```bash
npm install
npm start
```

Build a Windows installer with `npm run dist:win` (`release/`).

## Launcher features

- Home, Versions and Profile pages; local nickname validation and storage.
- Mojang release list and vanilla client downloads; libraries, assets and natives are resolved during game launch.
- Loader selector for Vanilla, Fabric, Forge and OptiFine.
- Fabric loader profile installation from Fabric Meta; Forge client installation through the official Forge installer; OptiFine build discovery/download attempt and official installer launch.
- The `Angel Visuals (1.21.11)` Play profile is first and selected by default. The Windows installer bundles the verified Angel Visuals mod and Fabric API; launch repairs missing profile files automatically and removes only stale Angel Visuals JARs. No manual mod download or folder setup is required. Other versions and Vanilla/Fabric/Forge/OptiFine choices remain available.
- Installed modded profiles are selectable independently for Play.
- Minecraft version profiles are stored under Electron's user-data directory in `Angel Visuals Client/.minecraft`.
- Suitable Java is required (Java 21 for recent 1.21.x releases; other releases use the version's required major runtime).

## Notes

- Forge and OptiFine installers may require a compatible Java runtime. Forge installation runs in the background through its official client installer. OptiFine may require manual completion in its installer window; choose Angel Visuals' `.minecraft` directory there, then refresh the installed profile list.
- OptiFine's official site may require a manual confirmation/redirect and may not provide a direct JAR response. If so, use **Open OptiFine page**, download the matching installer from the official site and complete its installer into Angel Visuals' game directory.
- Offline profiles do not authenticate with Mojang/Microsoft, cannot establish premium online identity, and may not be accepted by online-mode servers. No credential collection or authentication bypass is implemented.
- The separate `fabric-mod/` project contains the Angel Visuals client-side HUD/Click GUI for Minecraft 1.21.11 Fabric.
