const https = require('node:https');
const fs = require('node:fs');
const path = require('node:path');
const crypto = require('node:crypto');

function request(url, responseType = 'text', redirects = 0) {
  if (redirects > 8) return Promise.reject(new Error('Слишком много перенаправлений при обращении к каталогу загрузчика.'));
  return new Promise((resolve, reject) => {
    const req = https.get(url, { headers: { 'User-Agent': 'AngelVisualsClient/0.2' } }, response => {
      if (response.statusCode >= 300 && response.statusCode < 400 && response.headers.location) {
        response.resume();
        return resolve(request(new URL(response.headers.location, url).href, responseType, redirects + 1));
      }
      if (response.statusCode !== 200) {
        response.resume();
        return reject(new Error(`Сервер загрузчика ответил HTTP ${response.statusCode}.`));
      }
      const chunks = [];
      response.on('data', chunk => chunks.push(chunk));
      response.on('end', () => {
        const buffer = Buffer.concat(chunks);
        if (responseType === 'buffer') return resolve(buffer);
        const text = buffer.toString('utf8');
        if (responseType === 'json') {
          try { return resolve(JSON.parse(text)); }
          catch { return reject(new Error('Каталог загрузчика вернул некорректный JSON.')); }
        }
        resolve(text);
      });
    });
    req.setTimeout(30000, () => req.destroy(new Error('Тайм-аут соединения с сервером загрузчика.')));
    req.on('error', reject);
  });
}

async function saveDownload(url, target, expectedSha1 = '') {
  const data = await request(url, 'buffer');
  if (expectedSha1) {
    const actual = crypto.createHash('sha1').update(data).digest('hex');
    if (actual !== expectedSha1.trim().split(/\\s+/)[0].toLowerCase()) throw new Error('Контрольная сумма установщика Forge не совпала. Загрузка удалена.');
  }
  await fs.promises.mkdir(path.dirname(target), { recursive: true });
  await fs.promises.writeFile(target, data);
  return data;
}

function checkMinecraftVersion(version) {
  if (typeof version !== 'string' || !/^\d+\.\d+(\.\d+)?$/.test(version)) throw new Error('Некорректная версия Minecraft.');
}
function checkToken(value, label) {
  const text = String(value || '');
  if (!/^[A-Za-z0-9._+-]{1,50}$/.test(text)) throw new Error(`Некорректная версия ${label}.`);
  return text;
}

async function listFabricVersions(minecraftVersion) {
  checkMinecraftVersion(minecraftVersion);
  const rows = await request(`https://meta.fabricmc.net/v2/versions/loader/${encodeURIComponent(minecraftVersion)}`, 'json');
  return rows.slice(0, 30).map(row => ({ id: row.loader.version, stable: Boolean(row.loader.stable) }));
}

async function installFabric(minecraftVersion, loaderVersion, gameDir) {
  checkMinecraftVersion(minecraftVersion);
  loaderVersion = checkToken(loaderVersion, 'Fabric');
  const profile = await request(`https://meta.fabricmc.net/v2/versions/loader/${encodeURIComponent(minecraftVersion)}/${encodeURIComponent(loaderVersion)}/profile/json`, 'json');
  if (!profile || !Array.isArray(profile.libraries) || !profile.mainClass) throw new Error('Fabric вернул неполный профиль установки.');
  profile.inheritsFrom = minecraftVersion;
  const id = checkToken(profile.id, 'профиля');
  const dir = path.join(gameDir, 'versions', id);
  await fs.promises.mkdir(dir, { recursive: true });
  await fs.promises.writeFile(path.join(dir, `${id}.json`), JSON.stringify(profile, null, 2));
  return { id, minecraftVersion, loader: 'fabric', version: loaderVersion, profilePath: path.join(dir, `${id}.json`) };
}

async function listForgeVersions(minecraftVersion) {
  checkMinecraftVersion(minecraftVersion);
  const xml = await request('https://maven.minecraftforge.net/net/minecraftforge/forge/maven-metadata.xml');
  const escaped = minecraftVersion.replaceAll('.', '\\.');
  const pattern = new RegExp(`<version>${escaped}-([^<]+)<\\/version>`, 'g');
  const versions = [...xml.matchAll(pattern)].map(match => match[1]).reverse();
  return [...new Set(versions)].slice(0, 40).map(id => ({ id, stable: !/(alpha|beta|rc)/i.test(id) }));
}

