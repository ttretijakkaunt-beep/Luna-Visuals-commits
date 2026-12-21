const fs = require('node:fs');
const path = require('node:path');
const https = require('node:https');
const crypto = require('node:crypto');
const AdmZip = require('adm-zip');
const packageInfo = require('../package.json');

const root = path.resolve(__dirname, '..');
const bundleDir = path.join(root, 'build-assets');
const modVersion = packageInfo.fabricModVersion;
const modName = `angel-visuals-fabric-${modVersion}.jar`;
const apiVersion = packageInfo.fabricApiVersion;
const loaderVersion = readGradleProperty('loader_version');
const gameVersion = '1.21.11';
const modUrl = `https://github.com/ttretijakkaunt-beep/Luna-Visuals-commits/releases/download/v${packageInfo.version}/${modName}`;
const apiUrl = `https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/${encodeURIComponent(apiVersion)}/fabric-api-${encodeURIComponent(apiVersion)}.jar`;
const fabricProfileUrl = `https://meta.fabricmc.net/v2/versions/loader/${gameVersion}/${loaderVersion}/profile/json`;

function readGradleProperty(name) {
  const properties = fs.readFileSync(path.join(root, 'fabric-mod', 'gradle.properties'), 'utf8');
  const match = properties.match(new RegExp(`^${name}=(.+)$`, 'm'));
  if (!match) throw new Error(`Missing ${name} in fabric-mod/gradle.properties`);
  return match[1].trim();
}

function validateJar(file, type) {
  const archive = new AdmZip(file);
  const entry = archive.getEntry('fabric.mod.json');
  if (!entry) throw new Error(`${path.basename(file)} does not contain fabric.mod.json`);
  const metadata = JSON.parse(entry.getData().toString('utf8'));
  if (type === 'mod') {
    if (metadata.id !== 'angel_visuals' || metadata.version !== modVersion || metadata.depends?.minecraft !== '~1.21.11') {
      throw new Error(`ANGEL VISUALS JAR does not match version ${modVersion} for Minecraft 1.21.11`);
    }
  } else if (metadata.id !== 'fabric-api' || metadata.version !== apiVersion) {
    throw new Error('Downloaded Fabric API JAR failed validation');
  }
}

function request(url, redirects = 0) {
  if (redirects > 8) return Promise.reject(new Error('Too many redirects while downloading launcher runtime files'));
  return new Promise((resolve, reject) => {
    const req = https.get(url, { headers: { 'User-Agent': 'AngelVisualsClient/0.1' } }, response => {
      if (response.statusCode >= 300 && response.statusCode < 400 && response.headers.location) {
        response.resume();
        return resolve(request(new URL(response.headers.location, url).href, redirects + 1));
      }
      if (response.statusCode !== 200) {
        response.resume();
        return reject(new Error(`Runtime request failed with HTTP ${response.statusCode}: ${url}`));
      }
      const chunks = [];
      response.on('data', chunk => chunks.push(chunk));
      response.on('end', () => resolve(Buffer.concat(chunks)));
    });
    req.setTimeout(45000, () => req.destroy(new Error(`Timed out requesting ${url}`)));
    req.on('error', reject);
  });
}

async function fetchToFile(url, target) {
  const data = await request(url);
  await fs.promises.mkdir(path.dirname(target), { recursive: true });
  await fs.promises.writeFile(target, data);
}

async function stageFile({ localCandidates, url, destination, type }) {
  for (const candidate of localCandidates) {
    if (!fs.existsSync(candidate)) continue;
    try {
      validateJar(candidate, type);
      if (path.resolve(candidate) !== path.resolve(destination)) await fs.promises.copyFile(candidate, destination);
      return;
    } catch {}
  }

  const temporary = `${destination}.download`;
  await fs.promises.rm(temporary, { force: true });
  try {
    await fetchToFile(url, temporary);
    validateJar(temporary, type);
    await fs.promises.rm(destination, { force: true });
    await fs.promises.rename(temporary, destination);
  } catch (error) {
    await fs.promises.rm(temporary, { force: true }).catch(() => {});
    throw error;
  }
}

