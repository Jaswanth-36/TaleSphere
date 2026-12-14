import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { api } from '../api.js';
import { useApp } from '../context/AppContext.jsx';
import { Notice, PasswordField, Spinner } from '../components/AuthParts.jsx';

export default function SecurityTab() {
  const { clearSession, t } = useApp();
  const nav = useNavigate();
  const [f, setF] = useState({ current: '', next: '', again: '' });
  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState('');
  const [err2, setErr2] = useState('');

  const strongEnough = f.next.length >= 8;
  const submit = async (e) => {
    e.preventDefault(); setErr('');
    if (!strongEnough) { setErr('The new password needs at least 8 characters.'); return; }
    if (f.next !== f.again) { setErr(t('pwMismatch')); return; }
    setBusy(true);
    try {
      const r = await api('/api/users/me/password', { method: 'POST', body: { currentPassword: f.current, newPassword: f.next } });
      clearSession(); nav('/login', { state: { notice: r.message } });
    } catch (x) { setErr(x.message); setBusy(false); }
  };
  const logoutAll = async () => {
    try { await api('/api/users/me/logout-all', { method: 'POST' }); clearSession(); nav('/login'); } catch (x) { setErr2(x.message); }
  };

  return (
    <>
      <form className="pcard" onSubmit={submit}>
        <h2>Change password</h2>
        <p className="muted">After changing it you are signed out on every device and sign in again with the new password.</p>
        <PasswordField label="Current password" value={f.current} onChange={(e) => setF({ ...f, current: e.target.value })} autoComplete="current-password" required />
        <PasswordField label={t('newPassword')} value={f.next} onChange={(e) => setF({ ...f, next: e.target.value })} strength autoComplete="new-password" required />
        <PasswordField label={t('confirmPassword')} value={f.again} onChange={(e) => setF({ ...f, again: e.target.value })} autoComplete="new-password" required />
        {err && <Notice>{err}</Notice>}
        <div className="row"><button className="btn" disabled={busy || !f.current || !f.next || !f.again}>{busy ? <Spinner /> : 'Update password'}</button></div>
        <p className="muted">Forgot the current one? Sign out and use “{t('forgot')}” on the sign-in page.</p>
      </form>
      <div className="pcard">
        <h2>Devices</h2>
        <p className="muted">Lost a phone or used a shared computer? Sign out everywhere at once.</p>
        {err2 && <Notice>{err2}</Notice>}
        <div className="row"><button className="btn ghost" onClick={logoutAll}>{t('logoutAll')}</button></div>
      </div>
    </>
  );
}
