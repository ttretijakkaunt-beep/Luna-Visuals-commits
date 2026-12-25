const { autoUpdater } = require('electron-updater');

function setupUpdater(app, getWindow) {
  autoUpdater.autoDownload = true;
  autoUpdater.autoInstallOnAppQuit = true;
  autoUpdater.allowPrerelease = false;
  // The project uses its own release sequence (0.1.21…0.1.2199, then 0.1.3).
  // GitHub's newest Release is authoritative even when its version string rolls over.
  autoUpdater.allowDowngrade = true;
  autoUpdater.on('checking-for-update', () => send('checking'));
  autoUpdater.on('update-available', info => send('available', { version: info.version }));
  autoUpdater.on('update-not-available', info => send('current', { version: info.version }));
  autoUpdater.on('download-progress', progress => send('downloading', {
    percent: Math.round(progress.percent), transferred: progress.transferred, total: progress.total
  }));
  autoUpdater.on('update-downloaded', info => send('ready', { version: info.version }));
  autoUpdater.on('error', error => {
    console.error('Angel updater error:', error);
    send('error', { message: error.message || 'Не удалось проверить обновления.' });
  });

  function send(state, details = {}) {
    const window = getWindow();
    if (window && !window.isDestroyed()) window.webContents.send('updates:status', { state, ...details });
  }

  return {
    check: async () => {
      if (!app.isPackaged) return { state: 'development' };
      await autoUpdater.checkForUpdates();
      return { state: 'checking' };
    },
    install: () => autoUpdater.quitAndInstall(false, true)
  };
}

module.exports = { setupUpdater };
