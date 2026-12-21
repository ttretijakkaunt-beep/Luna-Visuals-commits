const desktopApi = window.angel || {
  getGameDirectory: async () => '',
  getVersions: async () => ({ latest: '1.21.11', versions: ['1.21.11', '1.21.10', '1.21.8', '1.21.4'].map(id => ({ id, type: 'release' })) }),
  downloadVersion: async () => { throw new Error('Загрузка доступна в настольном приложении, запущенном через npm start.'); },
  loaders: {
    list: async () => [], installed: async () => [],
    install: async () => { throw new Error('Установка загрузчиков доступна в настольном приложении.'); },
    openOptiFineDownloads: async () => {}, installLocalOptiFine: async () => { throw new Error('Доступно в настольном приложении.'); }, onProgress: () => () => {}
  },
  onDownloadProgress: () => () => {}
};
// Migrate pre-rebrand localStorage entries (Luna Visuals → ANGEL VISUALS) so
// nicknames, selected versions and profile choices survive the rebrand.
try {
  const legacyKeys = [];
  for (let i = 0; i < localStorage.length; i++) {
    const key = localStorage.key(i);
    if (key && key.startsWith('luna-')) legacyKeys.push(key);
  }
  for (const key of legacyKeys) {
    const nextKey = `angel-${key.slice('luna-'.length)}`;
    if (localStorage.getItem(nextKey) !== null) continue;
    let value = localStorage.getItem(key);
    if (key === 'luna-launch-profile' && value === 'luna-visuals') value = 'angel-visuals';
    localStorage.setItem(nextKey, value);
  }
} catch { /* storage may be unavailable in restricted contexts */ }

const pages = [...document.querySelectorAll('.page')];
const windowApi = window.angel?.window;
if (windowApi) {
  const minimize = document.getElementById('window-minimize');
  const maximize = document.getElementById('window-maximize');
  const close = document.getElementById('window-close');
  minimize.addEventListener('click', () => windowApi.minimize());
  close.addEventListener('click', () => windowApi.close());
  const refreshMaximizeIcon = async () => {
    const maximized = await windowApi.isMaximized();
    maximize.textContent = maximized ? '❐' : '□';
    maximize.title = maximized ? 'Восстановить окно' : 'Развернуть';
    maximize.setAttribute('aria-label', maximize.title);
  };
  maximize.addEventListener('click', async () => { await windowApi.toggleMaximize(); refreshMaximizeIcon(); });
  document.querySelector('.titlebar').addEventListener('dblclick', event => {
    if (!event.target.closest('.window-buttons')) windowApi.toggleMaximize().then(refreshMaximizeIcon);
  });
  refreshMaximizeIcon();
}

const navItems = [...document.querySelectorAll('.nav-item')];
let manifestVersions = [];
let latestVersion = '';

function setPage(name) {
  pages.forEach(page => page.classList.toggle('active', page.id === `page-${name}`));
  navItems.forEach(item => item.classList.toggle('active', item.dataset.page === name));
  if (name === 'versions' && !manifestVersions.length) loadVersions();
}
navItems.forEach(item => item.addEventListener('click', () => setPage(item.dataset.page)));
document.querySelectorAll('[data-goto]').forEach(button => button.addEventListener('click', () => setPage(button.dataset.goto)));

let activeLicenseProfile = null;
function getNick() { return activeLicenseProfile?.name || localStorage.getItem('angel-nickname') || 'AngelPlayer'; }

function showLicenseStatus(message, isError = false) {
  const element = document.getElementById('license-message');
  element.textContent = message;
  element.classList.toggle('error', isError);
  element.classList.add('show');
}

