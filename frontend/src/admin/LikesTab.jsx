import { useEffect, useState } from 'react';
import { api } from '../api.js';
import { fmtDate } from '../profile/common.jsx';

const LANG = { en: 'English', te: 'Telugu', hi: 'Hindi' };

export default function LikesTab() {
  const [rows, setRows] = useState(null);
  const [view, setView] = useState('story');
  const [search, setSearch] = useState('');
  const [open, setOpen] = useState(null);
  const [err, setErr] = useState('');
  useEffect(() => { api('/api/admin/likes').then(setRows).catch((e) => setErr(e.message)); }, []);

  if (err) return <p className="error">{err}</p>;
  if (!rows) return <p>Loading…</p>;

  const byStory = view === 'story';
  const groups = new Map();
  rows.forEach((r) => {
    const key = byStory ? r.storyId : r.userId;
    if (!groups.has(key)) groups.set(key, { key, name: byStory ? r.title : r.name, info: byStory ? LANG[r.lang] || r.lang : r.email, items: [] });
    groups.get(key).items.push(r);
  });
  const needle = search.trim().toLowerCase();
  const shown = [...groups.values()]
    .filter((g) => !needle || `${g.name} ${g.info}`.toLowerCase().includes(needle))
    .sort((a, b) => b.items.length - a.items.length);

  return (
    <>
      <div className="filters">
        <button className={`btn small ${byStory ? '' : 'ghost'}`} onClick={() => { setView('story'); setOpen(null); }}>By story</button>
        <button className={`btn small ${byStory ? 'ghost' : ''}`} onClick={() => { setView('user'); setOpen(null); }}>By user</button>
        <input type="search" placeholder={byStory ? 'Search story…' : 'Search name or email…'} value={search} onChange={(e) => setSearch(e.target.value)} />
        <span className="muted">{rows.length} like{rows.length === 1 ? '' : 's'} in total</span>
      </div>
      <div className="scroll-x">
        <table className="table">
          <thead><tr><th>{byStory ? 'Story' : 'User'}</th><th>{byStory ? 'Language' : 'Email'}</th><th>Likes</th><th>Details</th></tr></thead>
          <tbody>
            {shown.map((g) => (
              <tr key={g.key}>
                <td className="lang-text">
                  <b>{g.name}</b>
                  {open === g.key && (
                    <ul className="likelist">
                      {g.items.map((r) => <li key={r.id}>{byStory ? `${r.name} (${r.email})` : `${r.title} · ${LANG[r.lang] || r.lang}`} <span className="muted">{fmtDate(r.likedAt)}</span></li>)}
                    </ul>
                  )}
                </td>
                <td>{g.info}</td><td>{g.items.length}</td>
                <td><button className="btn small ghost" aria-expanded={open === g.key} onClick={() => setOpen(open === g.key ? null : g.key)}>{open === g.key ? 'Hide' : 'View'}</button></td>
              </tr>
            ))}
            {shown.length === 0 && <tr><td colSpan={4} className="muted">No likes yet.</td></tr>}
          </tbody>
        </table>
      </div>
    </>
  );
}
