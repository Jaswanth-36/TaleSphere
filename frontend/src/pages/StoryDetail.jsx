import { useEffect, useRef, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { api } from '../api.js';
import { useApp } from '../context/AppContext.jsx';
import { BookmarkButton, CoverArt, ReportButton, StoryCard, gradFor } from '../components/Cards.jsx';
import { BackgroundPicker, LikeButton, ShareButtons, StoryNav } from '../components/ReaderTools.jsx';
import { CONTENT_LANGS } from '../i18n.js';

export default function StoryDetail() {
  const { id } = useParams();
  const { t, user, changeFontSize } = useApp();
  const [s, setS] = useState(null);
  const [error, setError] = useState('');
  const size = user?.fontSize || 19; // the profile is the single source of truth for reading size
  const [progress, setProgress] = useState(0);
  const [saved, setSaved] = useState(null); // previously saved reading position
  const latest = useRef({ pct: 0, pos: 0 });
  const timer = useRef(null);
  const [focus, setFocus] = useState(false);
  const [bg, setBg] = useState(() => { try { return localStorage.getItem('ts_reader_bg') || ''; } catch { return ''; } });
  const changeBg = (v) => { setBg(v); try { localStorage.setItem('ts_reader_bg', v); } catch { /* not saved */ } };

  useEffect(() => {
    document.body.classList.toggle('focus-read', focus);
    const esc = (e) => { if (e.key === 'Escape') setFocus(false); };
    window.addEventListener('keydown', esc);
    return () => { document.body.classList.remove('focus-read'); window.removeEventListener('keydown', esc); };
  }, [focus]);

  useEffect(() => {
    window.scrollTo(0, 0); setS(null); setSaved(null); setError('');
    api(`/api/stories/${id}`).then(setS).catch((e) => setError(e.message));
    if (localStorage.getItem('ts_token')) {
      api(`/api/reading-progress/${id}`).then((p) => { if (p && p.lastPosition > 200 && p.progressPercent < 98) setSaved(p); }).catch(() => {});
    }
  }, [id]);

  useEffect(() => {
    const flush = () => {
      if (!localStorage.getItem('ts_token')) return;
      api('/api/reading-progress', { method: 'POST',
        body: { storyId: Number(id), progressPercent: latest.current.pct, lastPosition: latest.current.pos } }).catch(() => {});
    };
    const on = () => {
      const h = document.documentElement;
      const pct = Math.min(100, Math.round((h.scrollTop / Math.max(1, h.scrollHeight - h.clientHeight)) * 100));
      setProgress(pct);
      latest.current = { pct, pos: Math.round(h.scrollTop) };
      clearTimeout(timer.current);
      timer.current = setTimeout(flush, 1500); // save shortly after the reader stops scrolling
    };
    window.addEventListener('scroll', on, { passive: true });
    return () => { window.removeEventListener('scroll', on); clearTimeout(timer.current); };
  }, [id]);

  if (error) return <p className="error">{error}</p>;
  if (!s) return <p>{t('loading')}</p>;
  const label = (c) => CONTENT_LANGS.find((l) => l.code === c)?.label || c;

  return (
    <article className="reader">
      <div className="progress" style={{ width: `${progress}%` }} />
      <Link className="backlink" to="/stories">← {t('stories')}</Link>
      <div className="cover wide" style={{ background: s.coverUrl ? undefined : gradFor(s.category) }}>
        <CoverArt url={s.coverUrl} filter={s.coverFilter} lazy={false} />
        <span>{s.category}</span>
      </div>
      <h1 className="lang-text">{s.title}</h1>
      <p className="muted">{s.readMinutes} {t('min')} · {s.wordCount} {t('words')} · {s.views} {t('viewCount')}</p>
      {saved && <button className="btn small light-btn" onClick={() => window.scrollTo({ top: saved.lastPosition, behavior: 'smooth' })}>↧ {t('resume')} ({saved.progressPercent}%)</button>}
      <div className="row">
        <LikeButton storyId={s.id} />
        <BookmarkButton type="STORY" id={s.id} />
        <ShareButtons title={s.title} />
        <ReportButton type="STORY" id={s.id} />
        <span className="spacer" />
        <button className="btn small ghost" onClick={() => changeFontSize(size - 1)}>A−</button>
        <button className="btn small ghost" onClick={() => changeFontSize(size + 1)}>A+</button>
      </div>
      <div className="reader-tools">
        <span className="spacer" />
        <BackgroundPicker value={bg} onChange={changeBg} />
        <button type="button" className="btn small ghost" aria-pressed={focus} onClick={() => setFocus(!focus)}>{focus ? t('exitFocus') : t('focus')}</button>
      </div>
      <div className={bg ? `paper ${bg}` : undefined}>
        <div className="story-body lang-text" style={{ fontSize: size }}>
          {s.body.split('\n\n').map((p, i) => <p key={i}>{p}</p>)}
        </div>
        {s.moral && <aside className="moral lang-text"><strong>{t('moral')}:</strong> {s.moral}</aside>}
      </div>
      {s.otherEditions.length > 0 && (
        <p className="muted">{t('otherEditions')}: {s.otherEditions.map((e) => <Link key={e.id} className="chip plain" to={`/stories/${e.id}`}>{label(e.lang)}</Link>)}</p>
      )}
      <StoryNav storyId={s.id} />
      {progress > 30 && <button type="button" className="btn small to-top" onClick={() => window.scrollTo({ top: 0, behavior: 'smooth' })}>↑ {t('top')}</button>}
      {s.related.length > 0 && (<><h2>{t('related')}</h2><div className="grid">{s.related.map((r) => <StoryCard key={r.id} s={r} />)}</div></>)}
    </article>
  );
}