function minecraftJavaVersion(mc) {
  const [major, minor, patch = 0] = mc.split('.').map(Number);
  if (major > 1 || minor > 20 || (minor === 20 && patch >= 5)) return 21;
  if (minor >= 18 || (minor === 17 && patch >= 1)) return 17;
  return 8;
}

async function installForge(minecraftVersion, forgeVersion, gameDir, javaPath) {
  checkMinecraftVersion(minecraftVersion);
  forgeVersion = checkToken(forgeVersion, 'Forge');
  const id = `${minecraftVersion}-${forgeVersion}`;
  const fileName = `forge-${id}-installer.jar`;
  const installerPath = path.join(gameDir, 'installers', fileName);
  const url = `https://maven.minecraftforge.net/net/minecraftforge/forge/${id}/${fileName}`;
  const checksum = await request(`${url}.sha1`, 'text').catch(() => '');
  await saveDownload(url, installerPath, checksum);
  const { spawn } = require('node:child_process');
  const started = Date.now();
  await new Promise((resolve, reject) => {
    const child = spawn(javaPath, ['-jar', installerPath, '--installClient', gameDir], { cwd: gameDir, windowsHide: true, stdio: 'ignore' });
    child.once('error', reject);
    child.once('exit', code => code === 0 ? resolve() : reject(new Error(`Установщик Forge завершился с кодом ${code}. Проверь, что для Minecraft ${minecraftVersion} установлена подходящая Java.`)));
  });
  const versionsDir = path.join(gameDir, 'versions');
  const candidates = [];
  for (const entry of await fs.promises.readdir(versionsDir, { withFileTypes: true }).catch(() => [])) {
    if (!entry.isDirectory() || !entry.name.toLowerCase().includes('forge')) continue;
    const jsonPath = path.join(versionsDir, entry.name, `${entry.name}.json`);
    try {
      const profile = JSON.parse(await fs.promises.readFile(jsonPath, 'utf8'));
      if (profile.inheritsFrom === minecraftVersion && (profile.id?.includes(forgeVersion) || profile.id?.includes(`forge-${minecraftVersion}`))) {
        const stat = await fs.promises.stat(jsonPath);
        if (stat.mtimeMs >= started - 5000) candidates.push({ id: profile.id, profilePath: jsonPath, modified: stat.mtimeMs });
      }
    } catch {}
  }
  candidates.sort((a, b) => b.modified - a.modified);
  if (!candidates.length) throw new Error('Forge установщик завершился, но профиль не найден. Попробуй установить Forge вручную в папку игры Angel.');
  return { id: candidates[0].id, minecraftVersion, loader: 'forge', version: forgeVersion, profilePath: candidates[0].profilePath };
}

async function listOptiFineVersions(minecraftVersion) {
  checkMinecraftVersion(minecraftVersion);
  const html = await request('https://optifine.net/downloads');
  const found = new Set();
  for (const match of html.matchAll(/OptiFine_[A-Za-z0-9._-]+\.jar/gi)) {
    const file = match[0];
    if (file.includes(`OptiFine_${minecraftVersion}_`)) found.add(file);
  }
  return [...found].map(file => ({ id: file.replace(/\.jar$/i, ''), file, stable: true }));
}

async function downloadOptiFine(minecraftVersion, file, gameDir) {
  checkMinecraftVersion(minecraftVersion);
  if (typeof file !== 'string' || !new RegExp(`^OptiFine_${minecraftVersion.replaceAll('.', '\\.')}_[A-Za-z0-9._-]+\\.jar$`, 'i').test(file)) {
    throw new Error('OptiFine-файл не соответствует выбранной версии Minecraft.');
  }
  const target = path.join(gameDir, 'installers', file);
  const data = await saveDownload(`https://optifine.net/downloadx?f=${encodeURIComponent(file)}`, target);
  if (data.length < 4096 || data.subarray(0, 2).toString() !== 'PK') {
    await fs.promises.rm(target, { force: true });
    throw new Error('Сайт OptiFine не отдал JAR напрямую (возможно, требуется пройти страницу загрузки). Открой официальный сайт и скачай установщик вручную.');
  }
  return { path: target, file, size: data.length, minecraftVersion };
}

module.exports = { listFabricVersions, installFabric, listForgeVersions, installForge, listOptiFineVersions, downloadOptiFine, minecraftJavaVersion };
