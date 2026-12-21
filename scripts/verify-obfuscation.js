const fs = require('node:fs');
const path = require('node:path');
const AdmZip = require('adm-zip');

const jarPath = process.argv[2];
if (!jarPath || !fs.existsSync(jarPath)) throw new Error('Pass the obfuscated Fabric JAR path.');
const entries = new Set(new AdmZip(jarPath).getEntries().map(entry => entry.entryName));
const metadata = JSON.parse(new AdmZip(jarPath).readAsText('fabric.mod.json'));
const entrypoint = metadata.entrypoints?.main?.[0];
if (!entrypoint || !entries.has(`${entrypoint.replaceAll('.', '/')}.class`)) {
  throw new Error('Fabric entrypoint is missing after obfuscation.');
}

const mixinConfigName = metadata.mixins?.[0];
if (!mixinConfigName) throw new Error('Mixin config declaration is missing.');
const mixins = JSON.parse(new AdmZip(jarPath).readAsText(mixinConfigName));
const mixinClasses = [...(mixins.mixins || []), ...(mixins.client || [])];
for (const name of mixinClasses) {
  const className = `${mixins.package.replaceAll('.', '/')}/${name.replaceAll('.', '/')}.class`;
  if (!entries.has(className)) throw new Error(`Mixin loader contract missing: ${className}`);
}

const leakedImplementationNames = [
  'com/angelvisuals/client/modules/core/combat/KillAura.class',
  'com/angelvisuals/client/api/nullcry/uiClient/clickGui/components/panel/PanelComponent.class',
  'com/angelvisuals/client/api/nullcry/modules/ModuleManager.class',
  'com/angelvisuals/other/customUser/LicenseGate.class'
];
for (const name of leakedImplementationNames) {
  if (entries.has(name)) throw new Error(`Implementation class was not obfuscated: ${name}`);
}

const movedClasses = [...entries].filter(name => /^x\/[^/]+\.class$/.test(name));
if (movedClasses.length < 100) {
  throw new Error(`Expected broad class repackaging, found only ${movedClasses.length} classes in the obfuscated namespace.`);
}
console.log(`Obfuscation verified: ${movedClasses.length} implementation classes repackaged; Fabric entrypoint and ${mixinClasses.length} Mixin contracts retained.`);
