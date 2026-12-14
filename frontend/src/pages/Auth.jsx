import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { api } from '../api.js';
import { useApp } from '../context/AppContext.jsx';
import { AuthShell, Field, maskEmail, Notice, OtpInput, PasswordField, Spinner, useCooldown } from '../components/AuthParts.jsx';

const post = (path, body) => api(path, { method: 'POST', body });

/** Resend button with countdown, shared by registration, reset and reactivation. */
function Resend({ email, purpose, onSent, onError }) {
  const { t } = useApp();
  const [left, restart] = useCooldown(60);
  const [busy, setBusy] = useState(false);
  const go = async () => {
    setBusy(true);
    try { const r = await post('/api/auth/resend-otp', { email, purpose }); onSent(r.message); restart(); }
    catch (x) { onError(x.message); }
    finally { setBusy(false); }
  };
  return (
    <p className="resend muted">
      {t('didntGet')}{' '}
      {left > 0 ? <b>{t('resendIn')} {left}s</b>
        : <button type="button" className="link" disabled={busy} onClick={go}>{t('resend')}</button>}
    </p>
  );
}

export function Login() {
  const { t, login } = useApp();
  const nav = useNavigate();
  const { state } = useLocation();
  const [f, setF] = useState({ email: state?.email || '', password: '' });
  const [err, setErr] = useState('');
  const [info, setInfo] = useState(state?.notice || '');
  const [busy, setBusy] = useState(false);
  const [reactivate, setReactivate] = useState(false);
  const [otp, setOtp] = useState('');

  const submit = async (e) => {
    e.preventDefault(); setBusy(true); setErr(''); setInfo('');
    try { await login(await post('/api/auth/login', f)); nav(state?.from || '/', { replace: true }); }
    catch (x) {
      if (x.status === 403 && /deactivated/i.test(x.message)) setReactivate(true); else setErr(x.message);
    } finally { setBusy(false); }
  };
  const doReactivate = async (e) => {
    e.preventDefault(); setBusy(true); setErr('');
    try { await login(await post('/api/auth/reactivate', { email: f.email, otp })); nav(state?.from || '/', { replace: true }); }
    catch (x) { setErr(x.message); } finally { setBusy(false); }
  };

  if (reactivate) {
    return (
      <AuthShell title={t('reactivate')} subtitle={`${t('deactivatedMsg')} (${f.email})`}
        footer={<button type="button" className="link" onClick={() => { setReactivate(false); setOtp(''); }}>← {t('backToLogin')}</button>}>
        <form onSubmit={doReactivate} className="stack">
          <OtpInput value={otp} onChange={setOtp} />
          <Notice>{err}</Notice><Notice kind="ok">{info}</Notice>
          <button className="btn block" disabled={busy || otp.length < 6}>{busy ? <Spinner /> : t('reactivate')}</button>
          <Resend email={f.email} purpose="REACTIVATE" onSent={(m) => { setInfo(m); setErr(''); }} onError={setErr} />
        </form>
      </AuthShell>
    );
  }
  return (
    <AuthShell title={t('welcomeBack')} subtitle={t('signinSub')}
      footer={<>{t('noAccount')} <Link to="/register">{t('register')}</Link></>}>
      <form onSubmit={submit} className="stack">
        <Notice kind="ok">{info}</Notice>
        <Field label={t('email')} type="email" autoComplete="email" required value={f.email} onChange={(e) => setF({ ...f, email: e.target.value })} />
        <PasswordField label={t('password')} autoComplete="current-password" required value={f.password} onChange={(e) => setF({ ...f, password: e.target.value })} />
        <div className="right"><Link to="/forgot" state={{ email: f.email }}>{t('forgot')}</Link></div>
        <Notice>{err}</Notice>
        <button className="btn block" disabled={busy}>{busy ? <Spinner /> : t('login')}</button>
      </form>
    </AuthShell>
  );
}

