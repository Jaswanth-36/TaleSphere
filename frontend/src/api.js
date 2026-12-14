const BASE = import.meta.env.VITE_API_URL || '';
let refreshing = null;

async function refreshTokens() {
  const rt = localStorage.getItem('ts_refresh');
  if (!rt) throw new Error('no refresh token');
  const res = await fetch(BASE + '/api/auth/refresh', {
    method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ refreshToken: rt }),
  });
  if (!res.ok) { localStorage.removeItem('ts_token'); localStorage.removeItem('ts_refresh'); throw new Error('Session expired'); }
  const d = await res.json();
  localStorage.setItem('ts_token', d.token);
  localStorage.setItem('ts_refresh', d.refreshToken);
}

async function send(path, { method = 'GET', body, form } = {}, retry = true) {
  const headers = {};
  if (!form) headers['Content-Type'] = 'application/json';
  const token = localStorage.getItem('ts_token');
  if (token) headers.Authorization = `Bearer ${token}`;
  const res = await fetch(BASE + path, { method, headers, body: form || (body ? JSON.stringify(body) : undefined) });

  // Access token expired: rotate the refresh token once (shared by concurrent requests) and retry.
  if (res.status === 401 && retry && localStorage.getItem('ts_refresh') && !path.startsWith('/api/auth/')) {
    refreshing = refreshing || refreshTokens().finally(() => { refreshing = null; });
    try { await refreshing; } catch { window.dispatchEvent(new Event('ts:logout')); throw new Error('Session expired. Please sign in again.'); }
    return send(path, { method, body, form }, false);
  }
  let data = null;
  try { data = await res.json(); } catch { /* empty body */ }
  if (!res.ok) {
    const err = new Error((data && data.message) || `Request failed (${res.status})`);
    err.status = res.status;
    throw err;
  }
  return data;
}

export const api = (path, opts = {}) => send(path, opts);

export function uploadImage(file) {
  const form = new FormData();
  form.append('file', file);
  return send('/api/admin/media', { method: 'POST', form });
}

/** Cloudinary delivery optimisation: automatic format/quality and a bounded width. */
export const img = (url, w = 800) => (url && url.includes('/upload/') ? url.replace('/upload/', `/upload/f_auto,q_auto,w_${w}/`) : url);

export const qs = (o) =>
  Object.entries(o).filter(([, v]) => v !== '' && v != null).map(([k, v]) => `${k}=${encodeURIComponent(v)}`).join('&');
