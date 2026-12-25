const https = require('node:https');
const fs = require('node:fs');
const path = require('node:path');
const { spawn, execFile } = require('node:child_process');
const { promisify } = require('node:util');
const packageInfo = require('../package.json');
const AdmZip = require('adm-zip');
const ANGEL_MOD_VERSION = packageInfo.fabricModVersion;
const ANGEL_MOD_MC_VERSION = '1.21.11';
const ANGEL_PROFILE_ID = 'angel-visuals-1.21.11';
const FABRIC_API_VERSION = packageInfo.fabricApiVersion;
const execFileAsync = promisify(execFile);

const MANIFEST_URL = 'https://piston-meta.mojang.com/mc/game/version_manifest_v2.json';
const safeJoin = (root, relative) => {
  const target = path.resolve(root, ...relative.split('/'));
  if (target !== root && !target.startsWith(root + path.sep)) throw new Error('Некорректный путь из метаданных Minecraft.');
  return target;
};
function getJson(url) {
  return new Promise((resolve, reject) => {
    https.get(url, { headers: { 'User-Agent': 'AngelVisualsClient/0.1' } }, response => {
      if (response.statusCode >= 300 && response.statusCode < 400 && response.headers.location) {
        response.resume(); return resolve(getJson(response.headers.location));
      }
      if (response.statusCode !== 200) { response.resume(); return reject(new Error(`Mojang вернул HTTP ${response.statusCode}.`)); }
      let raw = ''; response.setEncoding('utf8'); response.on('data', chunk => raw += chunk);
      response.on('end', () => { try { resolve(JSON.parse(raw)); } catch { reject(new Error('Не удалось прочитать метаданные Minecraft.')); } });
    }).on('error', reject);
  });
}
function sha1(file) {
  const crypto = require('node:crypto');
  return new Promise((resolve, reject) => {
    const hash = crypto.createHash('sha1');
    const stream = fs.createReadStream(file);
    stream.on('data', data => hash.update(data)); stream.on('error', reject); stream.on('end', () => resolve(hash.digest('hex')));
  });
}
async function download(url, target, expectedSha1) {
  await fs.promises.mkdir(path.dirname(target), { recursive: true });
  if (fs.existsSync(target) && (!expectedSha1 || await sha1(target) === expectedSha1)) return;
  await fs.promises.rm(target, { force: true });
  await new Promise((resolve, reject) => {
    const request = https.get(url, { headers: { 'User-Agent': 'AngelVisualsClient/0.1' } }, response => {
      if (response.statusCode >= 300 && response.statusCode < 400 && response.headers.location) {
        response.resume(); download(response.headers.location, target, expectedSha1).then(resolve, reject); return;
      }
      if (response.statusCode !== 200) { response.resume(); reject(new Error(`Загрузка файла не удалась (HTTP ${response.statusCode}).`)); return; }
      const output = fs.createWriteStream(target);
      response.pipe(output); output.on('finish', () => output.close(resolve));
      output.on('error', error => { fs.rm(target, { force: true }, () => reject(error)); });
    });
    request.on('error', reject);
  });
  if (expectedSha1 && await sha1(target) !== expectedSha1) {
    await fs.promises.rm(target, { force: true });
    throw new Error('Контрольная сумма скачанного файла не совпала с метаданными Mojang.');
  }
}
async function pool(items, limit, task) {
  let next = 0; let failure;
  await Promise.all(Array.from({ length: Math.min(limit, items.length) }, async () => {
    while (next < items.length && !failure) {
      const index = next++;
      try { await task(items[index], index); } catch (error) { failure = error; }
    }
  }));
  if (failure) throw failure;
}
function osName() { return process.platform === 'win32' ? 'windows' : process.platform === 'darwin' ? 'osx' : 'linux'; }
function osArch() { return process.arch === 'x64' ? '64' : process.arch === 'arm64' ? 'arm64' : '32'; }
const LAUNCH_FEATURES = { is_demo_user: false, has_custom_resolution: true, has_quick_plays_support: true };
function libraryAllowed(lib) {
  if (!lib.rules) return true;
  let allowed = false;
  for (const rule of lib.rules) {
    const osRule = rule.os;
    const osMatches = !osRule || ((!osRule.name || osRule.name === osName()) && (!osRule.arch || osRule.arch === (process.arch === 'x64' ? 'x86_64' : process.arch)));
    const featureMatches = !rule.features || Object.entries(rule.features).every(([key, value]) => LAUNCH_FEATURES[key] === value);
    const matches = osMatches && featureMatches;
    if (matches) allowed = rule.action === 'allow';
  }
  return allowed;
}
function substitute(value, vars) {
  return String(value).replace(/\$\{([^}]+)\}/g, (_, key) => vars[key] ?? '');
}
function selectArgs(entries, vars) {
  const result = [];
  for (const entry of entries || []) {
    if (typeof entry === 'string') { result.push(substitute(entry, vars)); continue; }
    let allowed = !entry.rules;
    for (const rule of entry.rules || []) {
      const r = rule.os;
      const osMatches = !r || ((!r.name || r.name === osName()) && (!r.arch || r.arch === (process.arch === 'x64' ? 'x86_64' : process.arch)));
      const featureMatches = !rule.features || Object.entries(rule.features).every(([key, value]) => LAUNCH_FEATURES[key] === value);
      if (osMatches && featureMatches) allowed = rule.action === 'allow';
    }
    if (allowed) for (const value of (Array.isArray(entry.value) ? entry.value : [entry.value])) result.push(substitute(value, vars));
  }
  return result;
}
function inferMavenArtifact(library) {
  const name = library.name;
  if (typeof name !== 'string') return null;
  const match = name.match(/^([^:]+):([^:]+):([^:]+)(?::([^@]+))?(?:@(.+))?$/);
  if (!match) return null;
  const [, group, artifact, version, classifier, extension = 'jar'] = match;
  const fileName = `${artifact}-${version}${classifier ? `-${classifier}` : ''}.${extension}`;
  const relative = `${group.replaceAll('.', '/')}/${artifact}/${version}/${fileName}`;
  const base = library.url || 'https://libraries.minecraft.net/';
  return { path: relative, url: new URL(relative, base.endsWith('/') ? base : `${base}/`).href };
}

