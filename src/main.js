const { app, BrowserWindow, ipcMain, shell } = require('electron');
const path = require('node:path');
const fs = require('node:fs');
const https = require('node:https');
const { execFile } = require('node:child_process');
const { promisify } = require('node:util');
const execFileAsync = promisify(execFile);

const MANIFEST_URL = 'https://piston-meta.mojang.com/mc/game/version_manifest_v2.json';
let mainWindow;

ipcMain.handle('window:minimize', event => BrowserWindow.fromWebContents(event.sender)?.minimize());
ipcMain.handle('window:toggle-maximize', event => {
  const win = BrowserWindow.fromWebContents(event.sender);
  if (!win) return false;
  if (win.isMaximized()) win.unmaximize(); else win.maximize();
  return win.isMaximized();
});
ipcMain.handle('window:close', event => BrowserWindow.fromWebContents(event.sender)?.close());
ipcMain.handle('window:is-maximized', event => BrowserWindow.fromWebContents(event.sender)?.isMaximized() ?? false);

async function officialLauncherInstalled() {
  const candidates = [];
  if (process.platform === 'win32') {
    candidates.push(
      path.join(process.env['ProgramFiles(x86)'] || 'C:\\Program Files (x86)', 'Minecraft Launcher', 'MinecraftLauncher.exe'),
      path.join(process.env.ProgramFiles || 'C:\\Program Files', 'Minecraft Launcher', 'MinecraftLauncher.exe')
    );
    if (candidates.some(candidate => fs.existsSync(candidate))) return true;
    try {
      const { stdout } = await execFileAsync('powershell.exe', ['-NoProfile', '-NonInteractive', '-Command', "Get-StartApps | Where-Object { $_.Name -like '*Minecraft Launcher*' } | Select-Object -First 1 -ExpandProperty AppID"], { windowsHide: true, timeout: 10000 });
      return Boolean(stdout.trim());
    } catch { return false; }
  }
  if (process.platform === 'darwin') return ['/Applications/Minecraft.app', path.join(app.getPath('home'), 'Applications', 'Minecraft.app')].some(candidate => fs.existsSync(candidate));
  if (process.platform === 'linux') {
    try { await execFileAsync('which', ['minecraft-launcher'], { timeout: 5000 }); return true; }
    catch { return false; }
  }
  return false;
}

ipcMain.handle('official-launcher:check', async () => ({ installed: await officialLauncherInstalled() }));
ipcMain.handle('official-launcher:open', async () => {
  const candidates = [];
  if (process.platform === 'win32') {
    candidates.push(
      path.join(process.env['ProgramFiles(x86)'] || 'C:\\Program Files (x86)', 'Minecraft Launcher', 'MinecraftLauncher.exe'),
      path.join(process.env.ProgramFiles || 'C:\\Program Files', 'Minecraft Launcher', 'MinecraftLauncher.exe')
    );
  } else if (process.platform === 'darwin') {
    candidates.push('/Applications/Minecraft.app');
  }
  for (const candidate of candidates) {
    if (!fs.existsSync(candidate)) continue;
    const error = await shell.openPath(candidate);
    if (!error) return { opened: true };
  }
  if (process.platform === 'win32') {
    const ps = "$app = Get-StartApps | Where-Object { $_.Name -like '*Minecraft Launcher*' } | Select-Object -First 1; if ($null -eq $app) { exit 3 }; Start-Process explorer.exe -ArgumentList ('shell:AppsFolder\\' + $app.AppID)";
    try {
      await execFileAsync('powershell.exe', ['-NoProfile', '-NonInteractive', '-Command', ps], { windowsHide: true, timeout: 10000 });
      return { opened: true };
    } catch {
      throw new Error('Не удалось найти официальный Minecraft Launcher. Установи его с minecraft.net, затем попробуй снова.');
    }
  }
  if (process.platform === 'linux') {
    try { await execFileAsync('minecraft-launcher', [], { timeout: 10000 }); return { opened: true }; }
    catch { throw new Error('Не найден официальный Minecraft Launcher в PATH.'); }
  }
  throw new Error('Не удалось найти официальный Minecraft Launcher.');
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
    title: 'Luna Visuals Client',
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
    https.get(url, { headers: { 'User-Agent': 'LunaVisualsClient/0.1' } }, response => {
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
    const request = https.get(url, { headers: { 'User-Agent': 'LunaVisualsClient/0.1' } }, response => {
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

  const folder = path.join(app.getPath('userData'), 'Luna Visuals Client', 'versions', versionId);
  fs.mkdirSync(folder, { recursive: true });
  const target = path.join(folder, `${versionId}.jar`);
  if (fs.existsSync(target) && fs.statSync(target).size > 0) return { alreadyDownloaded: true, path: target };
  await downloadFile(client.url, target, percent => {
    if (!event.sender.isDestroyed()) event.sender.send('versions:progress', { versionId, percent });
  });
  return { alreadyDownloaded: false, path: target, size: fs.statSync(target).size };
});

app.whenReady().then(() => {
  createWindow();
  app.on('activate', () => { if (BrowserWindow.getAllWindows().length === 0) createWindow(); });
});
app.on('window-all-closed', () => { if (process.platform !== 'darwin') app.quit(); });
