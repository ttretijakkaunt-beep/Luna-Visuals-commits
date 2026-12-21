const { app, BrowserWindow, ipcMain, dialog, shell, safeStorage } = require('electron');
const path = require('node:path');
const fs = require('node:fs');
const https = require('node:https');
const crypto = require('node:crypto');
const { spawn } = require('node:child_process');
const { launchMinecraft, findJava } = require('./game-launcher');
const loaderManager = require('./loader-manager');
const authConfig = require('./auth-config.json');
const { setupUpdater } = require('./updater');
const { migrateLegacyUserData } = require('./migration');

const MANIFEST_URL = 'https://piston-meta.mojang.com/mc/game/version_manifest_v2.json';
let mainWindow;
let updaterController;

ipcMain.handle('app:version', () => app.getVersion());
ipcMain.handle('updates:check', async () => {
  if (!updaterController) return { state: app.isPackaged ? 'unavailable' : 'development' };
  return updaterController.check();
});
ipcMain.handle('updates:install', () => {
  if (!updaterController) throw new Error('Обновления доступны только в установленной версии лаунчера.');
  updaterController.install();
  return { ok: true };
});

function authApiBase() {
  // ANGEL_AUTH_API_URL is the current name; LUNA_AUTH_API_URL keeps pre-rebrand
  // deployments working until their environment is updated.
  const value = String(process.env.ANGEL_AUTH_API_URL || process.env.LUNA_AUTH_API_URL || authConfig.apiBaseUrl || '').trim().replace(/\/+$/, '');
  if (!value) throw new Error('Сервис ключей ещё не настроен. Владелец должен развернуть Cloudflare Worker и указать его URL.');
  const url = new URL(value);
  if (url.protocol !== 'https:' || url.username || url.password) throw new Error('Адрес сервиса ключей должен быть безопасным HTTPS URL.');
  return url.toString().replace(/\/+$/, '');
}

function authStorePath() {
  return path.join(app.getPath('userData'), 'license.dat');
}

function readAuthStore() {
  try {
    if (!safeStorage.isEncryptionAvailable()) throw new Error('Защищённое хранилище недоступно.');
    const encrypted = fs.readFileSync(authStorePath());
    return JSON.parse(safeStorage.decryptString(encrypted));
  } catch { return null; }
}

function writeAuthStore(value) {
  if (!safeStorage.isEncryptionAvailable()) throw new Error('Не удалось включить системное шифрование для профиля.');
  const encrypted = safeStorage.encryptString(JSON.stringify(value));
  fs.mkdirSync(path.dirname(authStorePath()), { recursive: true });
  fs.writeFileSync(authStorePath(), encrypted, { mode: 0o600 });
}

function getDeviceId() {
  const stored = readAuthStore();
  if (stored?.deviceId) return stored.deviceId;
  const deviceId = crypto.randomUUID();
  writeAuthStore({ deviceId });
  return deviceId;
}

async function authRequest(route, body) {
  const response = await fetch(`${authApiBase()}${route}`, {
    method: 'POST',
    headers: { 'content-type': 'application/json' },
    body: JSON.stringify(body),
    signal: AbortSignal.timeout(10000)
  });
  const result = await response.json().catch(() => ({}));
  if (!response.ok) throw new Error(result.message || 'Не удалось проверить ключ.');
  return result;
}

ipcMain.handle('auth:status', () => {
  const stored = readAuthStore();
  return { configured: Boolean(process.env.ANGEL_AUTH_API_URL || process.env.LUNA_AUTH_API_URL || authConfig.apiBaseUrl), profile: stored?.profile || null };
});

ipcMain.handle('auth:activate', async (_event, { key, profileName } = {}) => {
  if (typeof key !== 'string' || key.length > 100) throw new Error('Введите корректный ключ.');
  if (typeof profileName !== 'string' || !/^[A-Za-z0-9_]{3,16}$/.test(profileName.trim())) {
    throw new Error('Никнейм профиля: 3–16 латинских букв, цифр или _.');
  }
  const deviceId = getDeviceId();
  const result = await authRequest('/v1/activate', { key, deviceId, profileName: profileName.trim() });
  if (!result.token || !result.profile?.name || !result.profile?.uid) throw new Error('Сервис вернул некорректный профиль.');
  writeAuthStore({ deviceId, token: result.token, profile: result.profile, expiresAt: result.expiresAt });
  return { profile: result.profile, expiresAt: result.expiresAt };
});

