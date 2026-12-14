import { useEffect, useRef, useState } from 'react';
import { api } from '../api.js';
import { useApp } from '../context/AppContext.jsx';
import { maskEmail, Notice, OtpInput, Spinner, useCooldown } from './AuthParts.jsx';

/**
 * Two-step confirmation popup for risky account actions (deactivate / delete).
 * Step 1: a clear warning and an acknowledgement. Step 2: verify with the 6-digit code emailed to the user.
 * props: kind 'deactivate' | 'delete', onClose(), onDone() (called after the server confirms).
 */
export default function DangerDialog({ kind, onClose, onDone }) {
  const { t, user } = useApp();
  const del = kind === 'delete';
  const [step, setStep] = useState(1);
  const [ack, setAck] = useState(false);
  const [code, setCode] = useState('');
  const [err, setErr] = useState('');
  const [info, setInfo] = useState('');
  const [busy, setBusy] = useState(false);
  const [left, restart] = useCooldown(60);
  const box = useRef(null);

  // Focus moves into the dialog once and the page behind does not scroll while it is open.
  useEffect(() => {
    const prev = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
    box.current?.focus();
    return () => { document.body.style.overflow = prev; };
  }, []);
  // Escape closes, unless a request is running.
  useEffect(() => {
    const onKey = (e) => { if (e.key === 'Escape' && !busy) onClose(); };
    document.addEventListener('keydown', onKey);
    return () => document.removeEventListener('keydown', onKey);
  }, [busy, onClose]);

  const title = del ? t('dlgDelTitle') : t('dlgDeactTitle');
  const lead = del ? t('dlgDelLead') : t('dlgDeactLead');
  const points = del ? [t('dlgDelP1'), t('dlgDelP2'), t('dlgDelP3')] : [t('dlgDeactP1'), t('dlgDeactP2'), t('dlgDeactP3')];
  const base = '/api/users/me';

  const sendCode = async () => {
    setBusy(true); setErr(''); setInfo('');
    try {
      await api(`${base}/${del ? 'delete-request' : 'deactivate-request'}`, { method: 'POST' });
      setStep(2); setCode(''); restart(); setInfo(t('otpSent'));
    } catch (e) { setErr(e.message); } finally { setBusy(false); }
  };
  const confirm = async () => {
    setBusy(true); setErr('');
    try {
      if (del) await api(base, { method: 'DELETE', body: { otp: code } });
      else await api(`${base}/deactivate`, { method: 'POST', body: { otp: code } });
      onDone();
    } catch (e) { setErr(e.message); setBusy(false); }
  };

  return (
    <div className="dlg-backdrop" onMouseDown={(e) => { if (e.target === e.currentTarget && !busy) onClose(); }}>
      <div className={`dlg ${del ? 'danger' : 'warn'}`} role="dialog" aria-modal="true" aria-labelledby="dlg-title" tabIndex={-1} ref={box}>
        <div className="dlg-icon" aria-hidden="true">{del ? '🗑️' : '⏸️'}</div>
        {step === 1 ? (
          <>
            <h2 id="dlg-title">{title}</h2>
            <p className="dlg-lead">{lead}</p>
            <ul className="dlg-points">{points.map((p) => <li key={p}>{p}</li>)}</ul>
            <label className="dlg-ack">
              <input type="checkbox" checked={ack} onChange={(e) => setAck(e.target.checked)} /> <span>{t('dlgAck')}</span>
            </label>
            <Notice>{err}</Notice>
            <div className="dlg-actions">
              <button type="button" className="btn ghost" disabled={busy} onClick={onClose}>{t('cancel')}</button>
              <button type="button" className={`btn ${del ? 'danger' : ''}`} disabled={!ack || busy} onClick={sendCode}>
                {busy ? <Spinner /> : t('dlgContinue')}
              </button>
            </div>
          </>
        ) : (
          <>
            <h2 id="dlg-title">{t('dlgCodeTitle')}</h2>
            <p className="dlg-lead">{t('dlgCodeLead')} <b>{maskEmail(user.email)}</b></p>
            <OtpInput value={code} onChange={setCode} />
            <p className="muted dlg-hint">{t('dlgCodeWait')}</p>
            <Notice kind="ok">{info}</Notice><Notice>{err}</Notice>
            <div className="dlg-actions">
              <button type="button" className="btn ghost" disabled={busy} onClick={onClose}>{t('cancel')}</button>
              <button type="button" className={`btn ${del ? 'danger' : ''}`} disabled={code.length !== 6 || busy} onClick={confirm}>
                {busy ? <Spinner /> : del ? t('confirmDelete') : t('dlgDeactBtn')}
              </button>
            </div>
            <p className="resend muted">
              {t('didntGet')}{' '}
              {left > 0 ? <b>{t('resendIn')} {left}s</b>
                : <button type="button" className="link" disabled={busy} onClick={sendCode}>{t('resend')}</button>}
            </p>
          </>
        )}
      </div>
    </div>
  );
}
