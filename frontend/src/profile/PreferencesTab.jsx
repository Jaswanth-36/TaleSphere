import { useState } from 'react';
import { useApp } from '../context/AppContext.jsx';
import { LANGS, CONTENT_LANGS } from '../i18n.js';
import { Notice, Spinner } from '../components/AuthParts.jsx';
import { Icon } from '../components/Icons.jsx';

const SAMPLE = {
  en: 'Once upon a time, a small bird learned that kindness travels farther than wings.',
  te: 'ఒకప్పుడు ఒక చిన్న పక్షి దయ రెక్కల కంటే దూరం ప్రయాణిస్తుందని తెలుసుకుంది.',
  hi: 'एक समय की बात है, एक छोटी चिड़िया ने जाना कि दया पंखों से भी दूर तक जाती है।',
};

export default function PreferencesTab() {
  const { user, updateProfile, t } = useApp();
  const initial = { interfaceLanguage: user.interfaceLanguage, preferredLanguage: user.preferredLanguage, theme: user.theme,
    fontSize: user.fontSize, emailNotifications: user.emailNotifications };
  const [f, setF] = useState(initial);
  const [busy, setBusy] = useState(false);
  const [ok, setOk] = useState('');
  const [err, setErr] = useState('');
  const dirty = Object.keys(initial).some((k) => f[k] !== user[k]);
  const set = (k, v) => { setF({ ...f, [k]: v }); setOk(''); };

  const save = async (e) => {
    e.preventDefault(); setBusy(true); setErr(''); setOk('');
    try { await updateProfile(f); setOk(t('saved2')); } catch (x) { setErr(x.message); }
    setBusy(false);
  };

  return (
    <form className="pcard" onSubmit={save}>
      <h2>Preferences</h2>
      <p className="muted">Saved to your account, so they follow you to every device.</p>
      <div className="two">
        <label className="field"><span>{t('uiLang')}</span>
          <select value={f.interfaceLanguage} onChange={(e) => set('interfaceLanguage', e.target.value)}>{LANGS.map((l) => <option key={l.code} value={l.code}>{l.label}</option>)}</select></label>
        <label className="field"><span>{t('contentLang')}</span>
          <select value={f.preferredLanguage} onChange={(e) => set('preferredLanguage', e.target.value)}>{CONTENT_LANGS.map((l) => <option key={l.code} value={l.code}>{l.label}</option>)}</select></label>
      </div>

      <div className="field"><span>{t('theme')}</span>
        <div className="seg" role="radiogroup" aria-label={t('theme')}>
          {[['light', 'sun', t('light')], ['dark', 'moon', t('dark')]].map(([v, ic, l]) => (
            <button type="button" key={v} role="radio" aria-checked={f.theme === v} className={f.theme === v ? 'on' : ''} onClick={() => set('theme', v)}>
              <Icon name={ic} size={16} /> {l}</button>
          ))}
        </div>
      </div>

      <div className="field"><span>{t('fontSize')}: <b>{f.fontSize}px</b></span>
        <input type="range" min="15" max="30" value={f.fontSize} onChange={(e) => set('fontSize', Number(e.target.value))} />
        <p className="sample lang-text" style={{ fontSize: f.fontSize }}>{SAMPLE[f.preferredLanguage] || SAMPLE.en}</p></div>

      <label className="switch-row">
        <input type="checkbox" checked={f.emailNotifications} onChange={(e) => set('emailNotifications', e.target.checked)} />
        <span><b>{t('notifications')}</b><small className="muted">Answers to your reports and important account notices.</small></span>
      </label>

      {err && <Notice>{err}</Notice>}{ok && <Notice kind="ok">{ok}</Notice>}
      <div className="row"><button className="btn" disabled={busy || !dirty}>{busy ? <Spinner /> : t('saveChanges')}</button>
        {dirty && !busy && <button type="button" className="btn ghost" onClick={() => setF(initial)}>Discard</button>}</div>
    </form>
  );
}
