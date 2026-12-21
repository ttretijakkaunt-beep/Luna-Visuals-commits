// Source verification for the ANGEL VISUALS tree:
//  1. syntax checks (JavaScript via node --check, Java via java-parser, JSON/YAML parse),
//  2. branding audit — legacy Luna identifiers may only appear where an explicit
//     compatibility allowlist entry permits them,
//  3. cross-file contract checks (Fabric metadata, Mixin config, access widener,
//     version alignment, launcher/mod naming consistency).
// Run with: npm test
const fs = require('node:fs');
const path = require('node:path');
const { execFileSync } = require('node:child_process');

const root = path.resolve(__dirname, '..');
const failures = [];
const notes = [];

function read(relative) {
  return fs.readFileSync(path.join(root, relative), 'utf8');
}
function exists(relative) {
  return fs.existsSync(path.join(root, relative));
}
function fail(message) {
  failures.push(message);
}

// ---------------------------------------------------------------------------
// File inventory (tracked files only; binaries are skipped by content probe).
// ---------------------------------------------------------------------------
const { execSync } = require('node:child_process');
const tracked = execSync('git ls-files', { cwd: root, encoding: 'utf8' })
  .split('\n').filter(Boolean);

function isTextFile(relative) {
  try {
    const absolute = path.join(root, relative);
    if (!fs.existsSync(absolute) || fs.statSync(absolute).isDirectory()) return false;
    const fd = fs.openSync(absolute, 'r');
    try {
      const buffer = Buffer.alloc(4096);
      const bytes = fs.readSync(fd, buffer, 0, 4096, 0);
      if (buffer.subarray(0, bytes).includes(0)) return false;
    } finally {
      fs.closeSync(fd);
    }
    return true;
  } catch (error) {
    failures.push(`File probe: ${relative}: ${error.message}`);
    return false;
  }
}

const textFiles = tracked.filter(isTextFile);
function progress(message) {
  if (process.env.GITHUB_ACTIONS) {
    console.log(`::notice title=verify-source::${String(message).replace(/%/g, '%25').replace(/\n/g, '%0A')}`);
  }
  console.log(`— ${message}`);
}
progress(`inventory: ${tracked.length} tracked files, ${textFiles.length} text files`);
const jsFiles = textFiles.filter(f => f.endsWith('.js'));
const jsonFiles = textFiles.filter(f => f.endsWith('.json'));
const javaFiles = textFiles.filter(f => f.endsWith('.java'));
const yamlFiles = textFiles.filter(f => f.endsWith('.yml') || f.endsWith('.yaml'));

// ---------------------------------------------------------------------------
// 1a. JavaScript syntax (ESM files are re-checked as modules).
// ---------------------------------------------------------------------------
for (const file of jsFiles) {
  const absolute = path.join(root, file);
  const source = read(file);
  const looksModule = /^\s*(import\s|export\s|export default)/m.test(source);
  try {
    if (looksModule) {
      const temp = path.join(require('node:os').tmpdir(), `verify-${path.basename(file)}.mjs`);
      fs.copyFileSync(absolute, temp);
      execFileSync(process.execPath, ['--check', temp], { stdio: 'pipe' });
      fs.rmSync(temp, { force: true });
    } else {
      execFileSync(process.execPath, ['--check', absolute], { stdio: 'pipe' });
    }
  } catch (error) {
    fail(`JavaScript syntax: ${file}: ${(error.stderr || error.message || '').toString().split('\n').slice(0, 3).join(' | ')}`);
  }
}

