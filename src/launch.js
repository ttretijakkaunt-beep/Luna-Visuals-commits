const { app } = require('electron');
const path = require('node:path');
const fs = require('node:fs');
const https = require('node:https');
const crypto = require('node:crypto');
const { spawn, execFileSync } = require('node:child_process');
const AdmZip = require('adm-zip');

const MANIFEST_URL  = 'https://piston-meta.mojang.com/mc/game/version_manifest_v2.json';
const RESOURCES_URL = 'https://resources.download.minecraft.net';
const ROOT         = path.join(app.getPath('userData'), 'Luna Visuals Client');
const VERSIONS_DIR = path.join(ROOT, 'versions');
const LIBS_DIR     = path.join(ROOT, 'libraries');
const ASSETS_DIR   = path.join(ROOT, 'assets');
const GAME_DIR     = path.join(ROOT, 'game');
const OS_NAME = process.platform === 'win32' ? 'windows'
              : process.platform === 'darwin' ? 'osx' : 'linux';

function getJson(url) {
  return new Promise((resolve, reject) => {
    https.get(url, { headers: { 'User-Agent': 'LunaVisualsClient/0.1' } }, response => {
      if (response.statusCode >= 300 && response.statusCode < 400 && response.headers.location) {
        response.resume();
        return resolve(getJson(response.headers.location));
      }
      if (response.statusCode !== 200) { response.resume(); return reject(new Error(`HTTP ${response.statusCode}`)); }
      let data = '';
      response.setEncoding('utf8');
      response.on('data', chunk => data += chunk);
      response.on('end', () => { try { resolve(JSON.parse(data)); } catch { reject(new Error('Bad JSON')); } });
    }).on('error', reject);
  });
}

function downloadFile(url, dest) {
  return new Promise((resolve, reject) => {
    fs.mkdirSync(path.dirname(dest), { recursive: true });
    https.get(url, { headers: { 'User-Agent': 'LunaVisualsClient/0.1' } }, response => {
      if (response.statusCode >= 300 && response.statusCode < 400 && response.headers.location) {
        response.resume();
        return resolve(downloadFile(response.headers.location, dest));
      }
      if (response.statusCode !== 200) { response.resume(); return reject(new Error(`HTTP ${response.statusCode} ${url}`)); }
      const out = fs.createWriteStream(dest);
      response.pipe(out);
      out.on('finish', () => out.close(() => resolve(dest)));
      out.on('error', err => { fs.rm(dest, { force: true }, () => reject(err)); });
    }).on('error', reject);
  });
}

async function ensure(url, dest) {
  if (fs.existsSync(dest) && fs.statSync(dest).size > 0) return dest;
  await downloadFile(url, dest);
  return dest;
}

function rulesAllow(rules) {
  if (!rules || !rules.length) return true;
  let allow = false;
  for (const r of rules) {
    const match = !r.os || r.os.name === OS_NAME;
    if (match) allow = r.action === 'allow';
  }
  return allow;
}

function offlineUUID(name) {
  const h = crypto.createHash('md5').update(`OfflinePlayer:${name}`, 'utf8').digest();
  h[6] = (h[6] & 0x0f) | 0x30;
  h[8] = (h[8] & 0x3f) | 0x80;
  const x = h.toString('hex');
  return `${x.slice(0,8)}-${x.slice(8,12)}-${x.slice(12,16)}-${x.slice(16,20)}-${x.slice(20)}`;
}

function findJava() {
  try { execFileSync('java', ['-version'], { stdio: 'ignore' }); return 'java'; } catch {}
  const candidates = [];
  if (process.platform === 'win32') {
    candidates.push(
      'C:\\Program Files\\Java\\jdk-17\\bin\\java.exe',
      'C:\\Program Files\\Java\\jre-17\\bin\\java.exe',
      'C:\\Program Files\\Eclipse Adoptium\\jdk-17\\bin\\java.exe',
      'C:\\Program Files\\AdoptOpenJDK\\jdk-17\\bin\\java.exe'
    );
  } else if (process.platform === 'darwin') {
    candidates.push('/usr/bin/java', '/Library/Java/JavaVirtualMachines/temurin-17.jdk/Contents/Home/bin/java');
  } else {
    candidates.push('/usr/bin/java', '/usr/lib/jvm/default-java/bin/java');
  }
  for (const c of candidates) if (fs.existsSync(c)) return c;
  throw new Error('Java не найдена. Установи JDK 17 или новее (для старых версий — Java 8).');
}

