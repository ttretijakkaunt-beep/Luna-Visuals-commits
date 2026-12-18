const desktopApi = window.luna || {
  getVersions: async () => ({ latest: '1.21.11', versions: ['1.21.11', '1.21.10', '1.21.8', '1.21.4'].map(id => ({ id, type: 'release' })) }),
  downloadVersion: async () => { throw new Error('Загрузка доступна в настольном приложении, запущенном через npm start.'); },
  onDownloadProgress: () => () => {}
};
const pages = [...document.querySelectorAll('.page')];
const windowApi = window.luna?.window;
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

const authApi = window.luna?.auth;
const authOverlay = document.getElementById('auth-overlay');
const authDescription = document.getElementById('auth-description');
const authCodeBox = document.getElementById('auth-code-box');
const authError = document.getElementById('auth-error');
const authCancel = document.getElementById('auth-cancel');
const authSignInButton = document.getElementById('account-sign-in');
const authSignOutButton = document.getElementById('account-sign-out');
let authCancelledByUser = false;
function renderAccount(state) {
  const status = document.getElementById('account-status');
  const detail = document.getElementById('account-detail');
  const topStatus = document.getElementById('auth-top-status');
  if (state?.signedIn && state.profile) {
    status.textContent = `Выполнен вход: ${state.profile.name}`;
    detail.textContent = 'Лицензия Minecraft Java подтверждена.';
    authSignInButton.hidden = true;
    authSignOutButton.hidden = false;
    topStatus.innerHTML = '<i></i> ЛИЦЕНЗИЯ ПОДТВЕРЖДЕНА';
  } else {
    status.textContent = 'Не выполнен вход';
    detail.textContent = 'Войдите через Microsoft, чтобы подтвердить лицензию.';
    authSignInButton.hidden = false;
    authSignOutButton.hidden = true;
    topStatus.innerHTML = '<i></i> НЕ ВОЙДЁН';
  }
}
function closeAuthDialog(cancel = true) {
  authOverlay.hidden = true;
  if (cancel) authApi?.cancel();
}
if (authApi) {
  authApi.onDeviceCode(payload => {
    document.getElementById('auth-user-code').textContent = payload.userCode;
    authCodeBox.hidden = false;
    authDescription.textContent = 'В браузере откроется официальный сайт Microsoft. Введи там показанный код и подтверди вход.';
  });
  authApi.onStatus(payload => { authDescription.textContent = payload.message; });
  authApi.state().then(renderAccount).catch(() => renderAccount({ signedIn: false }));
  authSignInButton.addEventListener('click', async () => {
    authCancelledByUser = false;
    authOverlay.hidden = false;
    authCodeBox.hidden = true;
    authError.hidden = true;
    authDescription.textContent = 'Подключаемся к Microsoft…';
    authCancel.disabled = false;
    authCancel.textContent = 'Отмена';
    try {
      const result = await authApi.signIn();
      if (authCancelledByUser) return;
      renderAccount(result);
      authDescription.textContent = `Вход выполнен: ${result.profile.name}. Лицензия проверена.`;
      authCodeBox.hidden = true;
      authCancel.textContent = 'Готово';
      authCancel.disabled = false;
    } catch (error) {
      if (authCancelledByUser) return;
      authError.textContent = error.message || 'Не удалось выполнить вход.';
      authError.hidden = false;
      authDescription.textContent = 'Вход не завершён.';
      authCancel.textContent = 'Закрыть';
    }
  });
  authSignOutButton.addEventListener('click', async () => {
    await authApi.signOut();
    renderAccount({ signedIn: false });
  });
  authCancel.addEventListener('click', () => {
    if (!authCancel.disabled && authCancel.textContent === 'Готово') { authOverlay.hidden = true; return; }
    authCancelledByUser = true;
    closeAuthDialog(true);
  });
  document.getElementById('auth-close').addEventListener('click', () => {
    authCancelledByUser = true;
    closeAuthDialog(true);
  });
  document.getElementById('auth-copy-code').addEventListener('click', async () => {
    try {
      await navigator.clipboard.writeText(document.getElementById('auth-user-code').textContent);
      document.getElementById('auth-copy-code').textContent = 'Скопировано';
    } catch { authError.textContent = 'Не удалось скопировать код — выдели его вручную.'; authError.hidden = false; }
  });
  authOverlay.addEventListener('click', event => { if (event.target === authOverlay) { authCancelledByUser = true; closeAuthDialog(true); } });
}