function safeBundlePath(relative) {
  const target = path.resolve(bundleDir, 'fabric-libraries', relative);
  const base = path.resolve(bundleDir, 'fabric-libraries') + path.sep;
  if (!target.startsWith(base)) throw new Error('Invalid Fabric library path');
  return target;
}

function fabricArtifact(library) {
  if (library.downloads?.artifact?.path && library.downloads?.artifact?.url) return library.downloads.artifact;
  if (typeof library.name !== 'string') return null;
  const match = library.name.match(/^([^:]+):([^:]+):([^:]+)(?::([^@]+))?(?:@(.+))?$/);
  if (!match) return null;
  const [, group, artifact, version, classifier, extension = 'jar'] = match;
  const fileName = `${artifact}-${version}${classifier ? `-${classifier}` : ''}.${extension}`;
  const relative = `${group.replaceAll('.', '/')}/${artifact}/${version}/${fileName}`;
  const base = library.url || 'https://libraries.minecraft.net/';
  return { path: relative, url: new URL(relative, base.endsWith('/') ? base : `${base}/`).href };
}

async function ensureFabricProfile() {
  const profile = JSON.parse((await request(fabricProfileUrl)).toString('utf8'));
  if (!profile?.id || !Array.isArray(profile.libraries) || !profile.mainClass) {
    throw new Error('Fabric Meta returned an incomplete 1.21.11 profile');
  }
  profile.inheritsFrom = gameVersion;
  for (const library of profile.libraries) {
    const artifact = fabricArtifact(library);
    if (!artifact?.path || !artifact.url) continue;
    const target = safeBundlePath(artifact.path);
    let valid = false;
    try {
      valid = fs.existsSync(target) && (!artifact.sha1 || crypto.createHash('sha1').update(await fs.promises.readFile(target)).digest('hex') === artifact.sha1);
    } catch {}
    if (!valid) {
      const temporary = `${target}.download`;
      await fs.promises.rm(temporary, { force: true });
      await fetchToFile(artifact.url, temporary);
      const bytes = await fs.promises.readFile(temporary);
      const actual = crypto.createHash('sha1').update(bytes).digest('hex');
      if (artifact.sha1 && actual !== artifact.sha1) {
        await fs.promises.rm(temporary, { force: true });
        throw new Error(`Fabric library checksum mismatch: ${artifact.path}`);
      }
      await fs.promises.rm(target, { force: true });
      await fs.promises.rename(temporary, target);
      artifact.sha1 = actual;
      artifact.size = bytes.length;
    }
    library.downloads = { ...(library.downloads || {}), artifact };
  }
  await fs.promises.writeFile(path.join(bundleDir, 'fabric-profile.json'), JSON.stringify(profile, null, 2));
}

async function main() {
  await fs.promises.mkdir(bundleDir, { recursive: true });
  await stageFile({
    localCandidates: [
      path.join(root, 'fabric-mod', 'build', 'obfuscated-libs', modName),
      path.join(root, 'fabric-mod', 'build', 'libs', modName),
      path.join(bundleDir, 'angel-visuals-fabric.jar')
    ],
    url: modUrl,
    destination: path.join(bundleDir, 'angel-visuals-fabric.jar'),
    type: 'mod'
  });
  await stageFile({
    localCandidates: [
      path.join(root, 'fabric-mod', 'build', 'launcher-runtime', 'fabric-api.jar'),
      path.join(bundleDir, 'fabric-api.jar')
    ],
    url: apiUrl,
    destination: path.join(bundleDir, 'fabric-api.jar'),
    type: 'api'
  });
  await ensureFabricProfile();
  const fabricLibrariesDir = path.join(bundleDir, 'fabric-libraries');
  const libraryFiles = await fs.promises.readdir(fabricLibrariesDir, { recursive: true }).catch(() => []);
  if (!libraryFiles.some(file => String(file).endsWith('.jar'))) {
    throw new Error('Fabric runtime profile contains no staged libraries');
  }
  console.log(`Bundled and validated ANGEL VISUALS, Fabric API, Fabric profile, and ${libraryFiles.filter(file => String(file).endsWith('.jar')).length} Fabric libraries.`);
}

main().catch(error => {
  console.error(`Could not prepare embedded Minecraft visuals: ${error.message}`);
  process.exitCode = 1;
});
