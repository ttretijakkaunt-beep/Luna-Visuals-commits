const https = require('node:https');
const { URLSearchParams } = require('node:url');

const CLIENT_ID = '1f646bb6-eaee-4eb8-b541-b15942eb702b';
const MICROSOFT = 'https://login.microsoftonline.com/consumers/oauth2/v2.0';
let cancelRequested = false;

function requestJson(url, { method = 'GET', headers = {}, body } = {}) {
  return new Promise((resolve, reject) => {
    const request = https.request(url, {
      method,
      headers: { Accept: 'application/json', 'User-Agent': 'LunaVisualsClient/0.1', ...headers },
      timeout: 30000
    }, response => {
      let raw = '';
      response.setEncoding('utf8');
      response.on('data', chunk => raw += chunk);
      response.on('end', () => {
        let data;
        try { data = raw ? JSON.parse(raw) : {}; }
        catch { return reject(new Error(`Сервер вернул некорректный ответ (HTTP ${response.statusCode}).`)); }
        if (response.statusCode < 200 || response.statusCode >= 300) {
          let message = data.error_description || data.Message || data.message || `HTTP ${response.statusCode}`;
          if (/AADSTS700016/.test(message)) {
            message = 'Microsoft не находит это приложение для личного аккаунта. В Entra измени тип поддерживаемых аккаунтов на «Личные учётные записи Microsoft» или на «Любая организация и личные учётные записи», сохрани и повтори вход.';
          } else if (/AADSTS70002/.test(message)) {
            message = 'Microsoft не считает приложение публичным клиентом. В Entra открой Authentication → Параметры и включи «Разрешить потоки общедоступного клиента», затем сохрани и повтори вход.';
          }
          const error = new Error(message);
          error.statusCode = response.statusCode;
          error.payload = data;
          return reject(error);
        }
        resolve(data);
      });
    });
    request.on('timeout', () => request.destroy(new Error('Истекло время ожидания ответа.')));
    request.on('error', reject);
    if (body) request.write(body);
    request.end();
  });
}
function postForm(url, data) {
  const body = new URLSearchParams(data).toString();
  return requestJson(url, { method: 'POST', headers: { 'Content-Type': 'application/x-www-form-urlencoded' }, body });
}
function postJson(url, data) {
  return requestJson(url, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(data) });
}
const delay = ms => new Promise(resolve => setTimeout(resolve, ms));
function update(sender, message) {
  if (!sender.isDestroyed()) sender.send('auth:status', { message });
}

async function signIn(sender, shell) {
  cancelRequested = false;
  const code = await postForm(`${MICROSOFT}/devicecode`, { client_id: CLIENT_ID, scope: 'XboxLive.signin offline_access' });
  if (!sender.isDestroyed()) sender.send('auth:device-code', {
    userCode: code.user_code,
    verificationUri: code.verification_uri,
    expiresIn: code.expires_in
  });
  await shell.openExternal(code.verification_uri);

  let msToken;
  const expiresAt = Date.now() + Number(code.expires_in) * 1000;
  let interval = Math.max(5, Number(code.interval) || 5);
  while (Date.now() < expiresAt) {
    if (cancelRequested) throw new Error('Вход отменён.');
    await delay(interval * 1000);
    if (cancelRequested) throw new Error('Вход отменён.');
    try {
      msToken = await postForm(`${MICROSOFT}/token`, {
        grant_type: 'urn:ietf:params:oauth:grant-type:device_code',
        client_id: CLIENT_ID,
        device_code: code.device_code
      });
      break;
    } catch (error) {
      switch (error.payload?.error) {
        case 'authorization_pending': continue;
        case 'slow_down': interval += 5; continue;
        case 'authorization_declined': throw new Error('Вход отклонён на странице Microsoft.');
        case 'expired_token': throw new Error('Код входа истёк. Начни вход заново.');
        default: throw error;
      }
    }
  }
  if (!msToken) throw new Error('Срок действия кода истёк. Начни вход заново.');

  update(sender, 'Проверяем Xbox-профиль…');
  const xbox = await postJson('https://user.auth.xboxlive.com/user/authenticate', {
    Properties: { AuthMethod: 'RPS', SiteName: 'user.auth.xboxlive.com', RpsTicket: `d=${msToken.access_token}` },
    RelyingParty: 'http://auth.xboxlive.com', TokenType: 'JWT'
  });
  const claim = xbox.DisplayClaims?.xui?.[0];
  if (!xbox.Token || !claim?.uhs) throw new Error('Не удалось получить Xbox-профиль этого аккаунта.');

  update(sender, 'Проверяем доступ к Minecraft Services…');
  let xsts;
  try {
    xsts = await postJson('https://xsts.auth.xboxlive.com/xsts/authorize', {
      Properties: { SandboxId: 'RETAIL', UserTokens: [xbox.Token] },
      RelyingParty: 'rp://api.minecraftservices.com/', TokenType: 'JWT'
    });
  } catch (error) {
    const code = error.payload?.XErr;
    if (code) error.message = `Xbox не разрешил вход (код ${code}). Проверь Xbox-профиль и семейные ограничения.`;
    throw error;
  }

  let mc;
  try {
    mc = await postJson('https://api.minecraftservices.com/authentication/login_with_xbox', {
      identityToken: `XBL3.0 x=${claim.uhs};${xsts.Token}`
    });
  } catch (error) {
    if (error.statusCode === 403) error.message = 'Minecraft Services отклонил App ID. Проверь, одобрена ли заявка App ID Review.';
    throw error;
  }

  update(sender, 'Проверяем лицензию и профиль Minecraft Java…');
  const headers = { Authorization: `Bearer ${mc.access_token}` };
  const entitlements = await requestJson('https://api.minecraftservices.com/entitlements/mcstore', { headers });
  const owned = (entitlements.items || []).some(item => ['game_minecraft', 'product_minecraft'].includes(item.name));
  if (!owned) throw new Error('У этого аккаунта не найдена лицензия Minecraft: Java Edition.');
  const profile = await requestJson('https://api.minecraftservices.com/minecraft/profile', { headers });
  if (!profile.id || !profile.name) throw new Error('У аккаунта нет профиля Minecraft Java. Создай профиль на minecraft.net и попробуй снова.');

  return {
    profile: { id: profile.id, name: profile.name },
    auth: {
      microsoftAccessToken: msToken.access_token,
      microsoftRefreshToken: msToken.refresh_token,
      minecraftAccessToken: mc.access_token,
      uuid: profile.id,
      name: profile.name,
      xuid: claim.xid || '',
      clientId: CLIENT_ID
    }
  };
}

module.exports = { signIn, cancel: () => { cancelRequested = true; } };
