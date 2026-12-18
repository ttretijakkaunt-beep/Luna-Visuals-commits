const { contextBridge, ipcRenderer } = require('electron');

contextBridge.exposeInMainWorld('luna', {
  getVersions: () => ipcRenderer.invoke('versions:list'),
  downloadVersion: versionId => ipcRenderer.invoke('versions:download', versionId),
  onDownloadProgress: callback => {
    const listener = (_event, payload) => callback(payload);
    ipcRenderer.on('versions:progress', listener);
    return () => ipcRenderer.removeListener('versions:progress', listener);
  }
});
