const { contextBridge, ipcRenderer } = require('electron');

contextBridge.exposeInMainWorld('luna', {
  auth: {
    state: () => ipcRenderer.invoke('auth:state'),
    signIn: () => ipcRenderer.invoke('auth:sign-in'),
    signOut: () => ipcRenderer.invoke('auth:sign-out'),
    cancel: () => ipcRenderer.send('auth:cancel'),
    onDeviceCode: callback => {
      const listener = (_event, payload) => callback(payload);
      ipcRenderer.on('auth:device-code', listener);
      return () => ipcRenderer.removeListener('auth:device-code', listener);
    },
    onStatus: callback => {
      const listener = (_event, payload) => callback(payload);
      ipcRenderer.on('auth:status', listener);
      return () => ipcRenderer.removeListener('auth:status', listener);
    }
  },
  window: {
    minimize: () => ipcRenderer.invoke('window:minimize'),
    toggleMaximize: () => ipcRenderer.invoke('window:toggle-maximize'),
    close: () => ipcRenderer.invoke('window:close'),
    isMaximized: () => ipcRenderer.invoke('window:is-maximized')
  },
  launchMinecraft: versionId => ipcRenderer.invoke('game:launch', versionId),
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
  }
});
