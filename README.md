# ANGEL VISUALS Client

Electron launcher prototype with a local offline/development profile. No Microsoft/Xbox/Minecraft Services sign-in or license/entitlement check is performed. The offline identity uses a deterministic local UUID, access token `0`, and legacy user type; it is intended for local development/testing and servers that allow offline-mode accounts.

## Run

Requires Node.js LTS (Node 22 recommended).

```bash
npm install
npm start
```

Build a Windows installer with `npm run dist:win` (`release/`).

## Verify

```bash
npm test
```

`scripts/verify-source.js` checks JavaScript/Java/JSON/YAML syntax across the
whole tree, audits the tree for leftover pre-rebrand identifiers (with an
explicit compatibility allowlist), validates the Fabric metadata/Mixin/access
widener contracts, and unit-tests the legacy-data migration.

## Rebranding

This project was rebranded from Luna Visuals to **ANGEL VISUALS** in `0.1.25`.
The full identifier mapping, the identifiers intentionally kept for update and
license compatibility (`appId`, GitHub repository URL, `LUNA-` license keys),
and every automatic migration path are documented in
[`docs/REBRANDING.md`](docs/REBRANDING.md).

## Launcher features

- Home, Versions and Profile pages; local nickname validation and storage.
- Mojang release list and vanilla client downloads; libraries, assets and natives are resolved during game launch.
- Loader selector for Vanilla, Fabric, Forge and OptiFine.
- Fabric loader profile installation from Fabric Meta; Forge client installation through the official Forge installer; OptiFine build discovery/download attempt and official installer launch.
- The `ANGEL VISUALS (1.21.11)` Play profile is first and selected by default. The Windows installer bundles the verified ANGEL VISUALS mod and Fabric API; launch repairs missing profile files automatically and removes only stale ANGEL VISUALS JARs. No manual mod download or folder setup is required. Other versions and Vanilla/Fabric/Forge/OptiFine choices remain available.
- Installed modded profiles are selectable independently for Play.
- Minecraft version profiles are stored under Electron's user-data directory in `ANGEL VISUALS Client/.minecraft`.
- Suitable Java is required (Java 21 for recent 1.21.x releases; other releases use the version's required major runtime).

## Notes

- Forge and OptiFine installers may require a compatible Java runtime. Forge installation runs in the background through its official client installer. OptiFine may require manual completion in its installer window; choose Angel's `.minecraft` directory there, then refresh the installed profile list.
- OptiFine's official site may require a manual confirmation/redirect and may not provide a direct JAR response. If so, use **Open OptiFine page**, download the matching installer from the official site and complete its installer into Angel's game directory.
- Offline profiles do not authenticate with Mojang/Microsoft, cannot establish premium online identity, and may not be accepted by online-mode servers. No credential collection or authentication bypass is implemented.
- The separate `fabric-mod/` project contains the ANGEL VISUALS client-side HUD/Click GUI for Minecraft 1.21.11 Fabric.
