import { useCallback, useEffect, useState } from 'react';
import { createPortal } from 'react-dom';
import { api, qs } from '../api.js';
import { Pager } from '../components/Cards.jsx';
import { Icon } from '../components/Icons.jsx';
import { StatusBadge, fmtDate } from '../profile/common.jsx';

const LANG = { en: 'English', te: 'Telugu', hi: 'Hindi' };
const ST = { ACTIVE: 'ok', DEACTIVATED: 'no', PENDING: 'warn' };

function Row({ k, v }) { return <div className="kv"><dt>{k}</dt><dd>{v === null || v === undefined || v === '' ? '—' : v}</dd></div>; }
function Tile({ n, label, icon }) { return <div className="tile"><Icon name={icon} size={18} /><b>{n}</b><span>{label}</span></div>; }

/** Type-the-email confirmation before an account is removed for good. */
function DeleteDialog({ user, onClose, onDeleted }) {
  const [typed, setTyped] = useState('');
  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState('');
  const match = typed.trim().toLowerCase() === user.email.toLowerCase();
  useEffect(() => {
    const prev = document.body.style.overflow; document.body.style.overflow = 'hidden';
    const esc = (e) => { if (e.key === 'Escape' && !busy) onClose(); };
    document.addEventListener('keydown', esc);
    return () => { document.body.style.overflow = prev; document.removeEventListener('keydown', esc); };
  }, [busy, onClose]);
  const go = async () => {
    setBusy(true); setErr('');
    try { await api(`/api/admin/users/${user.id}?${qs({ confirmEmail: typed.trim() })}`, { method: 'DELETE' }); onDeleted(); }
    catch (e) { setErr(e.message); setBusy(false); }
  };
  return createPortal(
    <div className="dlg-backdrop" role="presentation" onMouseDown={(e) => { if (e.target === e.currentTarget && !busy) onClose(); }}>
      <div className="dlg danger solid" role="alertdialog" aria-modal="true" aria-labelledby="del-title">
        <div className="dlg-icon">🗑️</div>
        <h2 id="del-title">Delete this account?</h2>
        <p className="dlg-lead">{user.name} · {user.email}</p>
        <ul className="dlg-points">
          <li>The profile, saved items, reading history and sign-in sessions are erased permanently.</li>
          <li>Reports this person filed stay for your records, but anonymously.</li>
          <li>They get an e-mail notice. This cannot be undone.</li>
        </ul>
        <label className="field"><span>Type <b>{user.email}</b> to confirm</span>
          <input value={typed} onChange={(e) => setTyped(e.target.value)} autoFocus autoComplete="off" spellCheck={false} /></label>
        {err && <p className="error">{err}</p>}
        <div className="dlg-actions">
          <button className="btn ghost" onClick={onClose} disabled={busy}>Cancel</button>
          <button className="btn danger" onClick={go} disabled={!match || busy}>{busy ? 'Deleting…' : 'Delete permanently'}</button>
        </div>
      </div>
    </div>, document.body);
}