function getNick() { return localStorage.getItem('luna-nickname') || 'Игрок'; }
function updateNickUI(nick) {
  document.getElementById('home-nick').textContent = nick;
  document.getElementById('profile-preview').textContent = nick;
  document.getElementById('profile-avatar').textContent = (nick[0] || 'L').toUpperCase();
  document.getElementById('home-avatar').textContent = (nick[0] || 'L').toUpperCase();
  document.getElementById('home-nickname').value = localStorage.getItem('luna-nickname') || '';
}
updateNickUI(getNick());
const nicknameInput = document.getElementById('nickname');
nicknameInput.value = localStorage.getItem('luna-nickname') || '';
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
  localStorage.setItem('luna-nickname', nick);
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
  localStorage.setItem('luna-nickname', nick);
  updateNickUI(nick);
});

const playButton = document.getElementById('play-button');
const restorePlayButton = () => {
  playButton.disabled = false;
  playButton.innerHTML = '<span>▶</span> Запустить Minecraft <i>→</i>';
};
window.luna?.onGameProgress(payload => {
  document.getElementById('home-download-status').textContent = payload.message;
  if (payload.stage === 'started' || payload.stage === 'error') restorePlayButton();
});
playButton.addEventListener('click', async () => {
  const state = await authApi?.state().catch(() => ({ signedIn: false }));
  if (!state?.signedIn) {
    setPage('profile');
    authSignInButton.focus();
    return;
  }
  playButton.disabled = true;
  playButton.textContent = 'Подготавливаем Minecraft…';
  document.getElementById('home-download-status').textContent = 'Проверка клиента, библиотек и ресурсов…';
  try {
    const result = await window.luna.launchMinecraft(selectedVersion());
    if (!result?.ok) throw new Error('Не удалось запустить игру.');
    document.getElementById('home-download-status').textContent = `Minecraft ${result.version} запускается`;
    restorePlayButton();
  } catch (error) {
    document.getElementById('home-download-status').textContent = error.message || 'Ошибка запуска Minecraft';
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
const selectedVersion = () => versionSelect.value || localStorage.getItem('luna-version') || latestVersion || '1.21.11';
const bootVersion = localStorage.getItem('luna-version') || '1.21.11';
document.getElementById('home-version').textContent = bootVersion;
document.getElementById('home-download-status').textContent = localStorage.getItem(`luna-downloaded-${bootVersion}`) === 'true' ? 'Файл готов' : 'Ещё не загружен';

function selectVersionInUI(id) {
  if (![...versionSelect.options].some(option => option.value === id)) return;
  versionSelect.value = id;
  localStorage.setItem('luna-version', id);
  document.getElementById('home-version').textContent = id;
  const saved = localStorage.getItem(`luna-downloaded-${id}`) === 'true';
  document.getElementById('home-version-type').textContent = saved ? 'Клиентский файл уже загружен' : 'Выбрать или загрузить версию';
  document.getElementById('home-download-status').textContent = saved ? 'Файл готов' : 'Ещё не загружен';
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
    const preferred = localStorage.getItem('luna-version');
    const initialVersion = manifestVersions.some(item => item.id === '1.21.11') ? '1.21.11' : latestVersion;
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
    localStorage.setItem(`luna-downloaded-${id}`, 'true');
    selectVersionInUI(id);
    setProgress(result.alreadyDownloaded ? `Minecraft ${id} уже загружен` : `Minecraft ${id} загружен`, 100);
  } catch (error) {
    setProgress('Ошибка загрузки: ' + (error.message || 'неизвестная ошибка'), 0);
  } finally {
    downloadButton.disabled = false;
    downloadButton.innerHTML = '<span>↓</span> Скачать версию';
  }
});