export function Register() {
  const { t, login } = useApp();
  const nav = useNavigate();
  const [step, setStep] = useState(1);
  const [f, setF] = useState({ name: '', email: '', password: '' });
  const [otp, setOtp] = useState('');
  const [info, setInfo] = useState('');
  const [err, setErr] = useState('');
  const [busy, setBusy] = useState(false);

  const start = async (e) => {
    e.preventDefault(); setErr('');
    if (f.name.trim().length < 3) { setErr('Name must be at least 3 characters.'); return; }
    setBusy(true);
    try { const r = await post('/api/auth/register', { ...f, name: f.name.trim() }); setInfo(r.message); setStep(2); }
    catch (x) { setErr(x.message); } finally { setBusy(false); }
  };
  const verify = async (e) => {
    e.preventDefault(); setBusy(true); setErr('');
    try { await login(await post('/api/auth/verify-otp', { email: f.email, otp })); nav('/'); }
    catch (x) { setErr(x.message); } finally { setBusy(false); }
  };
  const steps = [t('stepDetails'), t('stepVerify')];

  return step === 1 ? (
    <AuthShell title={t('register')} subtitle={t('createSub')} step={1} steps={steps}
      footer={<>{t('haveAccount')} <Link to="/login">{t('login')}</Link></>}>
      <form onSubmit={start} className="stack">
        <Field label={t('name')} autoComplete="name" required minLength={3} maxLength={100} value={f.name} onChange={(e) => setF({ ...f, name: e.target.value })} />
        <Field label={t('email')} type="email" autoComplete="email" required value={f.email} onChange={(e) => setF({ ...f, email: e.target.value })} />
        <PasswordField label={t('password')} strength autoComplete="new-password" minLength={8} required value={f.password} onChange={(e) => setF({ ...f, password: e.target.value })} />
        <Notice>{err}</Notice>
        <button className="btn block" disabled={busy}>{busy ? <Spinner /> : t('sendCodeBtn')}</button>
      </form>
    </AuthShell>
  ) : (
    <AuthShell title={t('verifyTitle')} subtitle={<>{t('codeSentTo')} <b>{maskEmail(f.email)}</b></>} step={2} steps={steps}
      footer={<button type="button" className="link" onClick={() => { setStep(1); setOtp(''); setErr(''); }}>← {t('changeEmail')}</button>}>
      <form onSubmit={verify} className="stack">
        <OtpInput value={otp} onChange={setOtp} />
        <Notice kind="ok">{info}</Notice><Notice>{err}</Notice>
        <button className="btn block" disabled={busy || otp.length < 6}>{busy ? <Spinner /> : t('verifyCreate')}</button>
        <Resend email={f.email} purpose="REGISTER" onSent={(m) => { setInfo(m); setErr(''); }} onError={setErr} />
      </form>
    </AuthShell>
  );
}

export function Forgot() {
  const { t } = useApp();
  const nav = useNavigate();
  const { state } = useLocation();
  const [step, setStep] = useState(1);
  const [email, setEmail] = useState(state?.email || '');
  const [otp, setOtp] = useState('');
  const [pw, setPw] = useState('');
  const [pw2, setPw2] = useState('');
  const [info, setInfo] = useState('');
  const [err, setErr] = useState('');
  const [busy, setBusy] = useState(false);
  const steps = [t('stepEmail'), t('stepNewPw')];

  const send = async (e) => {
    e.preventDefault(); setBusy(true); setErr('');
    try { const r = await post('/api/auth/forgot-password', { email }); setInfo(r.message); setStep(2); }
    catch (x) { setErr(x.message); } finally { setBusy(false); }
  };
  const reset = async (e) => {
    e.preventDefault(); setErr('');
    if (pw !== pw2) { setErr(t('pwMismatch')); return; }
    setBusy(true);
    try {
      await post('/api/auth/reset-password', { email, otp, newPassword: pw });
      nav('/login', { state: { email, notice: t('pwUpdated') } });
    } catch (x) { setErr(x.message); } finally { setBusy(false); }
  };

  return step === 1 ? (
    <AuthShell title={t('forgotTitle')} subtitle={t('forgotSub')} step={1} steps={steps}
      footer={<Link to="/login">← {t('backToLogin')}</Link>}>
      <form onSubmit={send} className="stack">
        <Field label={t('email')} type="email" autoComplete="email" required value={email} onChange={(e) => setEmail(e.target.value)} />
        <Notice>{err}</Notice>
        <button className="btn block" disabled={busy}>{busy ? <Spinner /> : t('sendResetCode')}</button>
      </form>
    </AuthShell>
  ) : (
    <AuthShell title={t('reset')} subtitle={<>{t('codeSentTo')} <b>{maskEmail(email)}</b></>} step={2} steps={steps}
      footer={<button type="button" className="link" onClick={() => { setStep(1); setOtp(''); setErr(''); }}>← {t('changeEmail')}</button>}>
      <form onSubmit={reset} className="stack">
        <OtpInput value={otp} onChange={setOtp} />
        <PasswordField label={t('newPassword')} strength autoComplete="new-password" minLength={8} required value={pw} onChange={(e) => setPw(e.target.value)} />
        <PasswordField label={t('confirmPassword')} autoComplete="new-password" minLength={8} required value={pw2} onChange={(e) => setPw2(e.target.value)} />
        <Notice kind="ok">{info}</Notice><Notice>{err}</Notice>
        <button className="btn block" disabled={busy || otp.length < 6}>{busy ? <Spinner /> : t('reset')}</button>
        <Resend email={email} purpose="RESET" onSent={(m) => { setInfo(m); setErr(''); }} onError={setErr} />
      </form>
    </AuthShell>
  );
}
