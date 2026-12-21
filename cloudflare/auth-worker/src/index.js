const json = (body, status = 200) => new Response(JSON.stringify(body), {
  status,
  headers: { 'content-type': 'application/json; charset=utf-8', 'cache-control': 'no-store' }
});

const now = () => Math.floor(Date.now() / 1000);
const b64url = bytes => btoa(String.fromCharCode(...new Uint8Array(bytes)))
  .replaceAll('+', '-').replaceAll('/', '_').replaceAll('=', '');
const decodeB64url = value => Uint8Array.from(atob(value.replaceAll('-', '+').replaceAll('_', '/') + '='.repeat((4 - value.length % 4) % 4)), c => c.charCodeAt(0));
const text = value => new TextEncoder().encode(value);
const sha256 = async value => b64url(await crypto.subtle.digest('SHA-256', text(value)));
const profilePattern = /^[A-Za-z0-9_]{3,16}$/;

async function signToken(claims, secret) {
  const header = b64url(text(JSON.stringify({ alg: 'HS256', typ: 'JWT' })));
  const payload = b64url(text(JSON.stringify(claims)));
  const input = `${header}.${payload}`;
  const key = await crypto.subtle.importKey('raw', text(secret), { name: 'HMAC', hash: 'SHA-256' }, false, ['sign']);
  const signature = b64url(await crypto.subtle.sign('HMAC', key, text(input)));
  return `${input}.${signature}`;
}

async function verifyToken(token, secret) {
  if (typeof token !== 'string' || token.length > 4096) return null;
  const parts = token.split('.');
  if (parts.length !== 3) return null;
  const input = `${parts[0]}.${parts[1]}`;
  const key = await crypto.subtle.importKey('raw', text(secret), { name: 'HMAC', hash: 'SHA-256' }, false, ['verify']);
  let valid = false;
  try { valid = await crypto.subtle.verify('HMAC', key, decodeB64url(parts[2]), text(input)); } catch { return null; }
  if (!valid) return null;
  try {
    const claims = JSON.parse(new TextDecoder().decode(decodeB64url(parts[1])));
    return claims.exp > now() ? claims : null;
  } catch { return null; }
}

function randomKey() {
  const bytes = crypto.getRandomValues(new Uint8Array(20));
  const raw = [...bytes].map(value => value.toString(16).padStart(2, '0')).join('').toUpperCase();
  // New keys use the ANGEL- prefix; LUNA- keys issued before the rebrand stay valid.
  return `ANGEL-${raw.match(/.{1,5}/g).join('-')}`;
}

async function rateLimit(request, env) {
  const ip = request.headers.get('cf-connecting-ip') || 'unknown';
  const ipHash = await sha256(`${env.TOKEN_SECRET}:${ip}`);
  const cutoff = now() - 60;
  await env.DB.prepare('DELETE FROM auth_attempts WHERE attempted_at < ?').bind(cutoff - 300).run();
  const { results } = await env.DB.prepare('SELECT COUNT(*) AS count FROM auth_attempts WHERE ip_hash = ? AND attempted_at >= ?')
    .bind(ipHash, cutoff).all();
  if ((results?.[0]?.count || 0) >= 12) return false;
  await env.DB.prepare('INSERT INTO auth_attempts (ip_hash, attempted_at) VALUES (?, ?)').bind(ipHash, now()).run();
  return true;
}

async function requireAdmin(request, env) {
  const supplied = request.headers.get('authorization') || '';
  const expected = `Bearer ${env.ADMIN_TOKEN || ''}`;
  if (!env.ADMIN_TOKEN || supplied.length !== expected.length) return false;
  let mismatch = 0;
  for (let i = 0; i < supplied.length; i++) mismatch |= supplied.charCodeAt(i) ^ expected.charCodeAt(i);
  return mismatch === 0;
}