function UserDetail({ id, onClose, onChanged, onDelete }) {
  const [u, setU] = useState(null);
  const [err, setErr] = useState('');
  const load = useCallback(() => api(`/api/admin/users/${id}`).then(setU).catch((e) => setErr(e.message)), [id]);
  useEffect(() => { setU(null); load(); }, [load]);
  useEffect(() => {
    const esc = (e) => { if (e.key === 'Escape') onClose(); };
    document.addEventListener('keydown', esc); return () => document.removeEventListener('keydown', esc);
  }, [onClose]);
  const setStatus = async (v) => {
    if (!window.confirm(v === 'DEACTIVATED' ? `Deactivate ${u.name}? They are signed out immediately.` : `Reactivate ${u.name}?`)) return;
    try { await api(`/api/admin/users/${id}/status?value=${v}`, { method: 'POST' }); await load(); onChanged(); } catch (e) { setErr(e.message); }
  };
  const admin = u?.role === 'ROLE_ADMIN';
  return createPortal(
    <>
      <div className="drawer-backdrop" onClick={onClose} />
      <aside className="drawer" role="dialog" aria-label="User details">
        <div className="drawer-head"><h2>User details</h2><button className="icon-btn" onClick={onClose} aria-label="Close">✕</button></div>
        <div className="drawer-body">
          {err && <p className="error">{err}</p>}
          {!u && !err && <p className="muted">Loading…</p>}
          {u && (
            <>
              <section className="dprofile">
                <div className="pavatar">{(u.name || '?').charAt(0).toUpperCase()}</div>
                <div><h3>{u.name}</h3><p className="muted">{u.email}</p>
                  <div className="row"><span className={`badge ${ST[u.status] || 'info'}`}>{u.status}</span><span className="badge info">{admin ? 'Administrator' : 'Reader'}</span></div></div>
              </section>
              {u.bio && <p className="pbio">“{u.bio}”</p>}

              <div className="tiles">
                <Tile n={u.bookmarks} label="Saved items" icon="bookmark" /><Tile n={u.storiesStarted} label="Stories started" icon="book" />
                <Tile n={u.reportsFiled} label="Reports filed" icon="flag" /><Tile n={u.activeSessions} label="Signed-in devices" icon="lock" />
              </div>

              <section className="dsec"><h4>Account</h4>
                <dl className="kvs"><Row k="User ID" v={u.id} /><Row k="Phone" v={u.phone} /><Row k="Joined" v={fmtDate(u.createdAt, true)} />
                  <Row k="Last sign-in" v={fmtDate(u.lastLoginAt, true)} />{u.deactivatedAt && <Row k="Deactivated on" v={fmtDate(u.deactivatedAt, true)} />}</dl></section>

              <section className="dsec"><h4>Preferences</h4>
                <dl className="kvs"><Row k="Interface language" v={LANG[u.interfaceLanguage] || u.interfaceLanguage} /><Row k="Content language" v={LANG[u.preferredLanguage] || u.preferredLanguage} />
                  <Row k="Theme" v={u.theme} /><Row k="Reading text size" v={`${u.fontSize}px`} /><Row k="Email notifications" v={u.emailNotifications ? 'On' : 'Off'} /></dl></section>

              <section className="dsec"><h4>Reports by this user <span className="muted">({u.reportsAccepted} accepted · {u.reportsDeclined} declined)</span></h4>
                {u.reports.length === 0 ? <p className="muted">No reports filed.</p> : (
                  <ul className="rlist tight">{u.reports.map((r) => (
                    <li key={r.id} className="rcard"><div className="rhead"><span className="rtype">{r.contentType}</span><StatusBadge status={r.status} decision={r.decision} /><span className="spacer" /><span className="muted">{fmtDate(r.createdAt)}</span></div>
                      <p className="lang-text">“{r.preview}”</p><p className="muted">{r.reason}</p></li>))}</ul>)}</section>

              <section className="dsec danger-zone"><h4>Danger zone</h4>
                {admin ? <p className="muted">Administrator accounts cannot be deactivated or deleted here.</p> : (
                  <>
                    {u.status !== 'PENDING' && (
                      <div className="dz-row"><div><b>{u.status === 'ACTIVE' ? 'Deactivate account' : 'Reactivate account'}</b>
                        <p className="muted">{u.status === 'ACTIVE' ? 'Signs the user out and blocks sign-in. Data is kept for 30 days.' : 'Lets the user sign in again.'}</p></div>
                        {u.status === 'ACTIVE' ? <button className="btn ghost" onClick={() => setStatus('DEACTIVATED')}>Deactivate</button> : <button className="btn" onClick={() => setStatus('ACTIVE')}>Reactivate</button>}</div>
                    )}
                    <div className="dz-row"><div><b>Delete account permanently</b><p className="muted">Erases the profile, library and reading history. Cannot be undone.</p></div>
                      <button className="btn danger" onClick={() => onDelete(u)}><Icon name="trash" size={15} /> Delete</button></div>
                  </>
                )}
              </section>
            </>
          )}
        </div>
      </aside>
    </>, document.body);
}

const NO_FILTERS = { q: '', status: '', role: '', sort: 'newest', joinedDays: '', inactive: '' };