async function findJava(gameDir, majorVersion) {
  const names = process.platform === 'win32' ? ['javaw.exe', 'java.exe'] : ['java'];
  const candidates = [];
  if (process.platform === 'win32') {
    const bundledRuntime = path.join(process.resourcesPath || '', 'java-runtime', 'bin');
    candidates.push(path.join(bundledRuntime, 'javaw.exe'), path.join(bundledRuntime, 'java.exe'));
    candidates.push('java.exe');
    for (const name of names) {
      candidates.push(path.join(gameDir, 'runtime', name));
      candidates.push(path.join(process.env.APPDATA || '', '.minecraft', 'runtime', name));
    }
    const runtimeRoot = path.join(process.env.APPDATA || '', '.minecraft', 'runtime');
    const walk = (dir, depth) => {
      if (depth < 0 || !fs.existsSync(dir)) return;
      let entries = []; try { entries = fs.readdirSync(dir, { withFileTypes: true }); } catch { return; }
      for (const entry of entries) {
        const full = path.join(dir, entry.name);
        if (entry.isFile() && names.includes(entry.name)) candidates.push(full);
        else if (entry.isDirectory()) walk(full, depth - 1);
      }
    };
    walk(runtimeRoot, 6);
  } else {
    candidates.push(...names);
    candidates.push(path.join(gameDir, 'runtime', 'bin', 'java'));
  }
  for (const candidate of candidates) {
    try {
      const probe = process.platform === 'win32' && path.basename(candidate).toLowerCase() === 'javaw.exe'
        ? path.join(path.dirname(candidate), 'java.exe')
        : candidate;
      const { stdout, stderr } = await execFileAsync(probe, ['-version'], { timeout: 8000, windowsHide: true });
      const match = (stdout + stderr).match(/version "(?:1\.)?(\d+)/);
      if (match && Number(match[1]) >= majorVersion) return candidate;
    } catch {}
  }
  throw new Error(`Не найдена Java ${majorVersion} или новее. Установи Java ${majorVersion} и повтори запуск.`);
}
function emit(sender, payload) { if (sender && !sender.isDestroyed()) sender.send('game:progress', payload); }

// Remove only artifacts positively identified as the old client profile. Never touch worlds,
// screenshots, user configs, unrelated mods, or arbitrary folders from the game directory.
async function removeObsoleteClientFiles(gameDir, sender) {
  let removed = 0;
  const modsDir = path.join(gameDir, 'mods');
  try {
    for (const entry of await fs.promises.readdir(modsDir, { withFileTypes: true })) {
      if (!entry.isFile() || !/\\.jar$/i.test(entry.name)) continue;
      const file = path.join(modsDir, entry.name);
      let oldClientJar = /^luna[-_]visuals[-_]fabric(?:[-_].*)?\\.jar$/i.test(entry.name);
      if (!oldClientJar) {
        try {
          const metadataEntry = new AdmZip(file).getEntry('fabric.mod.json');
          if (metadataEntry) oldClientJar = JSON.parse(metadataEntry.getData().toString('utf8')).id === 'luna_visuals';
        } catch {}
      }
      if (oldClientJar) {
        await fs.promises.rm(file, { force: true });
        removed++;
      }
    }
  } catch (error) { if (error.code !== 'ENOENT') throw error; }

  const versionsDir = path.join(gameDir, 'versions');
  try {
    for (const entry of await fs.promises.readdir(versionsDir, { withFileTypes: true })) {
      if (!entry.isDirectory() || !/^luna-visuals-\\d+\\.\\d+(?:[.\\w-]*)$/i.test(entry.name)) continue;
      const profileDir = path.join(versionsDir, entry.name);
      const profileFile = path.join(profileDir, `${entry.name}.json`);
      let isLegacyClientProfile = false;
      try {
        const profile = JSON.parse(await fs.promises.readFile(profileFile, 'utf8'));
        isLegacyClientProfile = profile.id === entry.name
          && typeof profile.inheritsFrom === 'string'
          && Array.isArray(profile.libraries)
          && profile.libraries.some(lib => String(lib.name || '').startsWith('net.fabricmc:fabric-loader:'));
      } catch {}
      if (!isLegacyClientProfile) continue;
      await fs.promises.rm(profileDir, { recursive: true, force: true });
      await fs.promises.rm(path.join(versionsDir, `${entry.name}-natives`), { recursive: true, force: true });
      removed++;
    }
  } catch (error) { if (error.code !== 'ENOENT') throw error; }

  if (removed) emit(sender, { stage: 'cleanup', message: `Удалены устаревшие файлы старого Luna-клиента: ${removed}.` });
  return removed;
}

function readAngelModInfo(file) {
  const archive = new AdmZip(file);
  const entry = archive.getEntry('fabric.mod.json');
  if (!entry) throw new Error('В JAR отсутствует fabric.mod.json.');
  const metadata = JSON.parse(entry.getData().toString('utf8'));
  if (metadata.id !== 'angel_visuals') throw new Error('JAR не является модом Angel Visuals.');
  if (metadata.version !== ANGEL_MOD_VERSION) {
    throw new Error(`Версия мода в JAR (${metadata.version}) не совпадает с ожидаемой (${ANGEL_MOD_VERSION}).`);
  }
  if (metadata.depends?.minecraft !== '~1.21.11') {
    throw new Error(`Мод в JAR предназначен для Minecraft ${metadata.depends?.minecraft || 'неизвестной версии'}, ожидается 1.21.11.`);
  }
  return metadata;
}

async function installAngelMod(gameDir) {
  const fileName = `angel-visuals-fabric-${ANGEL_MOD_VERSION}.jar`;
  const expectedPath = path.join(gameDir, 'mods', fileName);
  const localPath = path.resolve(__dirname, '..', 'fabric-mod', 'build', 'libs', fileName);
  const stagedPath = path.resolve(__dirname, '..', 'build-assets', 'angel-visuals-fabric.jar');
  const bundledPath = path.join(process.resourcesPath || '', 'angel-visuals-fabric.jar');
  await fs.promises.mkdir(path.dirname(expectedPath), { recursive: true });

  let localJar = '';
  for (const candidate of [bundledPath, stagedPath, localPath]) {
    if (!candidate || !fs.existsSync(candidate)) continue;
    try { readAngelModInfo(candidate); localJar = candidate; break; } catch {}
  }

  let cachedJarValid = false;
  if (fs.existsSync(expectedPath)) {
    try { readAngelModInfo(expectedPath); cachedJarValid = true; } catch {}
  }

  const stagingPath = `${expectedPath}.download`;
  await fs.promises.rm(stagingPath, { force: true });
  try {
    if (localJar) {
      await fs.promises.copyFile(localJar, stagingPath);
    } else {
      throw new Error('В комплекте лаунчера отсутствует встроенный JAR визуалов. Переустанови или обнови Angel Visuals Client.');
    }
    readAngelModInfo(stagingPath);
    await fs.promises.rm(expectedPath, { force: true });
    await fs.promises.rename(stagingPath, expectedPath);
    for (const entry of await fs.promises.readdir(path.dirname(expectedPath), { withFileTypes: true })) {
      if (entry.isFile() && /^angel-visuals-fabric-.*\.jar$/i.test(entry.name) && entry.name !== fileName) {
        await fs.promises.rm(path.join(path.dirname(expectedPath), entry.name), { force: true });
      }
    }
    return expectedPath;
  } catch (error) {
    await fs.promises.rm(stagingPath, { force: true }).catch(() => {});
    if (cachedJarValid && !localJar) return expectedPath;
    throw new Error(`Не удалось установить или проверить JAR Angel Visuals: ${error.message}`);
  }
}

async function ensureBundledFabricApi(gameDir) {
  const fileName = `fabric-api-${FABRIC_API_VERSION}.jar`;
  const libraryPath = path.join(
    gameDir, 'libraries', 'net', 'fabricmc', 'fabric-api', 'fabric-api', FABRIC_API_VERSION, fileName
  );
  const modsDir = path.join(gameDir, 'mods');
  const modPath = path.join(modsDir, fileName);
  const candidates = [
    path.join(process.resourcesPath || '', 'fabric-api.jar'),
    path.resolve(__dirname, '..', 'build-assets', 'fabric-api.jar'),
    libraryPath,
    modPath
  ];
  const valid = file => {
    const archive = new AdmZip(file);
    const entry = archive.getEntry('fabric.mod.json');
    if (!entry) return false;
    const metadata = JSON.parse(entry.getData().toString('utf8'));
    return metadata.id === 'fabric-api' && metadata.version === FABRIC_API_VERSION;
  };
  let source = '';
  for (const candidate of candidates) {
    if (!fs.existsSync(candidate)) continue;
    try { if (valid(candidate)) { source = candidate; break; } } catch {}
  }
  if (!source) throw new Error('В комплекте лаунчера отсутствует или повреждён Fabric API. Переустанови или обнови Angel Visuals Client.');

  await fs.promises.mkdir(path.dirname(libraryPath), { recursive: true });
  await fs.promises.mkdir(modsDir, { recursive: true });
  for (const target of [libraryPath, modPath]) {
    let current = false;
    if (fs.existsSync(target)) { try { current = valid(target); } catch {} }
    if (!current && path.resolve(target) !== path.resolve(source)) await fs.promises.copyFile(source, target);
  }
  for (const entry of await fs.promises.readdir(modsDir, { withFileTypes: true })) {
    if (entry.isFile() && /^fabric-api-.*\.jar$/i.test(entry.name) && entry.name !== fileName) {
      await fs.promises.rm(path.join(modsDir, entry.name), { force: true });
    }
  }
  return modPath;
}

async function ensureBundledFabricProfile(gameDir) {
  const profileResources = [
    path.join(process.resourcesPath || '', 'fabric-profile.json'),
    path.resolve(__dirname, '..', 'build-assets', 'fabric-profile.json')
  ];
  let sourceProfilePath = profileResources.find(file => fs.existsSync(file));
  if (!sourceProfilePath) throw new Error('В комплекте лаунчера отсутствует профиль Fabric 1.21.11. Переустанови или обнови Angel Visuals Client.');

  const profile = JSON.parse(await fs.promises.readFile(sourceProfilePath, 'utf8'));
  if (!profile.id || !profile.mainClass || !Array.isArray(profile.libraries)) {
    throw new Error('Встроенный профиль Fabric повреждён. Переустанови Angel Visuals Client.');
  }
  profile.inheritsFrom = ANGEL_MOD_MC_VERSION;
  const versionDir = path.join(gameDir, 'versions', profile.id);
  const profilePath = path.join(versionDir, `${profile.id}.json`);
  await fs.promises.mkdir(versionDir, { recursive: true });

  const bundledLibraries = [
    path.join(process.resourcesPath || '', 'fabric-libraries'),
    path.resolve(__dirname, '..', 'build-assets', 'fabric-libraries')
  ].find(directory => fs.existsSync(directory)) || '';

  const librariesRoot = path.join(gameDir, 'libraries');
  for (const library of profile.libraries) {
    const artifact = library.downloads?.artifact || inferMavenArtifact(library);
    if (!artifact?.path) continue;
    const installed = safeJoin(librariesRoot, artifact.path);
    const bundled = bundledLibraries ? safeJoin(bundledLibraries, artifact.path) : '';
    const expectedHash = artifact.sha1;
    const installedIsCurrent = fs.existsSync(installed)
      && (!expectedHash || await sha1(installed) === expectedHash);
    if (installedIsCurrent) continue;
    await fs.promises.mkdir(path.dirname(installed), { recursive: true });
    if (bundled && fs.existsSync(bundled)) {
      await fs.promises.copyFile(bundled, installed);
    } else if (artifact.url) {
      await download(artifact.url, installed, expectedHash);
    } else {
      throw new Error(`Не удалось восстановить библиотеку Fabric: ${artifact.path}`);
    }
    if (expectedHash && await sha1(installed) !== expectedHash) {
      await fs.promises.rm(installed, { force: true });
      throw new Error(`Контрольная сумма библиотеки Fabric не совпала: ${artifact.path}`);
    }
  }

  await ensureBundledFabricApi(gameDir);
  await fs.promises.writeFile(profilePath, JSON.stringify(profile, null, 2));
  return profile.id;
}

async function prepareAngelVisuals(gameDir, sender) {
  emit(sender, { stage: 'visuals', message: 'Проверяем встроенный профиль Angel Visuals…' });
  try {
    const profileId = await ensureBundledFabricProfile(gameDir);
    await installAngelMod(gameDir);
    return profileId;
  } catch (error) {
    throw new Error(`Не удалось подготовить Angel Visuals для Minecraft ${ANGEL_MOD_MC_VERSION}: ${error.message}`);
  }
}

async function launchMinecraft({ app, sender, versionId, account }) {
  if (!account?.profile?.id || !account?.profile?.name) throw new Error('Не задан локальный offline-профиль.');
  account.auth ||= {};
  account.auth.minecraftAccessToken = account.auth.minecraftAccessToken || '0';
  account.auth.userType = 'legacy';
  const gameDir = path.join(app.getPath('userData'), 'Angel Visuals Client', '.minecraft');
  await removeObsoleteClientFiles(gameDir, sender);
  const manifest = await getJson(MANIFEST_URL);
  if (versionId === ANGEL_PROFILE_ID) versionId = await prepareAngelVisuals(gameDir, sender);
  let profile = null;
  if (typeof versionId === 'string' && /^(?!\.{1,2}$)[A-Za-z0-9][A-Za-z0-9._+-]{0,99}$/.test(versionId)) {
    try {
      profile = JSON.parse(await fs.promises.readFile(path.join(gameDir, 'versions', versionId, `${versionId}.json`), 'utf8'));
    } catch {}
  }
  const baseVersionId = profile?.inheritsFrom || versionId;
  const record = manifest.versions.find(v => v.id === baseVersionId && v.type === 'release');
  if (!record) throw new Error('Выбрана неизвестная версия Minecraft. Сначала установи ванильную версию или загрузчик.');
  emit(sender, { stage: 'metadata', message: profile ? `Подготавливаем ${profile.id || versionId}…` : 'Получаем метаданные версии…' });
  const baseMeta = await getJson(record.url);
  const meta = profile ? {
    ...baseMeta,
    ...profile,
    id: profile.id || versionId,
    downloads: baseMeta.downloads,
    assetIndex: profile.assetIndex || baseMeta.assetIndex,
    assets: profile.assets || baseMeta.assets,
    javaVersion: profile.javaVersion || baseMeta.javaVersion,
    libraries: [...(baseMeta.libraries || []), ...(profile.libraries || [])],
    arguments: (baseMeta.arguments || profile.arguments) ? {
      game: [...(baseMeta.arguments?.game || []), ...(profile.arguments?.game || [])],
      jvm: [...(baseMeta.arguments?.jvm || []), ...(profile.arguments?.jvm || [])]
    } : undefined,
    minecraftArguments: profile.minecraftArguments || baseMeta.minecraftArguments
  } : baseMeta;
  if (!meta.mainClass) throw new Error('В профиле загрузчика отсутствует mainClass.');
  const versionDir = path.join(gameDir, 'versions', baseVersionId);
  const jarPath = path.join(versionDir, `${baseVersionId}.jar`);
  await fs.promises.mkdir(versionDir, { recursive: true });

  emit(sender, { stage: 'client', message: 'Проверяем клиент Minecraft…' });
  await download(meta.downloads.client.url, jarPath, meta.downloads.client.sha1);

  const librariesRoot = path.join(gameDir, 'libraries');
  const nativesDir = path.join(gameDir, 'versions', `${versionId}-natives`);
  await fs.promises.mkdir(nativesDir, { recursive: true });
  const nativeJars = [];
  const libraries = (meta.libraries || []).filter(libraryAllowed);
  const libraryClasspath = new Array(libraries.length);
  emit(sender, { stage: 'libraries', message: `Загружаем библиотеки (0/${libraries.length})…`, total: libraries.length, done: 0 });
  let libraryDone = 0;
  await pool(libraries, 8, async (library, libraryIndex) => {
    const artifact = library.downloads?.artifact || inferMavenArtifact(library);
    const libraryFiles = [];
    if (artifact?.url && artifact.path) {
      const file = safeJoin(librariesRoot, artifact.path);
      try {
        await download(artifact.url, file, artifact.sha1);
      } catch (error) {
        if (library.name?.startsWith('net.fabricmc.fabric-api:fabric-api:')) {
          throw new Error(`Не удалось загрузить Fabric API для Angel Visuals. Проверь подключение к интернету: ${error.message}`);
        }
        throw error;
      }
      libraryFiles.push(file);
    }
    const classifierName = library.natives?.[osName()];
    if (classifierName && library.downloads?.classifiers) {
      const classifier = classifierName.replace('${arch}', osArch());
      const native = library.downloads.classifiers[classifier];
      if (native?.url && native.path) {
        const file = safeJoin(librariesRoot, native.path);
        await download(native.url, file, native.sha1);
        nativeJars.push(file);
      }
    }
    libraryClasspath[libraryIndex] = libraryFiles;
    libraryDone++;
    emit(sender, { stage: 'libraries', message: `Загружаем библиотеки (${libraryDone}/${libraries.length})…`, total: libraries.length, done: libraryDone });
  });
  const classpath = [...libraryClasspath.flat(), jarPath];

  emit(sender, { stage: 'assets', message: 'Проверяем игровые ресурсы…' });
  const assetIndex = meta.assetIndex;
  const assetIndexPath = path.join(gameDir, 'assets', 'indexes', `${assetIndex.id}.json`);
  await download(assetIndex.url, assetIndexPath, assetIndex.sha1);
  const index = JSON.parse(await fs.promises.readFile(assetIndexPath, 'utf8'));
  const objects = Object.values(index.objects || {});
  let assetDone = 0;
  emit(sender, { stage: 'assets', message: `Загружаем ресурсы (0/${objects.length})…`, total: objects.length, done: 0 });
  const assetObjectsRoot = path.join(gameDir, 'assets', 'objects');
  await pool(objects, 12, async object => {
    const relative = `${object.hash.slice(0, 2)}/${object.hash}`;
    await download(`https://resources.download.minecraft.net/${relative}`, safeJoin(assetObjectsRoot, relative), object.hash);
    assetDone++;
    if (assetDone % 50 === 0 || assetDone === objects.length) emit(sender, { stage: 'assets', message: `Загружаем ресурсы (${assetDone}/${objects.length})…`, total: objects.length, done: assetDone });
  });
  if (index.virtual) {
    const virtualRoot = path.join(gameDir, 'assets', 'virtual', 'legacy');
    await pool(Object.entries(index.objects || {}), 12, async ([name, object]) => {
      const source = safeJoin(assetObjectsRoot, `${object.hash.slice(0, 2)}/${object.hash}`);
      const target = safeJoin(virtualRoot, name);
      await fs.promises.mkdir(path.dirname(target), { recursive: true });
      if (!fs.existsSync(target)) {
        try { await fs.promises.link(source, target); } catch { await fs.promises.copyFile(source, target); }
      }
    });
  }

  if (nativeJars.length) {
    emit(sender, { stage: 'natives', message: 'Подготавливаем системные библиотеки…' });
    for (const jar of nativeJars) {
      if (process.platform === 'win32') {
        await execFileAsync('tar.exe', ['-xf', jar, '-C', nativesDir], { windowsHide: true, timeout: 30000 });
      } else if (process.platform === 'darwin') {
        await execFileAsync('ditto', ['-x', '-k', jar, nativesDir], { timeout: 30000 });
      } else {
        await execFileAsync('unzip', ['-o', '-q', jar, '-d', nativesDir], { timeout: 30000 });
      }
    }
  }

  let loggingConfigPath = '';
  const loggingFile = meta.logging?.client?.file;
  if (loggingFile?.url && loggingFile.id) {
    loggingConfigPath = safeJoin(path.join(gameDir, 'assets', 'log_configs'), loggingFile.id);
    await download(loggingFile.url, loggingConfigPath, loggingFile.sha1);
  }
  const majorVersion = Number(meta.javaVersion?.majorVersion || (baseVersionId.startsWith('1.21') ? 21 : baseVersionId.startsWith('1.17') || baseVersionId.startsWith('1.18') || baseVersionId.startsWith('1.19') || baseVersionId.startsWith('1.20') ? 17 : 8));
  const java = await findJava(gameDir, majorVersion);
  const a = account.auth;
  const vars = {
    auth_player_name: account.profile.name,
    version_name: versionId,
    game_directory: gameDir,
    assets_root: path.join(gameDir, 'assets'),
    assets_index_name: assetIndex.id,
    auth_uuid: account.profile.id,
    auth_access_token: a.minecraftAccessToken || '0',
    auth_session: a.minecraftAccessToken || '0',
    clientid: a.clientId || '',
    game_assets: path.join(gameDir, 'assets', 'virtual', 'legacy'),
    auth_xuid: a.xuid || '',
    user_type: 'legacy',
    version_type: meta.type || 'release',
    natives_directory: nativesDir,
    launcher_name: 'Angel Visuals Client',
    launcher_version: '0.1.0',
    classpath: classpath.join(path.delimiter),
    classpath_separator: path.delimiter,
    library_directory: librariesRoot,
    user_properties: '{}',
    path: loggingConfigPath,
    resolution_width: '1280',
    resolution_height: '720'
  };
  let gameArgs = [];
  if (meta.arguments?.game) gameArgs = selectArgs(meta.arguments.game, vars);
  else if (meta.minecraftArguments) gameArgs = meta.minecraftArguments.split(' ').map(value => substitute(value, vars));
  else throw new Error('У этой версии нет поддерживаемых аргументов запуска.');
  let jvmArgs = meta.arguments?.jvm ? selectArgs(meta.arguments.jvm, vars) : [];
  jvmArgs = jvmArgs.filter(arg => !arg.startsWith('-XstartOnFirstThread'));
  if (!jvmArgs.some(arg => arg.startsWith('-Djava.library.path='))) jvmArgs.push(`-Djava.library.path=${nativesDir}`);
  if (!jvmArgs.includes('-cp') && !jvmArgs.includes('-classpath')) jvmArgs.push('-cp', vars.classpath);
  if (!jvmArgs.some(arg => arg.startsWith('-Xmx'))) jvmArgs.push('-Xmx2G');
  jvmArgs.push(meta.mainClass);
  const args = [...jvmArgs, ...gameArgs];
  emit(sender, { stage: 'launch', message: 'Запускаем Minecraft и проверяем процесс Java…' });
  const logDir = path.join(gameDir, 'logs');
  await fs.promises.mkdir(logDir, { recursive: true });
  const stdoutPath = path.join(logDir, 'angel-launcher-stdout.log');
  const stderrPath = path.join(logDir, 'angel-launcher-stderr.log');
  const stdoutFd = fs.openSync(stdoutPath, 'w');
  const stderrFd = fs.openSync(stderrPath, 'w');
  const javaExecutable = process.platform === 'win32' && path.basename(java).toLowerCase() === 'javaw.exe'
    ? path.join(path.dirname(java), 'java.exe') : java;
  let descriptorsClosed = false;
  const closeLogDescriptors = () => {
    if (descriptorsClosed) return;
    descriptorsClosed = true;
    try { fs.closeSync(stdoutFd); } catch {}
    try { fs.closeSync(stderrFd); } catch {}
  };
  const child = spawn(javaExecutable, args, {
    cwd: gameDir,
    detached: true,
    windowsHide: true,
    stdio: ['ignore', stdoutFd, stderrFd]
  });
  return await new Promise((resolve, reject) => {
    let spawnError = null;
    child.once('error', error => {
      spawnError = error;
      closeLogDescriptors();
      emit(sender, { stage: 'error', message: `Не удалось запустить Java: ${error.message}` });
      reject(new Error(`Не удалось запустить Java: ${error.message}`));
    });
    child.once('spawn', () => {
      closeLogDescriptors();
      child.unref();
      emit(sender, { stage: 'launch', message: 'Java стартовала; проверяем, что Minecraft не завершился сразу…' });
      const startupTimer = setTimeout(() => {
        if (child.exitCode === null && child.signalCode === null) {
          emit(sender, {
            stage: 'started',
            message: `Процесс Minecraft работает. Если окно не появилось, проверь logs/angel-launcher-stderr.log.`
          });
        }
      }, 12000);
      startupTimer.unref?.();
      resolve({ ok: true, pid: child.pid, version: versionId });
    });
    child.once('close', async (code, signal) => {
      closeLogDescriptors();
      if (spawnError) return;
      if (code === 0) {
        emit(sender, { stage: 'exited', message: 'Minecraft завершился без ошибки.' });
        return;
      }
      let details = '';
      try { details = (await fs.promises.readFile(stderrPath, 'utf8')).trim().slice(-900); } catch {}
      const suffix = details ? ` Вывод Java: ${details}` : ` Подробный лог: ${stderrPath}`;
      emit(sender, { stage: 'error', message: `Minecraft завершился${code == null ? ` (сигнал ${signal || 'неизвестен'})` : ` с кодом ${code}`}.${suffix}` });
    });
  });
}

module.exports = { launchMinecraft, findJava };
