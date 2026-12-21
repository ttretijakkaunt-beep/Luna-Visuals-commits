# Release-code obfuscation

The installer build now creates a separate staged Electron source tree and obfuscates every packaged launcher JavaScript file (main process, preload, renderer, update client, Minecraft launcher, and loader manager). It does not rewrite the editable source tree.

The Fabric build runs ProGuard against Loom's remapped mod JAR. It preserves the Fabric entrypoint and Mixin classes/configuration, third-party embedded packages, reflection attributes, and resource-dependent classes, while obfuscating Luna-owned implementation class/member names. The obfuscated artifact is staged separately and is the only mod JAR uploaded to release/workflow artifacts and bundled by the installer.

## Limits and security

Obfuscation raises the cost of casual copying; it does not make client-side code impossible to decompile or guarantee ownership. Strings, resources, behavior, and runtime interfaces can still be analyzed. Keep the source repository private and do not put server secrets, signing keys, license-admin credentials, or critical authorization logic in the launcher/mod. Keep enforcement and sensitive data on the licensing service.

The existing public `v0.1.21` release predates this pipeline and remains un-obfuscated. The next versioned release should be built through the updated GitHub Actions workflow. Do not overwrite the existing release with a same-version build: installed clients compare versions and would not see that replacement as an update.