function applyLicenseProfile(profile) {
  activeLicenseProfile = profile || null;
  const name = document.getElementById('license-profile-name');
  const meta = document.getElementById('license-profile-meta');
  const badge = document.getElementById('license-badge');
  const nicknameInput = document.getElementById('license-profile-input');
  if (!profile) {
    name.textContent = 'Ключ не активирован';
    meta.textContent = 'Введите выданный ключ — лаунчер создаст и привяжет профиль к этому устройству.';
    badge.textContent = 'НЕ АКТИВЕН';
    badge.classList.remove('active');
    return;
  }
  localStorage.setItem('angel-nickname', profile.name);
  nicknameInput.value = profile.name;
  updateNickUI(profile.name);
  name.textContent = profile.name;
  meta.textContent = `Профиль №${profile.uid} · ключ активирован на этом устройстве`;
  badge.innerHTML = '<i></i> АКТИВЕН';
  badge.classList.add('active');
}

async function refreshLicenseStatus() {
  if (!window.angel?.auth) return;
  try {
    const status = await window.angel.auth.status();
    if (!status.configured) showLicenseStatus('Сервис ключей ещё не подключён. Настройте Cloudflare Worker URL перед выдачей доступа.', true);
    if (status.profile) applyLicenseProfile(status.profile);
  } catch { /* license state is also checked by the main process before launch */ }
}

const licenseForm = document.getElementById('license-form');
licenseForm.addEventListener('submit', async event => {
  event.preventDefault();
  const keyInput = document.getElementById('license-key');
  const nickInput = document.getElementById('license-profile-input');
  const submit = document.getElementById('license-submit');
  submit.disabled = true;
  submit.textContent = 'Проверяем ключ…';
  try {
    if (!window.angel?.auth) throw new Error('Активация доступна в установленном лаунчере.');
    const result = await window.angel.auth.activate({ key: keyInput.value.trim(), profileName: nickInput.value.trim() });
    applyLicenseProfile(result.profile);
    keyInput.value = '';
    showLicenseStatus(`Готово — профиль ${result.profile.name} создан и привязан к этому устройству.`);
  } catch (error) {
    showLicenseStatus(error.message || 'Не удалось активировать ключ.', true);
  } finally {
    submit.disabled = false;
    submit.innerHTML = 'Активировать <span>→</span>';
  }
});
refreshLicenseStatus();
window.angel?.getVersion?.().then(version => {
  document.getElementById('launcher-version').textContent = `v${version}`;
}).catch(() => {});

