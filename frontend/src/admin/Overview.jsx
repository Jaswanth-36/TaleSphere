import { useEffect, useState } from 'react';
import { api } from '../api.js';
import { Icon } from '../components/Icons.jsx';

const KPIS = [
  ['usersActive', 'Active readers', 'users'],
  ['usersNew7d', 'New in last 7 days', 'users'],
  ['openReports', 'Reports to review', 'flag', true],
  ['resolvedReports', 'Reports answered', 'check'],
  ['bookmarksTotal', 'Items saved by readers', 'bookmark'],
  ['mediaAssets', 'Images in library', 'chart'],
  ['usersDeactivated', 'Deactivated accounts', 'user'],
  ['usersPending', 'Waiting for email check', 'inbox'],
];

const TYPES = [['stories', 'Stories', 'book'], ['quotes', 'Quotes', 'quote'], ['memes', 'Memes', 'smile']];
const LANGS = [['en', 'English'], ['te', 'Telugu'], ['hi', 'Hindi']];
const STATES = [['PUBLISHED', 'Published'], ['DRAFT', 'Draft'], ['ARCHIVED', 'Archived']];

export default function Overview({ stats, onNew, onGo }) {
  const top = Object.entries(stats).filter(([k]) => k.startsWith('topViewed')).map(([, v]) => v);
  const row = (label, key) => (
    <tr key={key}><th>{label}</th>{['PUBLISHED', 'DRAFT', 'ARCHIVED'].map((s) => <td key={s}>{stats[`${key}${s}`] ?? 0}</td>)}</tr>
  );
  // how many items exist in each language (counted from the admin content lists)
  const [byLang, setByLang] = useState(null);
  useEffect(() => {
    let live = true;
    Promise.all(TYPES.map(([key]) => api(`/api/admin/content/${key}`).catch(() => [])))
      .then((lists) => {
        if (!live) return;
        const out = {};
        TYPES.forEach(([key], i) => { out[key] = {}; (lists[i] || []).forEach((x) => { out[key][x.lang] = (out[key][x.lang] || 0) + 1; }); });
        setByLang(out);
      });
    return () => { live = false; };
  }, [stats]);
  const langCount = (key, l) => byLang?.[key]?.[l] ?? 0;
  const langTotal = (l) => TYPES.reduce((n, [key]) => n + langCount(key, l), 0);
  const count = (key, s) => Number(stats[`${key}${s}`] ?? 0);
  const totalOf = (key) => STATES.reduce((n, [s]) => n + count(key, s), 0);
  const grand = TYPES.reduce((n, [key]) => n + totalOf(key), 0);
  return (
    <>
      <section className="totals" aria-label="Content totals">
        <button type="button" className="total-box grand" onClick={() => onGo('content')}>
          <span className="total-label">Total content</span>
          <b className="total-num">{grand}</b>
          <span className="total-sub">Stories + Quotes + Memes</span>
        </button>
        {TYPES.map(([key, label, ic]) => (
          <button type="button" key={key} className={`total-box ${key}`} onClick={() => onGo('content')}>
            <span className="total-label"><Icon name={ic} size={18} /> {label}</span>
            <b className="total-num">{totalOf(key)}</b>
            <span className="total-sub">{STATES.map(([s, l]) => `${l} ${count(key, s)}`).join(' · ')}</span>
          </button>
        ))}
      </section>

      <section className="lang-totals" aria-label="Content by language">
        <h3 className="lang-title">Content by language</h3>
        <div className="lang-grid">
          {LANGS.map(([l, name]) => (
            <div key={l} className={`lang-box ${l}`}>
              <div className="lang-head"><span className="lang-name">{name}</span><b className="lang-total">{byLang ? langTotal(l) : '…'}</b></div>
              <ul className="lang-rows">
                {TYPES.map(([key, label]) => (
                  <li key={key}><span>{label}</span><b>{byLang ? langCount(key, l) : '…'}</b></li>
                ))}
              </ul>
            </div>
          ))}
        </div>
      </section>

      <div className="kpis">
        {KPIS.map(([k, label, ic, alert]) => (
          <button key={k} className={`kpi${alert && stats[k] > 0 ? ' alert' : ''}`} onClick={() => onGo(k.includes('eport') ? 'reports' : k.startsWith('users') ? 'users' : k === 'mediaAssets' ? 'media' : 'overview')}>
            <Icon name={ic} size={20} /><b>{new Intl.NumberFormat('en', { notation: 'compact', maximumFractionDigits: 1 }).format(stats[k] ?? 0)}</b><span>{label}</span>
          </button>
        ))}
      </div>

      <div className="two-col">
        <section className="pcard">
          <h2>Add new content</h2>
          <p className="muted">Published items appear for readers immediately.</p>
          <div className="row">
            <button className="btn" onClick={() => onNew('stories')}><Icon name="book" size={16} /> New story</button>
            <button className="btn" onClick={() => onNew('quotes')}><Icon name="quote" size={16} /> New quote</button>
            <button className="btn" onClick={() => onNew('memes')}><Icon name="smile" size={16} /> New meme</button>
          </div>
          <h3>Most viewed stories</h3>
          {top.length ? <ol className="toplist">{top.map((v) => <li key={v}>{v}</li>)}</ol> : <p className="muted">No views yet.</p>}
        </section>

        <section className="pcard">
          <h2>Content library</h2>
          <table className="table mini">
            <thead><tr><th /><th>Published</th><th>Draft</th><th>Archived</th></tr></thead>
            <tbody>{row('Stories', 'stories')}{row('Quotes', 'quotes')}{row('Memes', 'memes')}</tbody>
          </table>
        </section>
      </div>
    </>
  );
}