// ---------------------------------------------------------------------------
// 1b. JSON + YAML parsing.
// ---------------------------------------------------------------------------
for (const file of jsonFiles) {
  try { JSON.parse(read(file)); } catch (error) { fail(`JSON parse: ${file}: ${error.message}`); }
}
(async () => {
  if (yamlFiles.length) {
    const yaml = await import('js-yaml');
    for (const file of yamlFiles) {
      try { yaml.load(read(file)); } catch (error) { fail(`YAML parse: ${file}: ${error.message}`); }
    }
  }

  // ---------------------------------------------------------------------------
  // 1c. Java syntax via java-parser (full grammar, catches broken renames).
  // ---------------------------------------------------------------------------
  let parseJava = null;
  if (javaFiles.length) {
    const javaParser = await import('java-parser');
    parseJava = javaParser.parse;
    for (const file of javaFiles) {
      try {
        parseJava(read(file));
      } catch (error) {
        const message = error.message || String(error);
        fail(`Java syntax: ${file}: ${message.split('\n').slice(0, 3).join(' | ')}`);
      }
    }
    notes.push(`Java files parsed: ${javaFiles.length}`);
  }

  progress(`syntax: ${jsFiles.length} JS, ${jsonFiles.length} JSON, ${yamlFiles.length} YAML checked`);

  // ---------------------------------------------------------------------------
  // 1d. Runtime unit tests: legacy data migration + module load smoke test.
  // ---------------------------------------------------------------------------
  const os = require('node:os');
  const { migrateLegacyUserData, LEGACY_GAME_DIR, CURRENT_GAME_DIR } = require(path.join(root, 'src/migration.js'));
  const tmp = fs.mkdtempSync(path.join(os.tmpdir(), 'angel-migration-'));
  try {
    // Case 1: no new userData yet → the whole legacy directory is renamed over.
    const appData = path.join(tmp, 'appdata1');
    const legacy = path.join(appData, 'Luna Visuals Client');
    const current = path.join(appData, 'ANGEL VISUALS Client');
    fs.mkdirSync(path.join(legacy, LEGACY_GAME_DIR, '.minecraft'), { recursive: true });
    fs.writeFileSync(path.join(legacy, 'license.dat'), 'license-data');
    migrateLegacyUserData(appData, current);
    check(fs.existsSync(path.join(current, 'license.dat')), 'migration case 1: license.dat not carried over');
    check(!fs.existsSync(legacy), 'migration case 1: legacy directory still present');
    check(fs.existsSync(path.join(current, CURRENT_GAME_DIR, '.minecraft')), 'migration case 1: nested game folder not rebranded');

    // Case 2: new userData already exists → only missing entries are merged.
    const appData2 = path.join(tmp, 'appdata2');
    const legacy2 = path.join(appData2, 'Luna Visuals Client');
    const current2 = path.join(appData2, 'ANGEL VISUALS Client');
    fs.mkdirSync(path.join(legacy2, LEGACY_GAME_DIR, 'versions'), { recursive: true });
    fs.writeFileSync(path.join(legacy2, 'license.dat'), 'old');
    fs.mkdirSync(current2, { recursive: true });
    fs.writeFileSync(path.join(current2, 'license.dat'), 'new');
    migrateLegacyUserData(appData2, current2);
    check(fs.readFileSync(path.join(current2, 'license.dat'), 'utf8') === 'new', 'migration case 2: existing license overwritten');
    check(fs.existsSync(path.join(current2, CURRENT_GAME_DIR, 'versions')), 'migration case 2: game folder not merged');
    check(fs.existsSync(path.join(legacy2, 'license.dat')), 'migration case 2: legacy copy must remain as rollback safety');
  } catch (error) {
    fail(`migration unit test: ${error.message}`);
  } finally {
    fs.rmSync(tmp, { recursive: true, force: true });
  }
  for (const moduleFile of ['src/game-launcher.js', 'src/loader-manager.js', 'src/migration.js']) {
    try {
      delete require.cache[require.resolve(path.join(root, moduleFile))];
      require(path.join(root, moduleFile));
    } catch (error) {
      fail(`module load: ${moduleFile}: ${error.message}`);
    }
  }
  notes.push('Runtime tests: migration (2 cases) + module load smoke');
  progress('runtime: migration unit tests + module load smoke passed');

  // ---------------------------------------------------------------------------
  // 2. Branding audit with compatibility allowlist.
  // ---------------------------------------------------------------------------
  const LEGACY = /Luna Visuals|LunaVisuals|luna_visuals|luna-visuals|lunavisuals|\bLuna\b|\bLUNA\b|LUNA_|window\.luna|exposeInMainWorld\('luna'/;
  // Each entry: file (regex) -> legacy pattern (regex) that is permitted there.
  const ALLOW = [
    // Installer/update identity kept so existing installs continue to update.
    [/^package\.json$/, /com\.lunavisuals\.client/],
    // The GitHub repository is still named Luna-Visuals-commits; releases and
    // the updater resolve against it.
    [/^package\.json$/, /Luna-Visuals-commits/],
    [/^scripts\/prepare-launcher-runtime\.js$/, /Luna-Visuals-commits/],
    // Arena branch name (fixed by the platform) referenced by the CI triggers.
    [/^\.github\/workflows\/build\.yml$/, /arena\/01538015-luna-visuals-commits/],
    // Legacy environment variable accepted as a fallback.
    [/^src\/main\.js$/, /LUNA_AUTH_API_URL/],
    // Removal of the pre-rebrand auth session path.
    [/^src\/main\.js$/, /luna_visuals/],
    // Explicit migration helpers.
    [/^src\/migration\.js$/, /Luna Visuals Client|luna-visuals-client/],
    [/^src\/renderer\.js$/, /Luna Visuals|luna-visuals/],
    [/^src\/game-launcher\.js$/, /luna-visuals/],
    [/^cloudflare\/auth-worker\/wrangler\.toml\.example$/, /luna-visuals-auth/],
    [/^fabric-mod\/src\/client\/java\/com\/angelvisuals\/other\/customUser\/LicenseGate\.java$/, /luna_visuals/],
    [/^fabric-mod\/src\/client\/java\/com\/angelvisuals\/client\/AngelVisuals\.java$/, /LunaVisuals/],
    // Legacy license keys stay valid; the worker accepts both prefixes.
    [/^cloudflare\/auth-worker\/src\/index\.js$/, /LUNA/],
    // The rebranding guide and update notes intentionally list legacy identifiers.
    [/^docs\/REBRANDING\.md$/, /./],
    [/^docs\/UPDATES\.md$/, /Luna-Visuals-Client-Setup/],
    // README's rebranding section names the previous brand, repository and
    // source branch on purpose (both on the source and distribution branch).
    [/^README\.md$/, /luna/i],
    [/^fabric-mod\/README\.md$/, /luna/i],
    // This verifier itself defines the legacy-token patterns and allowlist.
    [/^scripts\/verify-source\.js$/, /./],
    // Historical porting record.
    [/^fabric-mod\/PORTING_STATUS\.md$/, /./],
  ];
  function allowed(file, matchText) {
    return ALLOW.some(([filePattern, legacyPattern]) =>
      filePattern.test(file) && legacyPattern.test(matchText));
  }
  const violations = [];
  for (const file of textFiles) {
    const source = read(file);
    LEGACY.lastIndex = 0;
    let match;
    const regex = new RegExp(LEGACY.source, 'g');
    while ((match = regex.exec(source)) !== null) {
      const from = Math.max(0, match.index - 60);
      const snippet = source.slice(from, match.index + match[0].length + 60).replace(/\s+/g, ' ');
      if (!allowed(file, snippet) && !allowed(file, match[0])) {
        violations.push(`${file}: "${match[0]}" … ${snippet.slice(0, 140)}`);
      }
      if (regex.lastIndex === match.index) regex.lastIndex++;
    }
  }
  for (const violation of violations) fail(`Legacy branding: ${violation}`);
  notes.push(`Branding audit: ${textFiles.length} text files, ${violations.length} violations`);
  progress(`branding audit: ${violations.length} violations`);

  // ---------------------------------------------------------------------------
  // 3. Contract cross-checks.
  // ---------------------------------------------------------------------------
  function check(condition, message) {
    if (!condition) fail(`Contract: ${message}`);
  }

  const buildGradle = read('fabric-mod/build.gradle');
  const packageJson = JSON.parse(read('package.json'));
  const gradleProperties = read('fabric-mod/gradle.properties');
  check(packageJson.version === packageJson.fabricModVersion, `package.json version ${packageJson.version} != fabricModVersion ${packageJson.fabricModVersion}`);
  check(gradleProperties.includes(`mod_version=${packageJson.version}`), `gradle.properties mod_version != ${packageJson.version}`);
  const archivesName = (buildGradle.match(/archivesName = '([^']+)'/) || [])[1];
  check(archivesName === 'angel-visuals-fabric', `archivesName is "${archivesName}"`);
  const artifactName = packageJson.build?.win?.artifactName || '';
  check(artifactName.startsWith('Angel-Visuals-Client-Setup-'), `installer artifactName is "${artifactName}"`);

  // Two tree modes exist: the Arena branch holds readable sources; `main`
  // holds the obfuscated distribution (launcher sources obfuscated in place,
  // Fabric Java sources absent — the mod ships as an obfuscated JAR in
  // Releases). Plain-string contracts can only be asserted on sources.
  const sourceMode = exists('fabric-mod/src/client/java');
  notes.push(`Tree mode: ${sourceMode ? 'source' : 'obfuscated distribution'}`);

  if (sourceMode) {
    const metadata = JSON.parse(read('fabric-mod/src/main/resources/fabric.mod.json'));
    check(metadata.id === 'angel_visuals', `fabric.mod.json id is "${metadata.id}", expected angel_visuals`);
    const entrypoint = metadata.entrypoints?.main?.[0];
    check(entrypoint === 'com.angelvisuals.client.AngelVisuals', `entrypoint is "${entrypoint}"`);
    check(exists(`fabric-mod/src/client/java/${String(entrypoint).replaceAll('.', '/')}.java`), 'entrypoint source file missing');

    const mixinConfigFile = `fabric-mod/src/main/resources/${metadata.mixins?.[0]}`;
    check(exists(mixinConfigFile), `mixin config ${metadata.mixins?.[0]} missing`);
    const mixinConfig = JSON.parse(read(mixinConfigFile));
    const mixinPackageDir = `fabric-mod/src/client/java/${mixinConfig.package.replaceAll('.', '/')}`;
    const mixinClasses = [...(mixinConfig.mixins || []), ...(mixinConfig.client || [])];
    for (const mixinClass of mixinClasses) {
      check(exists(`${mixinPackageDir}/${mixinClass.replaceAll('.', '/')}.java`), `mixin source missing: ${mixinClass}`);
    }
    notes.push(`Mixin contracts checked: ${mixinClasses.length}`);

    const widenerFile = `fabric-mod/src/main/resources/${metadata.accessWidener}`;
    check(exists(widenerFile), `access widener ${metadata.accessWidener} missing`);
    check(buildGradle.includes(`accessWidenerPath = file('src/main/resources/${metadata.accessWidener}')`), 'build.gradle accessWidenerPath mismatch');
    check(buildGradle.includes(`'${metadata.id}'`), 'build.gradle loom mod id mismatch');

    const jarBase = 'angel-visuals-fabric';
    for (const file of ['scripts/prepare-launcher-runtime.js', 'src/game-launcher.js', '.github/workflows/build.yml', 'package.json']) {
      check(read(file).includes(jarBase), `${file} does not reference ${jarBase}`);
    }
    check(read('scripts/prepare-launcher-runtime.js').includes(`metadata.id !== '${metadata.id}'`), 'prepare script mod id mismatch');
    check(read('src/game-launcher.js').includes(`metadata.id !== '${metadata.id}'`), 'game-launcher mod id mismatch');
    check(read('scripts/verify-obfuscation.js').includes('com/angelvisuals/'), 'verify-obfuscation leaked-name list not rebranded');

    // Launcher-internal identifiers must stay aligned across processes.
    const launchId = 'angel-visuals-1.21.11';
    for (const file of ['src/main.js', 'src/renderer.js', 'src/game-launcher.js']) {
      check(read(file).includes(`'${launchId}'`), `${file} missing launch id ${launchId}`);
    }
    check(read('src/preload.js').includes("exposeInMainWorld('angel'"), 'preload bridge name mismatch');
    check(read('src/renderer.js').includes('window.angel'), 'renderer bridge name mismatch');

    check(read('.github/workflows/build.yml').includes('Angel-Visuals-Client-Setup-'), 'workflow installer pattern mismatch');
  } else {
    // Obfuscated distribution mode: the staged launcher must really be
    // obfuscated, and the mod JAR must be wired through the packaging config.
    for (const file of ['src/main.js', 'src/renderer.js', 'src/game-launcher.js', 'scripts/prepare-launcher-runtime.js']) {
      check(/_0x[0-9a-f]{4,}/.test(read(file)), `${file} does not look obfuscated`);
    }
    check(JSON.stringify(packageJson.build?.extraResources || []).includes('angel-visuals-fabric.jar'), 'extraResources missing angel-visuals-fabric.jar');
    check(!exists('fabric-mod/src'), 'fabric sources must not ship on the distribution branch');
  }

  // ---------------------------------------------------------------------------
  // Report (also emits GitHub Actions annotations so CI failures are readable
  // without downloading raw job logs).
  // ---------------------------------------------------------------------------
  const annotation = (level, title, message) => {
    const safe = String(message).replace(/%/g, '%25').replace(/\r/g, '%0D').replace(/\n/g, '%0A');
    console.log(`::${level} title=${title}::${safe}`);
  };
  for (const note of notes) console.log(`• ${note}`);
  if (process.env.GITHUB_STEP_SUMMARY) {
    fs.appendFileSync(process.env.GITHUB_STEP_SUMMARY,
      `### verify-source\n\n${failures.length ? failures.map(f => `- ❌ ${f}`).join('\n') : '- ✅ all checks passed'}\n\n${notes.map(n => `- ${n}`).join('\n')}\n`);
  }
  if (failures.length) {
    console.error(`\nverify-source: ${failures.length} failure(s):`);
    for (const failure of failures) console.error(`  ✗ ${failure}`);
    for (const failure of failures.slice(0, 20)) annotation('error', 'verify-source', failure);
    process.exit(1);
  }
  console.log(`verify-source: OK (${jsFiles.length} JS, ${javaFiles.length} Java, ${jsonFiles.length} JSON, ${yamlFiles.length} YAML files checked)`);
})().catch(error => {
  console.error('verify-source crashed:', error);
  const message = (error && error.stack) || String(error);
  console.log(`::error title=verify-source crashed::${String(message).replace(/%/g, '%25').replace(/\r/g, '%0D').replace(/\n/g, '%0A')}`);
  process.exit(1);
});