const updateTitle = document.getElementById('update-title');
const updateDetail = document.getElementById('update-detail');
const updateInstall = document.getElementById('update-install-button');
const updateCheck = document.getElementById('update-check-button');
function renderUpdateStatus(payload = {}) {
  const state = payload.state;
  const panel = document.getElementById('update-panel');
  panel.dataset.state = state || '';
  if (state === 'checking') { updateTitle.textContent = 'Проверяем новую версию…'; updateDetail.textContent = 'Связываемся с сервером обновлений.'; }
  else if (state === 'available') { updateTitle.textContent = `Доступна версия ${payload.version}`; updateDetail.textContent = 'Загрузка началась автоматически. Лаунчер останется доступен.'; }
  else if (state === 'downloading') { updateTitle.textContent = `Скачиваем обновление · ${payload.percent}%`; updateDetail.textContent = 'После загрузки предложим перезапустить лаунчер.'; }
  else if (state === 'ready') { updateTitle.textContent = `Версия ${payload.version} готова`; updateDetail.textContent = 'Обновление скачано. Перезапустите лаунчер для установки.'; updateInstall.hidden = false; }
  else if (state === 'current') { updateTitle.textContent = `Актуальная версия · ${payload.version}`; updateDetail.textContent = 'Автопроверка обновлений включена.'; }
  else if (state === 'error') { updateTitle.textContent = 'Не удалось проверить обновления'; updateDetail.textContent = payload.message || 'Проверьте подключение и попробуйте снова.'; }
  else if (state === 'development') { updateTitle.textContent = 'Обновление недоступно в режиме разработки'; updateDetail.textContent = 'Автообновление работает в установленной версии лаунчера.'; }
  else if (state === 'unavailable') { updateTitle.textContent = 'Сервер обновлений не настроен'; updateDetail.textContent = 'Владелец должен опубликовать релиз с файлами обновления.'; }
}
if (window.angel?.updates) {
  window.angel.updates.onStatus(renderUpdateStatus);
  updateCheck.addEventListener('click', async () => {
    updateCheck.disabled = true;
    try { const result = await window.angel.updates.check(); if (result?.state === 'development' || result?.state === 'unavailable') renderUpdateStatus(result); }
    catch (error) { renderUpdateStatus({ state: 'error', message: error.message }); }
    finally { updateCheck.disabled = false; }
  });
  updateInstall.addEventListener('click', () => window.angel.updates.install());
} else {
  renderUpdateStatus({ state: 'development' });
}
function updateNickUI(nick) {
  document.getElementById('home-nick').textContent = nick;
  document.getElementById('profile-preview').textContent = nick;
  document.getElementById('profile-avatar').textContent = (nick[0] || 'A').toUpperCase();
  document.getElementById('home-avatar').textContent = (nick[0] || 'A').toUpperCase();
  document.getElementById('home-nickname').value = localStorage.getItem('angel-nickname') || '';
}
updateNickUI(getNick());
const nicknameInput = document.getElementById('nickname');
nicknameInput.value = localStorage.getItem('angel-nickname') || '';
const charCount = document.getElementById('char-count');
function updateCharCount() { charCount.textContent = `${nicknameInput.value.length} / 16`; }
nicknameInput.addEventListener('input', updateCharCount);
updateCharCount();
document.getElementById('profile-form').addEventListener('submit', event => {
  event.preventDefault();
  const nick = nicknameInput.value.trim();
  if (!/^[A-Za-z0-9_]{3,16}$/.test(nick)) {
    nicknameInput.setCustomValidity('Введите 3–16 символов: латинские буквы, цифры или _.');
    nicknameInput.reportValidity();
    nicknameInput.addEventListener('input', () => nicknameInput.setCustomValidity(''), { once: true });
    return;
  }
  localStorage.setItem('angel-nickname', nick);
  updateNickUI(nick);
  const message = document.getElementById('saved-message');
  message.classList.add('show');
  setTimeout(() => message.classList.remove('show'), 1800);
});
document.getElementById('home-profile-form').addEventListener('submit', event => {
  event.preventDefault();
  const input = document.getElementById('home-nickname');
  const nick = input.value.trim();
  if (!/^[A-Za-z0-9_]{3,16}$/.test(nick)) {
    input.setCustomValidity('Введите 3–16 символов: латинские буквы, цифры или _.');
    input.reportValidity();
    input.addEventListener('input', () => input.setCustomValidity(''), { once: true });
    return;
  }
  localStorage.setItem('angel-nickname', nick);
  updateNickUI(nick);
});

const playButton = document.getElementById('play-button');
const restorePlayButton = () => {
  playButton.disabled = false;
  playButton.innerHTML = '<span>▶</span> Запустить Minecraft <i>→</i>';
};
window.angel?.onGameProgress(payload => {
  document.getElementById('home-download-status').textContent = payload.stage === 'error'
    ? 'Не удалось запустить игру. Попробуйте ещё раз.'
    : payload.message;
  if (payload.stage === 'started' || payload.stage === 'error') restorePlayButton();
});
playButton.addEventListener('click', async () => {
  playButton.disabled = true;
  playButton.textContent = 'Подготавливаем Minecraft…';
  document.getElementById('home-download-status').textContent = 'Подготовка локальной legacy-сессии…';
  try {
    const result = await window.angel.launchMinecraft({ versionId: 'angel-visuals-1.21.11', nickname: getNick() });
    if (!result?.ok) throw new Error('Не удалось запустить игру.');
    document.getElementById('home-download-status').textContent = `Minecraft ${result.version} запускается`;
    restorePlayButton();
  } catch (error) {
    document.getElementById('home-download-status').textContent = 'Не удалось запустить игру. Попробуйте ещё раз.';
    restorePlayButton();
  }
});

