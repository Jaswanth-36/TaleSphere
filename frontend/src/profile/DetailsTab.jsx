import { useState } from 'react';
import { useApp } from '../context/AppContext.jsx';
import { Notice, Spinner } from '../components/AuthParts.jsx';

export default function DetailsTab() {
  const { user, updateProfile } = useApp();
  const [f, setF] = useState({ name: user.name || '', phone: user.phone || '', bio: user.bio || '' });
  const [busy, setBusy] = useState(false);
  const [ok, setOk] = useState('');
  const [err, setErr] = useState('');

  const dirty = f.name !== (user.name || '') || f.phone !== (user.phone || '') || f.bio !== (user.bio || '');
  const nameOk = f.name.trim().length >= 3;
  const set = (k) => (e) => { setF({ ...f, [k]: e.target.value }); setOk(''); };

  const save = async (e) => {
    e.preventDefault();
    if (!nameOk) { setErr('Please enter your name (at least 3 characters).'); return; }
    setBusy(true); setErr(''); setOk('');
    try {
      const u = await updateProfile({ name: f.name.trim(), phone: f.phone.trim(), bio: f.bio.trim() });
      setF({ name: u.name || '', phone: u.phone || '', bio: u.bio || '' });
      setOk('Your details were saved.');
    } catch (x) { setErr(x.message); }
    setBusy(false);
  };

  return (
    <form className="pcard" onSubmit={save} noValidate>
      <h2>Personal details</h2>
      <p className="muted">This is how you appear on TaleSphere.</p>
      <label className="field"><span>Full name</span>
        <input value={f.name} maxLength={100} onChange={set('name')} autoComplete="name" required aria-invalid={!nameOk} /></label>
      <label className="field"><span>Email</span>
        <input value={user.email} disabled />
        <small className="muted">Your email is your sign-in and cannot be changed here.</small></label>
      <label className="field"><span>Phone (optional)</span>
        <input value={f.phone} maxLength={20} onChange={set('phone')} inputMode="tel" autoComplete="tel" placeholder="+91 98765 43210" /></label>
      <label className="field"><span>About you (optional)</span>
        <textarea rows={4} maxLength={300} value={f.bio} onChange={set('bio')} placeholder="A line or two about what you love to read." />
        <small className="muted right">{f.bio.length}/300</small></label>
      {err && <Notice>{err}</Notice>}{ok && <Notice kind="ok">{ok}</Notice>}
      <div className="row"><button className="btn" disabled={busy || !dirty || !nameOk}>{busy ? <Spinner /> : 'Save details'}</button>
        {dirty && !busy && <button type="button" className="btn ghost" onClick={() => setF({ name: user.name || '', phone: user.phone || '', bio: user.bio || '' })}>Discard</button>}</div>
    </form>
  );
}
