const { contextBridge, ipcRenderer } = require('electron');

contextBridge.exposeInMainWorld('luna', {
  window: {
    minimize: () => ipcRenderer.invoke('window:minimize'),
    toggleMaximize: () => ipcRenderer.invoke('window:toggle-maximize'),
    close: () => ipcRenderer.invoke('window:close'),
    isMaximized: () => ipcRenderer.invoke('window:is-maximized')
  },
  getVersions: () => ipcRenderer.invoke('versions:list'),
  downloadVersion: versionId => ipcRenderer.invoke('versions:download', versionId),
  onDownloadProgress: callback => {
    const listener = (_event, payload) => callback(payload);
    ipcRenderer.on('versions:progress', listener);
    return () => ipcRenderer.removeListener('versions:progress', listener);
  },
  // Запуск Minecraft в офлайне: ник + версия -> java с offline-UUID
  launchOffline: (versionId, nick) => ipcRenderer.invoke('luna:launch-offline', versionId, nick)
});