async function ensureVersion(versionId) {
  const manifest = await getJson(MANIFEST_URL);
  const entry = manifest.versions.find(v => v.id === versionId && v.type === 'release');
  if (!entry) throw new Error(`Версия ${versionId} не найдена`);

  const meta = await getJson(entry.url);
  const versionDir = path.join(VERSIONS_DIR, versionId);
  fs.mkdirSync(versionDir, { recursive: true });

  const clientJar = path.join(versionDir, `${versionId}.jar`);
  await ensure(meta.downloads.client.url, clientJar);

  const classpath = [];
  const natives = [];
  for (const lib of meta.libraries || []) {
    if (!rulesAllow(lib.rules)) continue;
    const art = lib.downloads?.artifact;
    if (art) {
      const dest = path.join(LIBS_DIR, art.path);
      await ensure(art.url, dest);
      classpath.push(dest);
    }
    if (lib.natives) {
      const key = lib.natives[OS_NAME];
      if (key) {
        const cls = key.replace('${arch}', process.arch === 'x64' ? '64' : '32');
        const nat = lib.downloads?.classifiers?.[cls];
        if (nat) {
          const dest = path.join(LIBS_DIR, nat.path);
          await ensure(nat.url, dest);
          natives.push({ jar: dest, extract: lib.extract });
        }
      }
    }
  }

  const nativesDir = path.join(versionDir, 'natives');
  fs.rmSync(nativesDir, { recursive: true, force: true });
  fs.mkdirSync(nativesDir, { recursive: true });
  for (const { jar, extract } of natives) {
    const zip = new AdmZip(jar);
    const exclude = new Set((extract?.exclude || []).map(s => s.toLowerCase()));
    for (const e of zip.getEntries()) {
      if (e.isDirectory) continue;
      const low = e.entryName.toLowerCase();
      if (low.startsWith('meta-inf/') || exclude.has(low)) continue;
      if (!/\.(dll|so|dylib|jnilib)$/i.test(e.entryName)) continue;
      fs.writeFileSync(path.join(nativesDir, path.basename(e.entryName)), e.getData());
    }
  }

  const idxPath = path.join(ASSETS_DIR, 'indexes', `${meta.assetIndex.id}.json`);
  await ensure(meta.assetIndex.url, idxPath);
  const idx = JSON.parse(fs.readFileSync(idxPath, 'utf8'));
  const jobs = [];
  for (const obj of Object.values(idx.objects || {})) {
    const sub = obj.hash.slice(0, 2);
    const dest = path.join(ASSETS_DIR, 'objects', sub, obj.hash);
    if (!fs.existsSync(dest)) jobs.push({ url: `${RESOURCES_URL}/${sub}/${obj.hash}`, dest });
  }
  let i = 0;
  await Promise.all(Array.from({ length: 16 }, async () => {
    while (i < jobs.length) {
      const j = jobs[i++];
      try { await downloadFile(j.url, j.dest); } catch (e) { console.warn('asset:', e.message); }
    }
  }));

  classpath.push(clientJar);
  return { meta, classpath, nativesDir, assetIndexId: meta.assetIndex.id };
}

async function launchOffline(versionId, username) {
  if (!/^[A-Za-z0-9_]{3,16}$/.test(username || '')) {
    return { ok: false, error: 'Ник: 3–16 символов, только A–Z, a–z, 0–9, _' };
  }
  const { meta, classpath, nativesDir, assetIndexId } = await ensureVersion(versionId);
  fs.mkdirSync(GAME_DIR, { recursive: true });

  const uuid = offlineUUID(username);
  const uuidNoDash = uuid.replace(/-/g, '');
  const token = '0';

  const rep = {
    '${auth_player_name}': username,
    '${auth_uuid}': uuidNoDash,
    '${auth_access_token}': token,
    '${auth_session}': `token:${token}:${uuidNoDash}`,
    '${user_properties}': '{}',
    '${user_type}': 'legacy',
    '${version_name}': meta.id,
    '${version_type}': 'release',
    '${game_directory}': GAME_DIR,
    '${assets_root}': ASSETS_DIR,
    '${assets_index_name}': assetIndexId,
    '${natives_directory}': nativesDir,
    '${launcher_name}': 'LunaVisuals',
    '${launcher_version}': '1.0',
    '${classpath}': classpath.join(path.delimiter),
    '${classpath_separator}': path.delimiter,
    '${library_directory}': LIBS_DIR,
    '${clientid}': '',
    '${auth_xuid}': '',
    '${resolution_width}': '854',
    '${resolution_height}': '480'
  };
  const sub = s => s.replace(/\$\{[^}]+\}/g, m => rep[m] ?? '');
  const pick = arr => (arr || [])
    .filter(a => typeof a === 'string' || !a.rules || rulesAllow(a.rules))
    .map(a => typeof a === 'string' ? a : (a.value ?? ''));

  let gameArgs, jvmArgs;
  if (Array.isArray(meta.arguments?.game)) {
    gameArgs = pick(meta.arguments.game).map(sub);
    jvmArgs  = pick(meta.arguments.jvm || []).map(sub);
  } else {
    gameArgs = (meta.minecraftArguments || '').split(' ').map(sub);
    jvmArgs  = [];
  }

  const hasCp = jvmArgs.some(a => a === '-cp' || a === '-classpath');
  const args = [
    '-Xmx2G',
    ...jvmArgs,
    ...(hasCp ? [] : ['-cp', classpath.join(path.delimiter)]),
    meta.mainClass,
    ...gameArgs
  ].filter(Boolean);

  if (!args.some(a => a.startsWith('-Dlog4j2.formatMsgNoLookups'))) {
    args.unshift('-Dlog4j2.formatMsgNoLookups=true');
  }

  const java = findJava();
  const child = spawn(java, args, { cwd: GAME_DIR, stdio: 'inherit' });
  child.on('exit', code => console.log('Minecraft exited with', code));
  child.on('error', err => console.error('spawn error:', err));

  return { ok: true, pid: child.pid };
}

module.exports = { launchOffline };
