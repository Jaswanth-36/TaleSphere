import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api.js';
import { useApp } from '../context/AppContext.jsx';

export function ShareButtons({ title }) {
  const { t } = useApp();
  const [done, setDone] = useState(false);
  const url = window.location.href;
  const share = async () => {
    try {
      if (navigator.share) await navigator.share({ title, url });
      else { await navigator.clipboard.writeText(url); setDone(true); setTimeout(() => setDone(false), 1500); }
    } catch { /* the reader closed the share menu */ }
  };
  return (
    <>
      <button type="button" className="btn small ghost" onClick={share}>↗ {done ? t('copied') : t('share')}</button>
    </>
  );
}

export function LikeButton({ storyId }) {
  const { t } = useApp();
  const [state, setState] = useState(null);
  const [busy, setBusy] = useState(false);
  useEffect(() => {
    let live = true;
    setState(null);
    api(`/api/stories/${storyId}/like`).then((d) => { if (live) setState(d); }).catch(() => {});
    return () => { live = false; };
  }, [storyId]);
  if (!state) return null;
  const toggle = async () => {
    setBusy(true);
    try { setState(await api(`/api/stories/${storyId}/like`, { method: state.liked ? 'DELETE' : 'PUT' })); } catch { /* keep the old state */ }
    setBusy(false);
  };
  return (
    <button type="button" className={`btn small ghost like${state.liked ? ' on' : ''}`} aria-pressed={state.liked} disabled={busy} onClick={toggle}>
      {state.liked ? '♥' : '♡'} {t('like')} · {state.count}
    </button>
  );
}

export function BackgroundPicker({ value, onChange }) {
  const { t } = useApp();
  return (
    <label className="bgpick">{t('background')}
      <select value={value} onChange={(e) => onChange(e.target.value)}>
        <option value="">{t('standard')}</option><option value="white">{t('white')}</option>
        <option value="cream">{t('cream')}</option><option value="dark">{t('dark')}</option>
      </select>
    </label>
  );
}

export function StoryNav({ storyId }) {
  const { t } = useApp();
  const [n, setN] = useState({});
  useEffect(() => {
    let live = true;
    setN({});
    api(`/api/stories/${storyId}/neighbors`).then((d) => { if (live) setN(d); }).catch(() => {});
    return () => { live = false; };
  }, [storyId]);
  if (!n.previous && !n.next) return null;
  return (
    <nav className="storynav" aria-label={t('stories')}>
      {n.previous ? <Link className="card" to={`/stories/${n.previous.id}`}><span className="muted">← {t('prevStory')}</span><b className="lang-text">{n.previous.title}</b></Link> : <span />}
      {n.next ? <Link className="card right" to={`/stories/${n.next.id}`}><span className="muted">{t('nextStory')} →</span><b className="lang-text">{n.next.title}</b></Link> : <span />}
    </nav>
  );
}
