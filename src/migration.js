const path = require('node:path');
const fs = require('node:fs');

// Pre-rebrand data locations. Electron derives userData from package.json
// `productName` (previously "Luna Visuals Client"), and the game folder was
// nested under a second "Luna Visuals Client" directory. Both names are
// checked so installs from every historical build keep their license,
// settings and downloaded game files after the ANGEL VISUALS rebrand.
const LEGACY_USER_DATA_DIRS = ['Luna Visuals Client', 'luna-visuals-client'];
const LEGACY_GAME_DIR = 'Luna Visuals Client';
const CURRENT_GAME_DIR = 'ANGEL VISUALS Client';

const LEGACY_MARKERS = ['license.dat', 'launcher.log', 'Local Storage', LEGACY_GAME_DIR];

function hasLegacyData(dir) {
  return LEGACY_MARKERS.some(entry => fs.existsSync(path.join(dir, entry)));
}

function mergeMissingEntries(source, target) {
  for (const entry of fs.readdirSync(source)) {
    const from = path.join(source, entry);
    const to = path.join(target, entry);
    if (fs.existsSync(to)) continue;
    try {
      fs.renameSync(from, to);
    } catch {
      // Same-volume rename should succeed; leave the entry behind rather than
      // risking a partial copy of a large .minecraft tree.
    }
  }
}

function migrateLegacyUserData(appData, currentUserData) {
  try {
    const current = path.resolve(currentUserData);
    for (const name of LEGACY_USER_DATA_DIRS) {
      const legacy = path.resolve(appData, name);
      if (legacy === current || !fs.existsSync(legacy) || !hasLegacyData(legacy)) continue;
      if (!fs.existsSync(current)) {
        fs.renameSync(legacy, current);
      } else {
        mergeMissingEntries(legacy, current);
      }
      break;
    }
    const oldGameDir = path.join(currentUserData, LEGACY_GAME_DIR);
    const newGameDir = path.join(currentUserData, CURRENT_GAME_DIR);
    if (fs.existsSync(oldGameDir) && !fs.existsSync(newGameDir)) {
      fs.renameSync(oldGameDir, newGameDir);
    }
  } catch (error) {
    console.error('Legacy data migration skipped:', error && error.message);
  }
}

module.exports = { migrateLegacyUserData, LEGACY_USER_DATA_DIRS, LEGACY_GAME_DIR, CURRENT_GAME_DIR };