const versionSelect = document.getElementById('version-select');
const downloadButton = document.getElementById('download-button');
const progressWrap = document.getElementById('progress-wrap');
const progressBar = document.getElementById('progress-bar');
const progressStatus = document.getElementById('download-status');
const progressPercent = document.getElementById('download-percent');
const releaseCount = document.getElementById('release-count');
const latestLabel = document.getElementById('latest-version');
const selectedVersion = () => versionSelect.value || localStorage.getItem('angel-version') || latestVersion || '1.21.11';
const ANGEL_PROFILE_OPTION = 'angel-visuals';
const ANGEL_PROFILE_VERSION = '1.21.11';
const ANGEL_PROFILE_LAUNCH_ID = 'angel-visuals-1.21.11';
const loaderSelect = document.getElementById('loader-select');
const loaderVersionWrap = document.getElementById('loader-version-wrap');
const loaderVersionSelect = document.getElementById('loader-version-select');
const loaderInstallButton = document.getElementById('loader-install-button');
const launchProfileSelect = document.getElementById('launch-profile-select');
let installedLoaderProfiles = [];
let availableLoaderVersions = [];
const selectedLaunchVersion = () => {
  const selected = launchProfileSelect?.value;
  if (selected === ANGEL_PROFILE_OPTION) return ANGEL_PROFILE_LAUNCH_ID;
  if (selected === 'vanilla') return selectedVersion();
  return selected || localStorage.getItem(`angel-profile-${selectedVersion()}`) || selectedVersion();
};
const bootVersion = localStorage.getItem('angel-version') || '1.21.11';
desktopApi.getGameDirectory().then(value => { document.getElementById('game-dir-path').textContent = value || 'Только в настольном лаунчере'; }).catch(() => {});
document.getElementById('copy-game-dir').addEventListener('click', async () => {
  const value = document.getElementById('game-dir-path').textContent;
  try { await navigator.clipboard.writeText(value); document.getElementById('copy-game-dir').textContent = 'Скопировано'; }
  catch { setProgress('Не удалось скопировать путь. Выдели его вручную.', 0, true); }
});
document.getElementById('home-version').textContent = bootVersion;
document.getElementById('home-download-status').textContent = localStorage.getItem(`angel-downloaded-${bootVersion}`) === 'true' ? 'Файл готов' : 'Ещё не загружен';

async function refreshInstalledProfiles(preferredId = '') {
  try { installedLoaderProfiles = await desktopApi.loaders.installed(); }
  catch { installedLoaderProfiles = []; }
  const minecraftVersion = selectedVersion();
  const profiles = installedLoaderProfiles.filter(profile => profile.minecraftVersion === minecraftVersion);
  const options = [];
  if (minecraftVersion === ANGEL_PROFILE_VERSION) options.push(new Option('ANGEL VISUALS (1.21.11)', ANGEL_PROFILE_OPTION));
  options.push(new Option(`Vanilla ${minecraftVersion}`, 'vanilla'));
  for (const profile of profiles) options.push(new Option(`${profile.loader.toUpperCase()} · ${profile.id}`, profile.id));
  launchProfileSelect.replaceChildren(...options);

  const saved = preferredId || localStorage.getItem('angel-launch-profile') || localStorage.getItem(`angel-profile-${minecraftVersion}`) || '';
  const savedExists = saved === ANGEL_PROFILE_OPTION && minecraftVersion === ANGEL_PROFILE_VERSION
    || saved === 'vanilla'
    || profiles.some(profile => profile.id === saved);
  const fallback = minecraftVersion === ANGEL_PROFILE_VERSION ? ANGEL_PROFILE_OPTION : 'vanilla';
  launchProfileSelect.value = savedExists ? saved : fallback;
}