async function activate(request, env) {
  if (!await rateLimit(request, env)) return json({ error: 'too_many_attempts', message: 'Слишком много попыток. Подождите минуту.' }, 429);
  let body;
  try { body = await request.json(); } catch { return json({ error: 'invalid_json' }, 400); }
  const key = typeof body.key === 'string' ? body.key.trim().toUpperCase() : '';
  const deviceId = typeof body.deviceId === 'string' ? body.deviceId : '';
  const requestedName = typeof body.profileName === 'string' ? body.profileName.trim() : '';
  // Accepts both the current ANGEL- format and legacy LUNA- keys from before the rebrand.
  if (!/^(?:LUNA|ANGEL)-(?:[A-F0-9]{5}-){7}[A-F0-9]{5}$/.test(key)) return json({ error: 'invalid_key', message: 'Проверьте формат ключа.' }, 400);
  if (!/^[a-f0-9-]{36}$/i.test(deviceId)) return json({ error: 'invalid_device' }, 400);
  if (!profilePattern.test(requestedName)) return json({ error: 'invalid_profile', message: 'Ник: 3–16 латинских букв, цифр или _.' }, 400);

  const keyHash = await sha256(key);
  const license = await env.DB.prepare('SELECT * FROM licenses WHERE key_hash = ?').bind(keyHash).first();
  if (!license || license.revoked_at || (license.expires_at && license.expires_at <= now())) {
    return json({ error: 'key_unavailable', message: 'Ключ не найден, истёк или отключён.' }, 403);
  }

  let activation = await env.DB.prepare('SELECT * FROM activations WHERE license_id = ? AND device_id = ?')
    .bind(license.id, deviceId).first();
  const profileName = license.profile_name || requestedName;
  if (activation) {
    await env.DB.prepare('UPDATE activations SET last_seen_at = ?, profile_name = ? WHERE id = ?')
      .bind(now(), profileName, activation.id).run();
  } else {
    const reservation = await env.DB.prepare(`UPDATE licenses SET active_devices = active_devices + 1
      WHERE id = ? AND active_devices < max_devices AND revoked_at IS NULL
      AND (expires_at IS NULL OR expires_at > ?) RETURNING active_devices`).bind(license.id, now()).first();
    if (!reservation) return json({ error: 'device_limit', message: 'Для ключа достигнут лимит устройств.' }, 403);
    activation = { id: crypto.randomUUID(), uid: crypto.getRandomValues(new Uint32Array(1))[0] % 900000000 + 100000000 };
    try {
      await env.DB.prepare('INSERT INTO activations (id, license_id, device_id, profile_name, uid, created_at, last_seen_at) VALUES (?, ?, ?, ?, ?, ?, ?)')
        .bind(activation.id, license.id, deviceId, profileName, activation.uid, now(), now()).run();
    } catch (error) {
      await env.DB.prepare('UPDATE licenses SET active_devices = MAX(0, active_devices - 1) WHERE id = ?').bind(license.id).run();
      throw error;
    }
  }
  const claims = { sub: activation.id, lid: license.id, uid: activation.uid, name: profileName, device: deviceId, iat: now(), exp: now() + 60 * 60 * 24 * 14 };
  const token = await signToken(claims, env.TOKEN_SECRET);
  return json({ token, expiresAt: claims.exp, profile: { id: activation.id, uid: activation.uid, name: profileName } });
}

async function verify(request, env) {
  let body;
  try { body = await request.json(); } catch { return json({ error: 'invalid_json' }, 400); }
  const claims = await verifyToken(body.token, env.TOKEN_SECRET);
  if (!claims || claims.device !== body.deviceId) return json({ error: 'unauthorized', message: 'Сессия истекла. Введите ключ ещё раз.' }, 401);
  const activation = await env.DB.prepare(`SELECT a.id, a.profile_name, a.uid, l.revoked_at, l.expires_at
    FROM activations a JOIN licenses l ON l.id = a.license_id WHERE a.id = ? AND a.license_id = ? AND a.device_id = ?`)
    .bind(claims.sub, claims.lid, body.deviceId).first();
  if (!activation || activation.revoked_at || (activation.expires_at && activation.expires_at <= now())) {
    return json({ error: 'license_inactive', message: 'Лицензия отозвана или истекла.' }, 403);
  }
  await env.DB.prepare('UPDATE activations SET last_seen_at = ? WHERE id = ?').bind(now(), activation.id).run();
  return json({ valid: true, profile: { id: activation.id, uid: activation.uid, name: activation.profile_name } });
}

