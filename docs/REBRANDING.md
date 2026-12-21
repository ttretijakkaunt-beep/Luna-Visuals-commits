# ANGEL VISUALS rebrand (from Luna Visuals)

Version `0.1.25` completes the rebrand of the launcher, the Fabric mod, code
identifiers, resource namespaces, on-disk paths and user-facing messages.
This document records the mapping, the compatibility decisions, and the
migration paths so nothing breaks for existing installs.

## Identifier mapping

| Area | Before | After |
| --- | --- | --- |
| Product / display name | `Luna Visuals`, `LUNA VISUALS`, `Luna Visuals Client` | `ANGEL VISUALS`, `ANGEL VISUALS Client` |
| Electron `name` (userData) | `luna-visuals-client`* | `angel-visuals-client` |
| Electron `productName` (app.name, shortcuts) | `Luna Visuals Client` | `ANGEL VISUALS Client` |
| Installer artifact | `Luna-Visuals-Client-Setup-*.exe` | `Angel-Visuals-Client-Setup-*.exe` |
| Fabric mod id / namespace | `luna_visuals` | `angel_visuals` |
| Java package | `com.lunavisuals.*` | `com.angelvisuals.*` |
| Entrypoint class | `com.lunavisuals.client.LunaVisuals` | `com.angelvisuals.client.AngelVisuals` |
| Mod JAR / archives name | `luna-visuals-fabric-*.jar` | `angel-visuals-fabric-*.jar` |
| Mixin config / access widener | `luna_visuals_mixins.json`, `luna_visuals.accesswidener` | `angel_visuals_mixins.json`, `angel_visuals.accesswidener` |
| In-game data folder | `.minecraft/LunaVisuals/` | `.minecraft/AngelVisuals/` |
| Auth session path | `config/luna_visuals/auth-session.json` | `config/angel_visuals/auth-session.json` |
| Play profile selector | `luna-visuals-1.21.11` | `angel-visuals-1.21.11` |
| Preload bridge | `window.luna` | `window.angel` |
| localStorage keys | `luna-*` | `angel-*` |
| Auth API env variable | `LUNA_AUTH_API_URL` | `ANGEL_AUTH_API_URL` (old name still accepted) |
| Cloudflare Worker name | `luna-visuals-auth` | `angel-visuals-auth` |
| License key prefix | `LUNA-XXXXX-…` | `ANGEL-XXXXX-…` (old keys stay valid) |

\* Historical only — see the compatibility decisions below.

## Deliberately unchanged identifiers (compatibility)

- **`appId: com.lunavisuals.client`** stays. The NSIS uninstall/registry
  identity is keyed off the appId; changing it would make the auto-updater's
  installer miss the existing installation and install a second copy instead of
  updating in place. It is invisible to users (shortcuts, "Apps & features" and
  the window title all use `productName`).
- **GitHub repository URL `ttretijakkaunt-beep/Luna-Visuals-commits`** stays.
  The updater, release feed and the bundled-mod download resolve against it;
  renaming the repository would break every installed client's update path.
- **License prefix `LUNA-`** stays accepted. The licensing worker validates
  both `LUNA-` (legacy) and `ANGEL-` (new) formats, and only mints new keys
  with `ANGEL-`. Existing keys, their hashes and all activations are untouched.
- **`LUNA_AUTH_API_URL`** remains a fallback where `ANGEL_AUTH_API_URL` is
  read, so deployments that already configured the old variable keep working.

## Migration paths (automatic, no user action required)

1. **Electron userData** (`src/migration.js`, runs on every start before the
   window opens): if the new userData (`%APPDATA%/ANGEL VISUALS Client`) does
   not exist yet, the legacy directory (`Luna Visuals Client`, or
   `luna-visuals-client` from older builds) is renamed over atomically —
   `license.dat`, logs and the whole `Local Storage` (nickname, selections)
   move with it. If both exist, only missing entries are merged; the legacy
   copy stays as a rollback safety net.
2. **Nested game folder**: `userData/Luna Visuals Client/.minecraft` is renamed
   to `userData/ANGEL VISUALS Client/.minecraft` (same volume, instant).
3. **Renderer localStorage**: every `luna-*` key is copied to `angel-*` when
   the new key is absent; the saved profile selector value `luna-visuals` is
   converted to `angel-visuals`.
4. **Auth session**: the launcher writes `config/angel_visuals/auth-session.json`
   and deletes the stale pre-rebrand file; `LicenseGate` still falls back to the
   legacy path for mixed installs.
5. **Mod data folder**: on initialization the mod renames
   `.minecraft/LunaVisuals` to `.minecraft/AngelVisuals` when the new folder
   does not exist yet (configs, friends, macros, HUD layout).
6. **Mods folder**: the launcher's stale-JAR sweep now matches
   `angel-visuals-fabric-*.jar` *and* legacy `luna-visuals-fabric-*.jar`, so
   old mod builds are removed on the first launch after the update.
7. **Wrangler deployments**: `wrangler.toml.example` documents that renaming
   `name` creates a new Worker — keep the previous name (or migrate the D1
   binding and custom domain) when updating an existing deployment in place.

## Verification

- `npm test` (`scripts/verify-source.js`): JavaScript/Java/JSON/YAML syntax
  over the whole tree, a legacy-branding audit with an explicit allowlist
  (only the compatibility sites above may mention old identifiers), Fabric
  metadata/Mixin/access-widener contract checks, version alignment, and unit
  tests for the migration module.
- `npm run obfuscate` rewrites a staged copy of the launcher sources and
  re-checks every output with `node --check`; `scripts/verify-obfuscation.js`
  validates the ProGuard output JAR in CI.
- The GitHub Actions workflow runs `npm test`, the Fabric build with ProGuard,
  the obfuscation verifier, and the Windows installer build on every push.
