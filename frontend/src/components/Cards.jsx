import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useApp } from '../context/AppContext.jsx';
import { api, img } from '../api.js';
import { coverCss } from '../coverFilters.js';
import { Icon } from './Icons.jsx';

const GRADS = [
  'linear-gradient(135deg,#2563eb,#7c3aed)', 'linear-gradient(135deg,#0ea5e9,#6366f1)',
  'linear-gradient(135deg,#7c3aed,#db2777)', 'linear-gradient(135deg,#0891b2,#2563eb)',
  'linear-gradient(135deg,#4f46e5,#06b6d4)', 'linear-gradient(135deg,#9333ea,#3b82f6)',
];
export const gradFor = (s = '') => GRADS[[...s].reduce((a, c) => a + c.charCodeAt(0), 0) % GRADS.length];

function useSave(type, id) {
  const { user, t, bookmarkOf, toggleBookmark } = useApp();
  const nav = useNavigate();
  const on = !!bookmarkOf(type, id);
  const click = async (e) => {
    e?.preventDefault(); e?.stopPropagation();
    if (!user) { nav('/login', { state: { notice: t('needLogin') } }); return; }
    await toggleBookmark(type, id);
  };
  return [on, click];
}

export function BookmarkButton({ type, id }) {
  const { t } = useApp();
  const [on, click] = useSave(type, id);
  return (
    <button className={`btn small ${on ? '' : 'ghost'} with-ico`} onClick={click}>
      <Icon name="bookmark" size={15} filled={on} />{on ? t('saved') : t('save')}
    </button>
  );
}

/** Round bookmark symbol that sits on a card corner. */
export function SaveIcon({ type, id }) {
  const { t } = useApp();
  const [on, click] = useSave(type, id);
  return (
    <button className={`save-ico ${on ? 'on' : ''}`} onClick={click} aria-pressed={on}
      title={on ? t('saved') : t('save')} aria-label={on ? t('saved') : t('save')}>
      <Icon name="bookmark" size={18} filled={on} />
    </button>
  );
}

export function ReportButton({ type, id }) {
  const { user, t } = useApp();
  const nav = useNavigate();
  const [open, setOpen] = useState(false);
  const [reason, setReason] = useState('Inappropriate');
  const [details, setDetails] = useState('');
  const [msg, setMsg] = useState('');
  const reasons = [['Inappropriate', t('reasonInappropriate')], ['Copyright', t('reasonCopyright')], ['Wrong information', t('reasonWrong')], ['Other', t('reasonOther')]];
  const send = async () => {
    try { const r = await api('/api/reports', { method: 'POST', body: { contentType: type, contentId: id, reason, details } }); setMsg(r.message); setOpen(false); }
    catch (e) { setMsg(e.message); }
  };
  if (msg) return <span className="muted">{msg} <Link to="/profile?tab=reports">{t('myReports')}</Link></span>;
  if (!open) return <button className="btn small ghost" onClick={() => (user ? setOpen(true) : nav('/login'))}>⚑ {t('report')}</button>;
  return (
    <span className="row">
      <select value={reason} onChange={(e) => setReason(e.target.value)}>{reasons.map(([v, l]) => <option key={v} value={v}>{l}</option>)}</select>
      <input value={details} maxLength={500} placeholder="Tell us what is wrong (optional)" aria-label="details" onChange={(e) => setDetails(e.target.value)} />
      <button className="btn small" onClick={send}>{t('send')}</button>
      <button className="btn small ghost" onClick={() => setOpen(false)}>{t('cancel')}</button>
    </span>
  );
}

export function CopyButton({ text }) {
  const { t } = useApp();
  const [done, setDone] = useState(false);
  return (
    <button className="btn small ghost" onClick={async () => {
      try { await navigator.clipboard.writeText(text); setDone(true); setTimeout(() => setDone(false), 1500); } catch { /* ignore */ }
    }}>{done ? t('copied') : t('copy')}</button>
  );
}

/**
 * Story artwork shown whole (never cropped): the picture sits centred at its true shape,
 * and a blurred copy of it fills the rest of the frame so the edges blend in neatly.
 */
export function CoverArt({ url, filter, lazy = true }) {
  if (!url) return null;
  const src = img(url, 1200);
  const css = coverCss(filter) || 'brightness(1)';
  return (
    <>
      <img className="cover-bg" src={src} alt="" aria-hidden="true" loading={lazy ? 'lazy' : undefined} style={{ '--cf': css }} />
      <img className="cover-art" src={src} alt="" loading={lazy ? 'lazy' : undefined} width="1200" height="220" style={{ '--cf': css }} />
    </>
  );
}

export function StoryCard({ s }) {
  const { t } = useApp();
  return (
    <article className="card story">
      <div className="cover" style={{ background: s.coverUrl ? undefined : gradFor(s.category) }}>
        <CoverArt url={s.coverUrl} filter={s.coverFilter} />
        <Link className="cover-link" to={`/stories/${s.id}`} aria-label={`${t('read')}: ${s.title}`} />
        <SaveIcon type="STORY" id={s.id} />
      </div>
      <div className="story-body">
        <span className="cat">{s.category}</span>
        <h3 className="lang-text"><Link to={`/stories/${s.id}`}>{s.title}</Link></h3>
        {s.description && <p className="desc lang-text">{s.description}</p>}
        <div className="meta">{s.readMinutes} {t('min')} · {s.wordCount} {t('words')}</div>
      </div>
    </article>
  );
}

export function QuoteCard({ q }) {
  return (
    <figure className="card quote" style={{ borderImage: gradFor(q.category) + ' 1' }}>
      <blockquote className="lang-text">“{q.text}”</blockquote>
      <figcaption className="muted">{q.category} · {q.attribution}</figcaption>
      <div className="action-box" role="group" aria-label="Quote actions"><BookmarkButton type="QUOTE" id={q.id} /><CopyButton text={`“${q.text}” — ${q.attribution}`} /><ReportButton type="QUOTE" id={q.id} /></div>
    </figure>
  );
}

export function MemeCard({ m }) {
  if (m.imageUrl) {
    return (
      <figure className="card meme">
        <img src={img(m.imageUrl, 700)} alt={m.altText || m.caption} loading="lazy" />
        <p className="lang-text pad">{m.caption}</p>
        <figcaption className="muted pad">{m.category}</figcaption>
        <div className="action-box pad" role="group" aria-label="Meme actions"><BookmarkButton type="MEME" id={m.id} /><CopyButton text={m.caption} /><ReportButton type="MEME" id={m.id} /></div>
      </figure>
    );
  }
  return (
    <figure className="card meme meme-grad" style={{ background: gradFor(m.category) }}>
      <blockquote className="lang-text">{m.caption}</blockquote>
      <figcaption>{m.category}</figcaption>
      <div className="action-box" role="group" aria-label="Meme actions"><BookmarkButton type="MEME" id={m.id} /><CopyButton text={m.caption} /><ReportButton type="MEME" id={m.id} /></div>
    </figure>
  );
}

export function Pager({ page, totalPages, onPage }) {
  const { t } = useApp();
  if (totalPages <= 1) return null;
  return (
    <div className="pager">
      <button className="btn small ghost" disabled={page === 0} onClick={() => onPage(page - 1)}>{t('prev')}</button>
      <span>{t('page')} {page + 1} / {totalPages}</span>
      <button className="btn small ghost" disabled={page + 1 >= totalPages} onClick={() => onPage(page + 1)}>{t('next')}</button>
    </div>
  );
}