async function admin(request, env, path) {
  if (!await requireAdmin(request, env)) return json({ error: 'admin_unauthorized' }, 401);
  if (request.method === 'POST' && path === '/v1/admin/keys') {
    let body;
    try { body = await request.json(); } catch { return json({ error: 'invalid_json' }, 400); }
    const label = typeof body.label === 'string' ? body.label.trim().slice(0, 80) : '';
    const profileName = typeof body.profileName === 'string' ? body.profileName.trim() : '';
    const maxDevices = Number(body.maxDevices ?? 1);
    const expiresAt = body.expiresAt == null ? null : Number(body.expiresAt);
    if (!label || (profileName && !profilePattern.test(profileName)) || !Number.isInteger(maxDevices) || maxDevices < 1 || maxDevices > 10
        || (expiresAt != null && (!Number.isInteger(expiresAt) || expiresAt <= now()))) {
      return json({ error: 'invalid_parameters', message: 'Проверьте label, ник профиля, дату и лимит 1–10 устройств.' }, 400);
    }
    const key = randomKey();
    const id = crypto.randomUUID();
    await env.DB.prepare('INSERT INTO licenses (id, key_hash, label, profile_name, created_at, expires_at, max_devices) VALUES (?, ?, ?, ?, ?, ?, ?)')
      .bind(id, await sha256(key), label, profileName, now(), expiresAt, maxDevices).run();
    return json({ id, key, label, profileName, maxDevices, expiresAt }, 201);
  }
  if (request.method === 'GET' && path === '/v1/admin/keys') {
    const { results } = await env.DB.prepare(`SELECT l.id, l.label, l.profile_name AS profileName, l.created_at AS createdAt,
      l.expires_at AS expiresAt, l.max_devices AS maxDevices, l.active_devices AS activeDevices, l.revoked_at AS revokedAt,
      COUNT(a.id) AS activationCount FROM licenses l LEFT JOIN activations a ON a.license_id = l.id
      GROUP BY l.id ORDER BY l.created_at DESC LIMIT 200`).all();
    return json({ licenses: results });
  }
  const revoke = path.match(/^\/v1\/admin\/keys\/([0-9a-f-]{36})\/revoke$/i);
  if (request.method === 'POST' && revoke) {
    const result = await env.DB.prepare('UPDATE licenses SET revoked_at = ?, active_devices = 0 WHERE id = ? AND revoked_at IS NULL')
      .bind(now(), revoke[1]).run();
    return result.meta.changes ? json({ revoked: true }) : json({ error: 'not_found_or_revoked' }, 404);
  }
  return json({ error: 'not_found' }, 404);
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    if (request.method === 'OPTIONS') return new Response(null, { status: 204, headers: { 'access-control-allow-origin': '*', 'access-control-allow-methods': 'GET,POST,OPTIONS', 'access-control-allow-headers': 'content-type,authorization' } });
    try {
      let response;
      if (url.pathname === '/v1/health' && request.method === 'GET') response = json({ ok: true, service: 'ANGEL VISUALS licensing' });
      else if (url.pathname === '/v1/activate' && request.method === 'POST') response = await activate(request, env);
      else if (url.pathname === '/v1/verify' && request.method === 'POST') response = await verify(request, env);
      else if (url.pathname.startsWith('/v1/admin/')) response = await admin(request, env, url.pathname);
      else response = json({ error: 'not_found' }, 404);
      const headers = new Headers(response.headers);
      headers.set('access-control-allow-origin', '*');
      headers.set('vary', 'Origin');
      return new Response(response.body, { status: response.status, headers });
    } catch (error) {
      console.error('Angel auth request failed', error);
      return json({ error: 'internal_error', message: 'Ошибка сервера лицензий.' }, 500);
    }
  }
};