export default function UsersTab({ onChanged = () => {} }) {
  const [f, setF] = useState(NO_FILTERS);
  const [term, setTerm] = useState('');
  const [page, setPage] = useState(0);
  const [data, setData] = useState({ items: [], totalPages: 0, total: 0 });
  const [open, setOpen] = useState(null);
  const [toDelete, setToDelete] = useState(null);
  const [notice, setNotice] = useState('');
  const [err, setErr] = useState('');

  useEffect(() => { const h = setTimeout(() => { setF((x) => (x.q === term ? x : { ...x, q: term })); if (term !== f.q) setPage(0); }, 300); return () => clearTimeout(h); }, [term]); // eslint-disable-line
  const load = useCallback(() => api(`/api/admin/users?${qs({ ...f, page })}`).then((d) => { setData(d); setErr(''); }).catch((e) => setErr(e.message)), [f, page]);
  useEffect(() => { load(); }, [load]);

  const closeDrawer = useCallback(() => setOpen(null), []);
  const closeDelete = useCallback(() => setToDelete(null), []);
  const deleted = () => { setNotice(`Deleted ${toDelete.name}'s account.`); setToDelete(null); setOpen(null); load(); onChanged(); };

  return (
    <>
      <div className="filters">
        <input type="search" placeholder="Search name or email…" value={term} onChange={(e) => setTerm(e.target.value)} />
        <select value={f.status} onChange={(e) => { setF({ ...f, status: e.target.value }); setPage(0); }}><option value="">All statuses</option><option>ACTIVE</option><option>DEACTIVATED</option><option>PENDING</option></select>
        <select value={f.role} onChange={(e) => { setF({ ...f, role: e.target.value }); setPage(0); }}><option value="">All roles</option><option value="ROLE_USER">Readers</option><option value="ROLE_ADMIN">Admins</option></select>
        <select value={f.joinedDays} onChange={(e) => { setF({ ...f, joinedDays: e.target.value }); setPage(0); }} aria-label="Joined"><option value="">Joined any time</option><option value="7">Joined in last 7 days</option><option value="30">Joined in last 30 days</option></select>
        <select value={f.sort} onChange={(e) => { setF({ ...f, sort: e.target.value }); setPage(0); }} aria-label="Sort"><option value="newest">Newest first</option><option value="oldest">Oldest first</option><option value="name">Name A–Z</option><option value="lastLogin">Last sign-in</option></select>
        <label className="check"><input type="checkbox" checked={f.inactive === 'true'} onChange={(e) => { setF({ ...f, inactive: e.target.checked ? 'true' : '' }); setPage(0); }} /> Inactive 30+ days</label>
        <span className="muted">{data.total} account{data.total === 1 ? '' : 's'}</span>
        <button type="button" className="btn small ghost" onClick={() => { setTerm(''); setF(NO_FILTERS); setPage(0); }}>Clear filters</button>
      </div>
      {notice && <div className="notice ok" role="status">{notice}</div>}
      {err && <p className="error">{err}</p>}
      <div className="scroll-x"><table className="table clickable users-table">
        <thead><tr><th>Name</th><th>Email</th><th>Role</th><th>Status</th><th>Joined</th><th>Last sign-in</th><th className="actions-col">Actions</th></tr></thead>
        <tbody>
          {data.items.map((u) => (
            <tr key={u.id} onClick={() => setOpen(u.id)}>
              <td data-label="Name"><b>{u.name}</b></td><td data-label="Email">{u.email}</td><td data-label="Role">{u.role === 'ROLE_ADMIN' ? 'Admin' : 'Reader'}</td>
              <td data-label="Status"><span className={`badge ${ST[u.status] || 'info'}`}>{u.status}</span></td><td data-label="Joined">{fmtDate(u.createdAt)}</td><td data-label="Last sign-in">{fmtDate(u.lastLoginAt)}</td>
              <td className="actions-col"><div className="row nowrap">
                <button className="btn small ghost" onClick={(e) => { e.stopPropagation(); setOpen(u.id); }}>View</button>
                {u.role !== 'ROLE_ADMIN' && <button className="btn small danger" onClick={(e) => { e.stopPropagation(); setToDelete(u); }} title="Delete account"><Icon name="trash" size={14} /> Delete</button>}
              </div></td>
            </tr>
          ))}
          {data.items.length === 0 && <tr><td colSpan={7} className="muted">No accounts match.</td></tr>}
        </tbody>
      </table></div>
      <Pager page={page} totalPages={data.totalPages} onPage={setPage} />
      {open && <UserDetail id={open} onClose={closeDrawer} onChanged={() => { load(); onChanged(); }} onDelete={setToDelete} />}
      {toDelete && <DeleteDialog user={toDelete} onClose={closeDelete} onDeleted={deleted} />}
    </>
  );
}