async function verifiedLicense() {
  const stored = readAuthStore();
  if (!stored?.token || !stored.deviceId || !stored.profile) throw new Error('Сначала активируйте ключ в разделе «Профиль».');
  const result = await authRequest('/v1/verify', { token: stored.token, deviceId: stored.deviceId });
  if (result.valid !== true || !result.profile?.name) throw new Error('Лицензия не подтверждена. Введите ключ повторно.');
  return { ...stored, profile: result.profile };
}

ipcMain.handle('window:minimize', event => BrowserWindow.fromWebContents(event.sender)?.minimize());
ipcMain.handle('window:toggle-maximize', event => {
  const win = BrowserWindow.fromWebContents(event.sender);
  if (!win) return false;
  if (win.isMaximized()) win.unmaximize(); else win.maximize();
  return win.isMaximized();
});
ipcMain.handle('window:close', event => BrowserWindow.fromWebContents(event.sender)?.close());
ipcMain.handle('window:is-maximized', event => BrowserWindow.fromWebContents(event.sender)?.isMaximized() ?? false);

function launchInstaller(javaPath, installerPath, cwd) {
  return new Promise((resolve, reject) => {
    const child = spawn(javaPath, ['-jar', installerPath], { cwd, detached: true, windowsHide: false, stdio: 'ignore' });
    child.once('error', reject);
    child.once('spawn', () => { child.unref(); resolve(child.pid); });
  });
}

function offlineAccount(nickname = 'AngelPlayer') {
  const name = String(nickname).trim();
  if (!/^[A-Za-z0-9_]{3,16}$/.test(name)) throw new Error('Никнейм должен содержать 3–16 латинских букв, цифр или _.');
  const bytes = crypto.createHash('md5').update(`OfflinePlayer:${name}`, 'utf8').digest();
  bytes[6] = (bytes[6] & 0x0f) | 0x30;
  bytes[8] = (bytes[8] & 0x3f) | 0x80;
  const hex = bytes.toString('hex');
  const id = `${hex.slice(0, 8)}-${hex.slice(8, 12)}-${hex.slice(12, 16)}-${hex.slice(16, 20)}-${hex.slice(20)}`;
  return { profile: { id, name }, auth: { minecraftAccessToken: '0', userType: 'legacy' } };
}

ipcMain.handle('game:launch', async (event, options = {}) => {
  const versionId = 'angel-visuals-1.21.11';
  try {
    const licensed = await verifiedLicense();
    const gameDir = getGameDir();
    const sessionPath = path.join(gameDir, 'config', 'angel_visuals', 'auth-session.json');
    await fs.promises.mkdir(path.dirname(sessionPath), { recursive: true });
    await fs.promises.writeFile(sessionPath, JSON.stringify({
      apiBaseUrl: authApiBase(),
      deviceId: licensed.deviceId,
      token: licensed.token,
      profile: licensed.profile
    }), { mode: 0o600 });
    // Remove the pre-rebrand session file; the current mod only reads the
    // angel_visuals namespace (LicenseGate still falls back to the legacy path
    // for mixed installs).
    await fs.promises.rm(path.join(gameDir, 'config', 'luna_visuals', 'auth-session.json'), { force: true }).catch(() => {});
    return await launchMinecraft({ app, sender: event.sender, versionId, account: offlineAccount(licensed.profile.name) });
  } catch (error) {
    const logPath = path.join(app.getPath('userData'), 'launcher.log');
    await fs.promises.mkdir(path.dirname(logPath), { recursive: true });
    await fs.promises.appendFile(logPath, `[${new Date().toISOString()}] ${error?.stack || error}\n`);
    throw error;
  }
});

