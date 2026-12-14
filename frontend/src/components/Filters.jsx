import { useCallback, useEffect, useState } from 'react';
import { api } from '../api.js';
import { useApp } from '../context/AppContext.jsx';
import { LANGS } from '../i18n.js';

/** Search box that reports the value after the user pauses typing. */
export function SearchBox({ value, onSearch, placeholder }) {
  const [text, setText] = useState(value);
  useEffect(() => { setText(value); }, [value]);
  useEffect(() => {
    if (text === value) return undefined;
    const h = setTimeout(() => onSearch(text), 300);
    return () => clearTimeout(h);
  }, [text]); // eslint-disable-line
  return <input type="search" value={text} onChange={(e) => setText(e.target.value)} placeholder={placeholder} aria-label={placeholder} />;
}

export function Chips({ label, options, value, onChange }) {
  return (
    <div className="chipbar" role="group" aria-label={label}>
      {options.map(([v, text]) => (
        <button type="button" key={v} className={v === value ? 'on' : ''} aria-pressed={v === value} onClick={() => onChange(v)}>{text}</button>
      ))}
    </div>
  );
}

export function ResultBar({ total, active, onClear }) {
  const { t } = useApp();
  return (
    <div className="resultbar">
      <span className="muted" role="status">{total === undefined ? '' : `${t('results')}: ${total}`}</span>
      {active && <button type="button" className="btn small ghost" onClick={onClear}>{t('clear')}</button>}
    </div>
  );
}

/** Loads one page of a list. The page goes back to 1 when the filters change; late replies are ignored. */
export function useList(url) {
  const [pos, setPos] = useState({ url, page: 0 });
  const page = pos.url === url ? pos.page : 0;
  const [data, setData] = useState(null);
  const [error, setError] = useState('');
  const [tries, setTries] = useState(0);
  useEffect(() => {
    let live = true;
    setError('');
    api(`${url}&page=${page}`)
      .then((d) => { if (live) setData(d); })
      .catch((e) => { if (live) { setData(null); setError(e.message); } });
    return () => { live = false; };
  }, [url, page, tries]);
  const setPage = useCallback((p) => setPos({ url, page: p }), [url]);
  const retry = useCallback(() => setTries((n) => n + 1), []);
  return { data, error, setPage, retry };
}

export function ListState({ data, error, retry, children }) {
  const { t } = useApp();
  if (error) return <div className="card empty-state" role="alert"><p className="error">{error}</p><button className="btn small" onClick={retry}>{t('retry')}</button></div>;
  if (!data) return <p>{t('loading')}</p>;
  if (data.items.length === 0) return <div className="card empty-state"><p>{t('none')}</p></div>;
  return children;
}

const TABLE_TYPES = [['stories', 'Stories'], ['quotes', 'Quotes'], ['memes', 'Memes']];
let tableCache = null; // counts rarely change; keep them for the session so the table appears instantly

/** Plain table: how many Stories, Quotes and Memes exist in each language. Click a row to read in that language. */
export function LanguageTable() {
  const { content, setContent } = useApp();
  const [counts, setCounts] = useState(tableCache);
  useEffect(() => {
    let live = true;
    Promise.all(LANGS.flatMap(({ code }) => TABLE_TYPES.map(([type]) =>
      api(`/api/${type}?language=${code}&size=1`).then((d) => [code, type, d.total ?? 0]).catch(() => [code, type, 0]))))
      .then((rows) => {
        const out = {};
        rows.forEach(([c, t, n]) => { (out[c] = out[c] || {})[t] = n; });
        tableCache = out;
        if (live) setCounts(out);
      });
    return () => { live = false; };
  }, []);
  const n = (code, type) => (counts ? counts[code]?.[type] ?? 0 : '…');
  const rowTotal = (code) => (counts ? TABLE_TYPES.reduce((s, [t]) => s + (counts[code]?.[t] ?? 0), 0) : '…');
  const colTotal = (type) => (counts ? LANGS.reduce((s, { code }) => s + (counts[code]?.[type] ?? 0), 0) : '…');
  const grand = counts ? LANGS.reduce((s, { code }) => s + rowTotal(code), 0) : '…';
  return (
    <div className="langtable-wrap">
      <table className="langtable">
        <caption>Content available in each language <span>(click a row to read in that language)</span></caption>
        <thead>
          <tr><th scope="col">Language</th>{TABLE_TYPES.map(([t, l]) => <th key={t} scope="col">{l}</th>)}<th scope="col">Total</th></tr>
        </thead>
        <tbody>
          {LANGS.map(({ code, label }) => (
            <tr key={code} className={content === code ? 'current' : ''} onClick={() => setContent(code)} tabIndex={0}
              onKeyDown={(e) => { if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); setContent(code); } }} aria-selected={content === code}>
              <th scope="row">{content === code && <span className="lt-tick" aria-hidden="true">✓</span>}{label}</th>
              {TABLE_TYPES.map(([t]) => <td key={t}>{n(code, t)}</td>)}
              <td className="lt-total">{rowTotal(code)}</td>
            </tr>
          ))}
        </tbody>
        <tfoot>
          <tr><th scope="row">All languages</th>{TABLE_TYPES.map(([t]) => <td key={t}>{colTotal(t)}</td>)}<td className="lt-total">{grand}</td></tr>
        </tfoot>
      </table>
    </div>
  );
}