async function refreshLoaderVersions() {
  const loader = loaderSelect.value;
  const needsLoader = loader !== 'vanilla';
  loaderVersionWrap.hidden = !needsLoader;
  loaderInstallButton.hidden = !needsLoader;
  if (!needsLoader) return;
  loaderVersionSelect.disabled = true;
  loaderInstallButton.disabled = true;
  loaderVersionSelect.replaceChildren(new Option('Загружаем версии загрузчика…', ''));
  try {
    availableLoaderVersions = await desktopApi.loaders.list(loader, selectedVersion());
    loaderVersionSelect.replaceChildren(...availableLoaderVersions.map(item => new Option(item.id, item.file || item.id)));
    if (!availableLoaderVersions.length) loaderVersionSelect.replaceChildren(new Option('Нет сборок для этой версии Minecraft', ''));
    if (loader === 'optifine') document.getElementById('optifine-help').hidden = availableLoaderVersions.length > 0;
    loaderVersionSelect.disabled = !availableLoaderVersions.length;
    loaderInstallButton.disabled = !availableLoaderVersions.length;
    loaderInstallButton.textContent = loader === 'optifine' ? 'Скачать и открыть installer' : `Установить ${loader === 'fabric' ? 'Fabric' : 'Forge'}`;
  } catch (error) {
    loaderVersionSelect.replaceChildren(new Option(error.message || 'Не удалось получить список', ''));
    if (loader === 'optifine') document.getElementById('optifine-help').hidden = false;
  }
}

loaderSelect.addEventListener('change', refreshLoaderVersions);
loaderVersionSelect.addEventListener('change', () => { loaderInstallButton.disabled = !loaderVersionSelect.value; });
loaderInstallButton.addEventListener('click', async () => {
  loaderInstallButton.disabled = true;
  const loader = loaderSelect.value;
  loaderInstallButton.textContent = 'Установка…';
  setProgress(`Устанавливаем ${loader} для Minecraft ${selectedVersion()}…`, null, true);
  try {
    const result = await desktopApi.loaders.install({
      loader,
      minecraftVersion: selectedVersion(),
      loaderVersion: loader === 'optifine' ? undefined : loaderVersionSelect.value,
      optifineFile: loader === 'optifine' ? loaderVersionSelect.value : undefined
    });
    if (result.id) {
      localStorage.setItem(`angel-profile-${selectedVersion()}`, result.id);
      await refreshInstalledProfiles(result.id);
      setProgress(`${loader.toUpperCase()} ${result.version} установлен · профиль ${result.id}`, 100, true);
    } else {
      setProgress(`OptiFine installer открыт. Выбери папку игры Angel: ${document.getElementById('game-dir-path').textContent} и заверши установку.`, 100, true);
      document.getElementById('refresh-profiles').click();
    }
  } catch (error) {
    setProgress('Ошибка установки: ' + (error.message || 'неизвестная ошибка'), 0, true);
    if (loader === 'optifine') document.getElementById('optifine-help').hidden = false;
  } finally {
    loaderInstallButton.disabled = loaderVersionSelect.disabled || !loaderVersionSelect.value;
    loaderInstallButton.textContent = loader === 'optifine' ? 'Скачать и открыть installer' : `Установить ${loader === 'fabric' ? 'Fabric' : 'Forge'}`;
  }
});
launchProfileSelect.addEventListener('change', () => {
  const selected = launchProfileSelect.value;
  localStorage.setItem('angel-launch-profile', selected);
  const key = `angel-profile-${selectedVersion()}`;
  if (selected === 'vanilla' || selected === ANGEL_PROFILE_OPTION) localStorage.removeItem(key);
  else if (selected) localStorage.setItem(key, selected);
});
document.getElementById('refresh-profiles').addEventListener('click', () => refreshInstalledProfiles());
document.getElementById('open-optifine-page').addEventListener('click', () => desktopApi.loaders.openOptiFineDownloads());
document.getElementById('choose-optifine-file').addEventListener('click', async () => {
  try {
    const result = await desktopApi.loaders.installLocalOptiFine(selectedVersion());
    if (!result.canceled) setProgress(`OptiFine installer открыт. Выбери папку игры Angel: ${document.getElementById('game-dir-path').textContent} и заверши установку.`, 100, true);
  } catch (error) {
    setProgress('Не удалось открыть OptiFine installer: ' + (error.message || 'неизвестная ошибка'), 0, true);
  }
});

