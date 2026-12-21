const { contextBridge, ipcRenderer } = require('electron');

contextBridge.exposeInMainWorld('angel', {
  getVersion: () => ipcRenderer.invoke('app:version'),
  window: {
    minimize: () => ipcRenderer.invoke('window:minimize'),
    toggleMaximize: () => ipcRenderer.invoke('window:toggle-maximize'),
    close: () => ipcRenderer.invoke('window:close'),
    isMaximized: () => ipcRenderer.invoke('window:is-maximized')
  },
  launchMinecraft: versionId => ipcRenderer.invoke('game:launch', versionId),
  auth: {
    status: () => ipcRenderer.invoke('auth:status'),
    activate: credentials => ipcRenderer.invoke('auth:activate', credentials)
  },
  updates: {
    check: () => ipcRenderer.invoke('updates:check'),
    install: () => ipcRenderer.invoke('updates:install'),
    onStatus: callback => {
      const listener = (_event, payload) => callback(payload);
      ipcRenderer.on('updates:status', listener);
      return () => ipcRenderer.removeListener('updates:status', listener);
    }
  },
  getGameDirectory: () => ipcRenderer.invoke('game:directory'),
  onGameProgress: callback => {
    const listener = (_event, payload) => callback(payload);
    ipcRenderer.on('game:progress', listener);
    return () => ipcRenderer.removeListener('game:progress', listener);
  },
  getVersions: () => ipcRenderer.invoke('versions:list'),
  downloadVersion: versionId => ipcRenderer.invoke('versions:download', versionId),
  onDownloadProgress: callback => {
    const listener = (_event, payload) => callback(payload);
    ipcRenderer.on('versions:progress', listener);
    return () => ipcRenderer.removeListener('versions:progress', listener);
  },
  loaders: {
    list: (loader, minecraftVersion) => ipcRenderer.invoke('loaders:list', { loader, minecraftVersion }),
    install: options => ipcRenderer.invoke('loaders:install', options),
    installed: () => ipcRenderer.invoke('loaders:installed'),
    openOptiFineDownloads: () => ipcRenderer.invoke('optifine:open-downloads'),
    installLocalOptiFine: minecraftVersion => ipcRenderer.invoke('optifine:install-local', minecraftVersion),
    onProgress: callback => {
      const listener = (_event, payload) => callback(payload);
      ipcRenderer.on('loaders:progress', listener);
      return () => ipcRenderer.removeListener('loaders:progress', listener);
    }
  }
});
