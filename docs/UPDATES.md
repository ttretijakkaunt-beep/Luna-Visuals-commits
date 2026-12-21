# Launcher self-updates

The packaged Windows launcher checks the GitHub Releases feed at startup and can also be checked manually from Home. `electron-updater` downloads a newer NSIS installer in the background, verifies its block map/signature metadata, then offers **Restart and install**. It never silently closes a running game or launcher. Development runs (`npm start`) intentionally do not update.

## Publishing each release

1. Increment `version` in `package.json` on every release and set `fabricModVersion` / `fabric-mod/gradle.properties` to the same version when the mod changes. For interim builds follow the requested sequence `0.1.21`, `0.1.22`, …, up to `0.1.2199`; when the finished milestone is ready, use `0.1.3`. Subsequent minor work increments the final digit, and after `.9` roll over to the next middle digit (`0.2.0`).
2. Push a matching version tag such as `v0.1.21` to this repository. The GitHub Actions workflow builds the Windows installer and Fabric artifacts, then automatically creates that GitHub Release. Alternatively, manually dispatch **Build Windows installer** with `publish_release` enabled.
3. The workflow attaches the installer `.exe`, `latest.yml`, `.blockmap` file(s), Fabric mod JAR, and Fabric API JAR. It fails rather than publishing if the tag and `package.json` version differ or `latest.yml` is missing.
4. Keep GitHub Releases public for anonymous updater access. Do not rename the installer artifact pattern without testing the generated `latest.yml`.

**Version rollover note:** `0.1.3` sorts below `0.1.21` under Semantic Versioning. The updater therefore intentionally permits a version rollback and always follows the newest GitHub Release. Publish releases in the intended order and do not leave a newer release at the top by accident.

The version at the bottom-left of the launcher sidebar is read from `app.getVersion()` (the packaged `package.json` version), so bumping the package version automatically updates the displayed number in the next build.

## Notes

- Starting with `0.1.25` (ANGEL VISUALS rebrand) the installer artifact is named `Angel-Visuals-Client-Setup-<version>.exe` instead of `Luna-Visuals-Client-Setup-<version>.exe`. This is safe for updates: `latest.yml` is regenerated with every release and points at the new file name.
- The existing `v0.1.2` release predates updater metadata. Automatic updates become available once a newer release with the full artifact set has been published.
- A Windows installer update replaces the installed launcher and then restarts it. The game files and user data stored under Electron's `userData` directory are not part of the installer update.
- Auto-update delivery depends on GitHub being reachable. There is no fallback update server configured.