function createWindow() {
  mainWindow = new BrowserWindow({
    width: 1440,
    height: 900,
    maximized: true,
    frame: false,
    resizable: true,
    minWidth: 900,
    minHeight: 620,
    backgroundColor: '#090c14',
    title: 'ANGEL VISUALS Client',
    autoHideMenuBar: true,
    webPreferences: {
      preload: path.join(__dirname, 'preload.js'),
      contextIsolation: true,
      nodeIntegration: false,
      sandbox: true
    }
  });
  mainWindow.loadFile(path.join(__dirname, 'index.html'));
}

function getJson(url) {
  return new Promise((resolve, reject) => {
    https.get(url, { headers: { 'User-Agent': 'AngelVisualsClient/0.1' } }, response => {
      if (response.statusCode >= 300 && response.statusCode < 400 && response.headers.location) {
        response.resume();
        return resolve(getJson(response.headers.location));
      }
      if (response.statusCode !== 200) {
        response.resume();
        return reject(new Error(`Сервер вернул HTTP ${response.statusCode}`));
      }
      let data = '';
      response.setEncoding('utf8');
      response.on('data', chunk => data += chunk);
      response.on('end', () => {
        try { resolve(JSON.parse(data)); } catch { reject(new Error('Не удалось прочитать ответ сервера')); }
      });
    }).on('error', reject);
  });
}

function downloadFile(url, target, onProgress) {
  return new Promise((resolve, reject) => {
    const request = https.get(url, { headers: { 'User-Agent': 'AngelVisualsClient/0.1' } }, response => {
      if (response.statusCode >= 300 && response.statusCode < 400 && response.headers.location) {
        response.resume();
        return resolve(downloadFile(response.headers.location, target, onProgress));
      }
      if (response.statusCode !== 200) {
        response.resume();
        return reject(new Error(`Загрузка не удалась: HTTP ${response.statusCode}`));
      }
      const total = Number(response.headers['content-length']) || 0;
      let received = 0;
      const output = fs.createWriteStream(target);
      response.on('data', chunk => {
        received += chunk.length;
        onProgress(total ? Math.min(100, Math.round(received / total * 100)) : null);
      });
      response.pipe(output);
      output.on('finish', () => output.close(resolve));
      output.on('error', error => { fs.rm(target, { force: true }, () => reject(error)); });
    });
    request.on('error', reject);
  });
}

ipcMain.handle('versions:list', async () => {
  const manifest = await getJson(MANIFEST_URL);
  return {
    latest: manifest.latest.release,
    versions: manifest.versions
      .filter(item => item.type === 'release')
      .slice(0, 80)
      .map(({ id, type, releaseTime }) => ({ id, type, releaseTime }))
  };
});

ipcMain.handle('versions:download', async (event, versionId) => {
  if (typeof versionId !== 'string' || !/^\d+\.\d+(\.\d+)?$/.test(versionId)) {
    throw new Error('Некорректный номер версии');
  }
  const manifest = await getJson(MANIFEST_URL);
  const version = manifest.versions.find(item => item.id === versionId && item.type === 'release');
  if (!version) throw new Error('Версия не найдена в официальном списке релизов');
  const details = await getJson(version.url);
  const client = details.downloads?.client;
  if (!client?.url) throw new Error('Для этой версии не найден клиентский JAR');

  const folder = path.join(app.getPath('userData'), 'ANGEL VISUALS Client', '.minecraft', 'versions', versionId);
  fs.mkdirSync(folder, { recursive: true });
  const target = path.join(folder, `${versionId}.jar`);
  if (fs.existsSync(target) && fs.statSync(target).size > 0) return { alreadyDownloaded: true, path: target };
  await downloadFile(client.url, target, percent => {
    if (!event.sender.isDestroyed()) event.sender.send('versions:progress', { versionId, percent });
  });
  return { alreadyDownloaded: false, path: target, size: fs.statSync(target).size };
});

