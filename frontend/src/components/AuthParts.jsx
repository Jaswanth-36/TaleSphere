import { useEffect, useLayoutEffect, useRef, useState } from 'react';
import { LogoMark } from './Icons.jsx';
import { Link } from 'react-router-dom';
import { useApp } from '../context/AppContext.jsx';
import { LANGS } from '../i18n.js';

/** Hides most of an email's local part: 23*****08@srecnandyal.edu.in (display only). */
export function maskEmail(email = '') {
  const [local, domain] = String(email).split('@');
  if (!domain) return email;
  const keep = local.length <= 4 ? 1 : 2;
  const hidden = Math.max(local.length - keep * 2, 3);
  const masked = local.length <= 2
    ? local[0] + '*'
    : local.slice(0, keep) + '*'.repeat(hidden) + (local.length > 4 ? local.slice(-keep) : '');
  return masked + '@' + domain;
}

/** Pins the auth page over the whole window and shrinks the card if needed, so the page never scrolls. */
function useFitScreen() {
  const stage = useRef(null);
  const card = useRef(null);
  useLayoutEffect(() => {
    const s = stage.current;
    const c = card.current;
    window.scrollTo(0, 0);
    document.documentElement.classList.add('auth-lock');
    const fit = () => {
      // Floor of 0.7 keeps text readable; below that (e.g. phone keyboard open) the stage itself scrolls.
      const scale = Math.max(0.7, Math.min(1, (s.clientHeight - 20) / c.offsetHeight));
      c.style.setProperty('--fit', scale);
      s.classList.toggle('overflowing', c.offsetHeight * scale > s.clientHeight - 8);
    };
    fit();
    const ro = new ResizeObserver(fit);
    ro.observe(c);
    ro.observe(s);
    window.addEventListener('resize', fit);
    return () => {
      ro.disconnect();
      window.removeEventListener('resize', fit);
      document.documentElement.classList.remove('auth-lock');
    };
  }, []);
  return { stage, card };
}

/** Frame shared by every auth page: globe backdrop with the form card. */
export function AuthShell({ title, subtitle, step, steps, children, footer }) {
  const { stage, card } = useFitScreen();
  const { t, ui, setUi } = useApp();
  return (
    <div className="auth-stage" ref={stage}>
    <Link to="/" className="scene-art" aria-label="TaleSphere" />
    <span className="scene-art right" aria-hidden="true" />
    <select className="scene-lang" value={ui} onChange={(e) => setUi(e.target.value)} aria-label={t('uiLang')}>
      {LANGS.map((l) => <option key={l.code} value={l.code}>{l.label}</option>)}
    </select>
    <div className="auth" ref={card}>
      <section className="auth-form">
        <div className="auth-card">
          <img className="auth-logo-img" src="/art/logo-stacked.png" alt="TaleSphere" width="478" height="300" />
          {steps && (
            <ol className="steps" aria-label="progress">
              {steps.map((s, i) => (
                <li key={s} className={i + 1 === step ? 'on' : i + 1 < step ? 'done' : ''}>
                  <b>{i + 1 < step ? '✓' : i + 1}</b><span>{s}</span>
                </li>
              ))}
            </ol>
          )}
          <h1>{title}</h1>
          {subtitle && <p className="muted lead">{subtitle}</p>}
          {children}
          {footer && <div className="auth-foot">{footer}</div>}
        </div>
      </section>
    </div>
    </div>
  );
}

export function Field({ label, hint, ...p }) {
  return (
    <label className="field">
      <span>{label}</span>
      <input placeholder={label} {...p} />
      {hint && <small className="muted">{hint}</small>}
    </label>
  );
}

export function PasswordField({ label, value, onChange, strength = false, ...p }) {
  const { t } = useApp();
  const [show, setShow] = useState(false);
  const score = [/.{8,}/, /[A-Z]/, /[a-z]/, /\d/, /[^A-Za-z0-9]/].filter((r) => r.test(value)).length;
  const level = score <= 2 ? 0 : score <= 3 ? 1 : 2;
  return (
    <label className="field">
      <span>{label}</span>
      <div className="pw">
        <input placeholder={label} {...p} type={show ? 'text' : 'password'} value={value} onChange={onChange} />
        <button type="button" className="pw-toggle" onClick={() => setShow(!show)} aria-label={show ? t('hidePw') : t('showPw')}>
          {show ? '🙈' : '👁️'}
        </button>
      </div>
      {strength && value && (
        <div className="meter" data-level={level}>
          <i /><i /><i />
          <em>{[t('pwWeak'), t('pwFair'), t('pwStrong')][level]}</em>
        </div>
      )}
    </label>
  );
}

/** Six separate boxes with auto-advance, backspace, arrow keys and paste support. */
export function OtpInput({ value, onChange, autoFocus = true }) {
  const refs = useRef([]);
  const digits = Array.from({ length: 6 }, (_, i) => value[i] || '');
  useEffect(() => { if (autoFocus) refs.current[0]?.focus(); }, [autoFocus]);

  const set = (i, ch) => {
    const arr = digits.slice(); arr[i] = ch; onChange(arr.join(''));
  };
  const key = (i, e) => {
    if (e.key === 'Backspace') {
      e.preventDefault();
      if (digits[i]) set(i, ''); else if (i > 0) { set(i - 1, ''); refs.current[i - 1]?.focus(); }
    } else if (e.key === 'ArrowLeft' && i > 0) refs.current[i - 1]?.focus();
    else if (e.key === 'ArrowRight' && i < 5) refs.current[i + 1]?.focus();
  };
  const type = (i, e) => {
    const v = e.target.value.replace(/\D/g, '');
    if (!v) return;
    const arr = digits.slice();
    v.split('').forEach((c, k) => { if (i + k < 6) arr[i + k] = c; });
    onChange(arr.join(''));
    refs.current[Math.min(i + v.length, 5)]?.focus();
  };
  const paste = (e) => {
    const v = e.clipboardData.getData('text').replace(/\D/g, '').slice(0, 6);
    if (!v) return;
    e.preventDefault(); onChange(v); refs.current[Math.min(v.length, 5)]?.focus();
  };
  return (
    <div className="otp" onPaste={paste} role="group" aria-label="6-digit code">
      {digits.map((d, i) => (
        <input key={i} ref={(el) => (refs.current[i] = el)} value={d} inputMode="numeric" autoComplete={i === 0 ? 'one-time-code' : 'off'}
          maxLength={6} aria-label={`digit ${i + 1}`} className={d ? 'filled' : ''}
          onChange={(e) => type(i, e)} onKeyDown={(e) => key(i, e)} onFocus={(e) => e.target.select()} />
      ))}
    </div>
  );
}

/** Counts down after each send so the person knows when "Resend" unlocks (matches the 60 s server cooldown). */
export function useCooldown(seconds = 60) {
  const [left, setLeft] = useState(seconds);
  useEffect(() => {
    if (left <= 0) return undefined;
    const id = setTimeout(() => setLeft((n) => n - 1), 1000);
    return () => clearTimeout(id);
  }, [left]);
  return [left, () => setLeft(seconds)];
}

export function Notice({ kind = 'error', children }) {
  if (!children) return null;
  return <div className={`notice ${kind}`} role={kind === 'error' ? 'alert' : 'status'}>{children}</div>;
}

export function Spinner() { return <span className="spin" aria-hidden="true" />; }