function selectVersionInUI(id) {
  if (![...versionSelect.options].some(option => option.value === id)) return;
  versionSelect.value = id;
  localStorage.setItem('angel-version', id);
  document.getElementById('home-version').textContent = id;
  const saved = localStorage.getItem(`angel-downloaded-${id}`) === 'true';
  document.getElementById('home-version-type').textContent = saved ? 'Клиентский файл уже загружен' : 'Выбрать или загрузить версию';
  document.getElementById('home-download-status').textContent = saved ? 'Файл готов' : 'Ещё не загружен';
  if (launchProfileSelect) {
    launchProfileSelect.value = 'vanilla';
    refreshInstalledProfiles();
  }
  if (loaderSelect && loaderSelect.value !== 'vanilla') refreshLoaderVersions();
}

async function loadVersions() {
  const refresh = document.getElementById('refresh-versions');
  refresh.disabled = true;
  releaseCount.textContent = 'Подключаемся к Mojang...';
  versionSelect.disabled = true;
  downloadButton.disabled = true;
  try {
    const result = await desktopApi.getVersions();
    manifestVersions = result.versions;
    latestVersion = result.latest;
    latestLabel.textContent = latestVersion;
    releaseCount.textContent = `${manifestVersions.length} последних релизов`;
    versionSelect.replaceChildren(...manifestVersions.map(item => {
      const option = document.createElement('option');
      option.value = item.id;
      option.textContent = item.id;
      return option;
    }));
    const preferred = localStorage.getItem('angel-launch-profile') ? localStorage.getItem('angel-version') : '';
    const initialVersion = manifestVersions.some(item => item.id === ANGEL_PROFILE_VERSION) ? ANGEL_PROFILE_VERSION : latestVersion;
    const chosen = manifestVersions.some(item => item.id === preferred) ? preferred : initialVersion;
    selectVersionInUI(chosen);
    versionSelect.disabled = false;
    downloadButton.disabled = false;
    progressWrap.classList.remove('visible');
  } catch (error) {
    releaseCount.textContent = 'Не удалось загрузить список';
    versionSelect.replaceChildren(new Option('Проверь подключение к интернету', ''));
    setProgress('Ошибка: ' + (error.message || 'нет соединения'), 0, true);
  } finally {
    refresh.disabled = false;
  }
}
versionSelect.addEventListener('change', () => selectVersionInUI(versionSelect.value));
document.getElementById('refresh-versions').addEventListener('click', loadVersions);

function setProgress(text, percent, show = true) {
  progressWrap.classList.toggle('visible', show);
  progressStatus.textContent = text;
  progressPercent.textContent = percent == null ? '…' : `${percent}%`;
  progressBar.style.width = percent == null ? '40%' : `${percent}%`;
}
desktopApi.onDownloadProgress(({ versionId, percent }) => {
  if (versionId === selectedVersion()) setProgress(percent == null ? 'Загрузка клиентского файла...' : 'Загрузка клиентского файла...', percent);
});
downloadButton.addEventListener('click', async () => {
  const id = selectedVersion();
  if (!id) return;
  downloadButton.disabled = true;
  downloadButton.textContent = 'Загрузка...';
  setProgress(`Загрузка Minecraft ${id}...`, 0);
  try {
    const result = await desktopApi.downloadVersion(id);
    localStorage.setItem(`angel-downloaded-${id}`, 'true');
    selectVersionInUI(id);
    setProgress(result.alreadyDownloaded ? `Minecraft ${id} уже загружен` : `Minecraft ${id} загружен`, 100);
  } catch (error) {
    setProgress('Ошибка загрузки: ' + (error.message || 'неизвестная ошибка'), 0);
  } finally {
    downloadButton.disabled = false;
    downloadButton.innerHTML = '<span>↓</span> Скачать версию';
  }
});