const getGameDir = () => path.join(app.getPath('userData'), 'ANGEL VISUALS Client', '.minecraft');
ipcMain.handle('game:directory', () => getGameDir());
ipcMain.handle('loaders:list', async (_event, { loader, minecraftVersion }) => {
  if (loader === 'fabric') return loaderManager.listFabricVersions(minecraftVersion);
  if (loader === 'forge') return loaderManager.listForgeVersions(minecraftVersion);
  if (loader === 'optifine') return loaderManager.listOptiFineVersions(minecraftVersion);
  throw new Error('Неизвестный загрузчик.');
});
ipcMain.handle('loaders:install', async (_event, options = {}) => {
  const { loader, minecraftVersion, loaderVersion, optifineFile } = options;
  const gameDir = getGameDir();
  if (loader === 'fabric') return loaderManager.installFabric(minecraftVersion, loaderVersion, gameDir);
  if (loader === 'forge') {
    const java = await findJava(gameDir, loaderManager.minecraftJavaVersion(minecraftVersion));
    return loaderManager.installForge(minecraftVersion, loaderVersion, gameDir, java);
  }
  if (loader === 'optifine') {
    const installer = await loaderManager.downloadOptiFine(minecraftVersion, optifineFile, gameDir);
    const java = await findJava(gameDir, 8);
    const pid = await launchInstaller(java, installer.path, gameDir);
    return { ...installer, installerStarted: true, pid, note: 'В окне установщика укажи папку ANGEL VISUALS Client/.minecraft и нажми Install.' };
  }
  throw new Error('Неизвестный загрузчик.');
});
ipcMain.handle('loaders:installed', async () => {
  const root = path.join(getGameDir(), 'versions');
  const installed = [];
  for (const entry of await fs.promises.readdir(root, { withFileTypes: true }).catch(() => [])) {
    if (!entry.isDirectory()) continue;
    const file = path.join(root, entry.name, `${entry.name}.json`);
    try {
      const profile = JSON.parse(await fs.promises.readFile(file, 'utf8'));
      if (profile.inheritsFrom) installed.push({ id: profile.id || entry.name, minecraftVersion: profile.inheritsFrom, loader: /fabric/i.test(entry.name) ? 'fabric' : /forge/i.test(entry.name) ? 'forge' : /optifine/i.test(entry.name) ? 'optifine' : 'custom' });
    } catch {}
  }
  return installed;
});
ipcMain.handle('optifine:open-downloads', () => shell.openExternal('https://optifine.net/downloads'));
ipcMain.handle('optifine:install-local', async (_event, minecraftVersion) => {
  if (typeof minecraftVersion !== 'string' || !/^\d+\.\d+(\.\d+)?$/.test(minecraftVersion)) throw new Error('Некорректная версия Minecraft.');
  const choice = await dialog.showOpenDialog(mainWindow, {
    title: `Выбери OptiFine для Minecraft ${minecraftVersion}`,
    properties: ['openFile'], filters: [{ name: 'OptiFine installer', extensions: ['jar'] }]
  });
  if (choice.canceled || !choice.filePaths[0]) return { canceled: true };
  const source = choice.filePaths[0];
  const file = path.basename(source);
  const expected = new RegExp(`^OptiFine_${minecraftVersion.replaceAll('.', '\\.')}_[A-Za-z0-9._-]+\\.jar$`, 'i');
  if (!expected.test(file)) throw new Error(`Выбранный файл не похож на OptiFine для Minecraft ${minecraftVersion}.`);
  const handle = await fs.promises.open(source, 'r');
  const header = Buffer.alloc(2);
  try { await handle.read(header, 0, 2, 0); } finally { await handle.close(); }
  if (header.toString() !== 'PK') throw new Error('Файл не является корректным JAR-архивом.');
  const gameDir = getGameDir();
  const installerPath = path.join(gameDir, 'installers', file);
  await fs.promises.mkdir(path.dirname(installerPath), { recursive: true });
  await fs.promises.copyFile(source, installerPath);
  const java = await findJava(gameDir, 8);
  const pid = await launchInstaller(java, installerPath, gameDir);
  return { canceled: false, installerStarted: true, path: installerPath, pid };
});

app.whenReady().then(() => {
  migrateLegacyUserData(app.getPath('appData'), app.getPath('userData'));
  updaterController = setupUpdater(app, () => mainWindow);
  createWindow();
  if (app.isPackaged) setTimeout(() => updaterController.check().catch(error => console.error('Update check failed:', error)), 3500);
  app.on('activate', () => { if (BrowserWindow.getAllWindows().length === 0) createWindow(); });
});
app.on('window-all-closed', () => { if (process.platform !== 'darwin') app.quit(); });
