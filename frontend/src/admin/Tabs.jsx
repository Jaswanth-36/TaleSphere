import { useCallback, useEffect, useState } from 'react';
import { api, img, uploadImage } from '../api.js';
import { CONTENT_LANGS } from '../i18n.js';
import { MemeEditor, QuoteEditor, StoryEditor } from './Editors.jsx';

export function ContentTab({ reload, request }) {
  const [type, setType] = useState('stories');
  const [lang, setLang] = useState('');
  const [status, setStatus] = useState('');
  const [items, setItems] = useState([]);
  const [editing, setEditing] = useState(null); // { type, id|null }
  const [err, setErr] = useState('');
  const [search, setSearch] = useState('');

  // Another tab (overview, reports) can ask this one to open an editor.
  useEffect(() => { if (request) { setType(request.type); setEditing({ type: request.type, id: request.id }); } }, [request]);

  const load = useCallback(async () => {
    try { setItems(await api(`/api/admin/content/${type}`)); setErr(''); } catch (e) { setErr(e.message); }
  }, [type]);
  useEffect(() => { load(); }, [load]);

  const done = () => { setEditing(null); load(); reload(); };
  const act = async (fn) => { try { await fn(); load(); reload(); } catch (e) { setErr(e.message); } };
  const setSt = (id, v) => act(() => api(`/api/admin/${type}/${id}/status?value=${v}`, { method: 'POST' }));
  const del = (id) => { if (window.confirm(`Delete edition #${id} permanently?`)) act(() => api(`/api/admin/${type}/${id}`, { method: 'DELETE' })); };

  if (editing) {
    const E = { stories: StoryEditor, quotes: QuoteEditor, memes: MemeEditor }[editing.type];
    return <E key={`${editing.type}-${editing.id}`} id={editing.id} onDone={done} onOpen={(id) => setEditing({ type: editing.type, id })} />;
  }
  const needle = search.trim().toLowerCase();
  const shown = items.filter((i) => (!lang || i.lang === lang) && (!status || i.status === status)
    && (!needle || `${i.title} ${i.category}`.toLowerCase().includes(needle)));
  return (
    <>
      <div className="filters">
        {['stories', 'quotes', 'memes'].map((x) => <button key={x} className={`btn small ${x === type ? '' : 'ghost'}`} onClick={() => setType(x)}>{x}</button>)}
        <select value={lang} onChange={(e) => setLang(e.target.value)}><option value="">All languages</option>{CONTENT_LANGS.map((l) => <option key={l.code} value={l.code}>{l.label}</option>)}</select>
        <select value={status} onChange={(e) => setStatus(e.target.value)}><option value="">All statuses</option><option>PUBLISHED</option><option>DRAFT</option><option>ARCHIVED</option></select>
        <input type="search" placeholder="Search title or category…" value={search} onChange={(e) => setSearch(e.target.value)} />
        <button className="btn small" onClick={() => setEditing({ type, id: null })}>+ New {type.slice(0, -1)}</button>
      </div>
      {err && <p className="error">{err}</p>}
      <div className="scroll-x">
        <table className="table">
          <thead><tr><th>ID</th><th>Lang</th><th>Category</th><th>Text</th><th>Status</th><th>Actions</th></tr></thead>
          <tbody>
            {shown.map((i) => (
              <tr key={i.id}>
                <td>{i.id}</td><td>{i.lang}</td><td>{i.category}</td>
                <td className="lang-text">{i.title.length > 60 ? i.title.slice(0, 60) + '…' : i.title}</td><td><span className={`badge ${i.status === 'PUBLISHED' ? 'ok' : i.status === 'DRAFT' ? 'warn' : 'info'}`}>{i.status}</span></td>
                <td className="row">
                  <button className="btn small ghost" onClick={() => setEditing({ type, id: i.id })}>Edit</button>
                  {type === 'stories' && i.status === 'PUBLISHED' && <a className="btn small ghost" href={`/stories/${i.id}`} target="_blank" rel="noreferrer">View live</a>}
                  {i.status === 'PUBLISHED'
                    ? <button className="btn small ghost" onClick={() => setSt(i.id, 'DRAFT')}>Unpublish</button>
                    : <button className="btn small" onClick={() => setSt(i.id, 'PUBLISHED')}>Publish</button>}
                  {i.status !== 'ARCHIVED' && <button className="btn small ghost" onClick={() => setSt(i.id, 'ARCHIVED')}>Archive</button>}
                  <button className="btn small danger" onClick={() => del(i.id)}>Delete</button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </>
  );
}

export function MediaTab() {
  const [items, setItems] = useState([]);
  const [err, setErr] = useState('');
  const [busy, setBusy] = useState(false);
  const load = useCallback(() => api('/api/admin/media').then(setItems).catch((e) => setErr(e.message)), []);
  useEffect(() => { load(); }, [load]);
  const up = async (e) => {
    const file = e.target.files[0]; if (!file) return;
    setBusy(true); setErr('');
    try { await uploadImage(file); await load(); } catch (x) { setErr(x.message); }
    setBusy(false); e.target.value = '';
  };
  const del = async (m) => {
    const used = m.usedBy > 0 ? `It is used by ${m.usedBy} item(s), which will be left without an image. ` : '';
    if (!window.confirm(`Delete this image permanently? ${used}It cannot be recovered.`)) return;
    setErr('');
    try { await api(`/api/admin/media/${m.id}?force=${m.usedBy > 0}`, { method: 'DELETE' }); setItems((xs) => xs.filter((x) => x.id !== m.id)); }
    catch (x) { setErr(x.message); }
  };
  return (
    <>
      <div className="filters"><input type="file" accept="image/jpeg,image/png,image/webp,image/gif" onChange={up} disabled={busy} />{busy && <span>Uploading…</span>}</div>
      <p className="muted">Images max 2 MB (JPEG, PNG, WebP, GIF). Compress before uploading; delivery uses automatic format and quality.</p>
      {err && <p className="error">{err}</p>}
      <div className="grid">
        {items.map((m) => (
          <div key={m.id} className="card pad-card">
            <img className="thumb wide-thumb" src={img(m.secureUrl, 400)} alt="" loading="lazy" />
            <p className="muted">{m.width}×{m.height} · {Math.round(m.bytes / 1024)} KB · used {m.usedBy}×</p>
            <div className="row" style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
              <button className="btn small ghost" onClick={() => navigator.clipboard.writeText(m.secureUrl)}>Copy URL</button>
              <button className="btn small ghost" onClick={() => del(m)}>Delete</button>
            </div>
          </div>
        ))}
      </div>
    </>
  );
}

export function AuditTab() {
  const [items, setItems] = useState([]);
  useEffect(() => { api('/api/admin/audit').then(setItems).catch(() => {}); }, []);
  return (
    <div className="scroll-x"><table className="table">
      <thead><tr><th>When (UTC)</th><th>Admin</th><th>Action</th><th>Entity</th></tr></thead>
      <tbody>{items.map((l) => <tr key={l.id}><td>{String(l.at).replace('T', ' ').slice(0, 19)}</td><td>{l.actorId}</td><td>{l.action}</td><td>{l.entityType} #{l.entityId}</td></tr>)}</tbody>
    </table></div>
  );
}
