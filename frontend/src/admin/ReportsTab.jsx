import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api.js';
import { StatusBadge, fmtDate } from '../profile/common.jsx';

const KINDS = {
  ACCEPTED: { label: 'Accept', help: 'The report is right. The item can be removed from the site.' },
  SUGGESTION: { label: 'Suggest', help: 'Reply with advice or a follow-up. The item stays live.' },
  DECLINED: { label: 'Decline', help: 'No problem found. Explain why so the reader understands.' },
};
const TEMPLATES = {
  ACCEPTED: 'Thank you for reporting this. We checked it, agreed with you, and have taken action.',
  SUGGESTION: 'Thank you for the report. We will review this item for improvements. In the meantime you can hide it from your library or send us more details.',
  DECLINED: 'Thank you for reporting this. We reviewed the item and did not find a problem with our content guidelines, so it stays published.',
};
const PLURAL = { STORY: 'stories', QUOTE: 'quotes', MEME: 'memes' };

function Decide({ r, onDone, onError }) {
  const [kind, setKind] = useState('ACCEPTED');
  const [text, setText] = useState(TEMPLATES.ACCEPTED);
  const [takeDown, setTakeDown] = useState(r.contentLive);
  const [busy, setBusy] = useState(false);
  const pick = (k) => { setKind(k); setText(TEMPLATES[k]); };
  const send = async () => {
    setBusy(true);
    try {
      await api(`/api/admin/reports/${r.id}/resolve`, { method: 'POST', body: { decision: kind, feedback: text, takeDown: kind === 'ACCEPTED' && takeDown } });
      onDone();
    } catch (e) { onError(e.message); setBusy(false); }
  };
  return (
    <div className="decide">
      <div className="seg" role="radiogroup" aria-label="Decision">
        {Object.entries(KINDS).map(([k, v]) => <button key={k} type="button" role="radio" aria-checked={kind === k} className={`${kind === k ? 'on' : ''} ${k.toLowerCase()}`} onClick={() => pick(k)}>{v.label}</button>)}
      </div>
      <p className="muted">{KINDS[kind].help}</p>
      <label className="field"><span>Message to the reader (they see this in My reports{' '}and by email)</span>
        <textarea rows={3} maxLength={1000} value={text} onChange={(e) => setText(e.target.value)} /></label>
      {kind === 'ACCEPTED' && r.contentLive && <label className="row check"><input type="checkbox" checked={takeDown} onChange={(e) => setTakeDown(e.target.checked)} /> Remove this item from the site (moves it to Draft)</label>}
      <div className="row"><button className="btn" disabled={busy || (kind !== 'ACCEPTED' && !text.trim())} onClick={send}>{busy ? 'Sending…' : 'Send decision'}</button></div>
    </div>
  );
}

export default function ReportsTab({ reload, onEdit }) {
  const [status, setStatus] = useState('OPEN');
  const [items, setItems] = useState(null);
  const [err, setErr] = useState('');
  const load = useCallback(() => api(`/api/admin/reports?status=${status}`).then((d) => { setItems(d); setErr(''); }).catch((e) => setErr(e.message)), [status]);
  useEffect(() => { setItems(null); load(); }, [load]);
  const done = () => { load(); reload(); };

  return (
    <>
      <div className="filters">
        {[['OPEN', 'Needs review'], ['RESOLVED', 'Answered'], ['ALL', 'All']].map(([k, l]) => <button key={k} className={`btn small ${status === k ? '' : 'ghost'}`} onClick={() => setStatus(k)}>{l}</button>)}
      </div>
      {err && <p className="error">{err}</p>}
      {items && items.length === 0 && <div className="empty-state card"><p>{status === 'OPEN' ? 'All caught up. No reports are waiting.' : 'Nothing here yet.'}</p></div>}
      <ul className="rlist">
        {(items || []).map((r) => (
          <li key={r.id} className="rcard">
            <div className="rhead">
              <span className="rtype">{r.contentType} #{r.contentId}</span><StatusBadge status={r.status} decision={r.decision} />
              {!r.contentLive && <span className="badge no">Not live</span>}
              <span className="spacer" /><span className="muted">{fmtDate(r.createdAt, true)}</span>
            </div>
            <p className="lang-text rpreview">“{r.preview}”</p>
            <p><b>{r.reason}</b>{r.details && <span className="muted"> · “{r.details}”</span>}</p>
            <p className="muted">Reported by {r.reporterName}{r.reporterEmail ? ` (${r.reporterEmail})` : ''}</p>
            <div className="row">
              <button className="btn small ghost" onClick={() => onEdit(PLURAL[r.contentType], r.contentId)}>Open in editor</button>
              {r.contentType === 'STORY' && r.contentLive && <Link className="btn small ghost" to={`/stories/${r.contentId}`} target="_blank">View live</Link>}
            </div>
            {r.status === 'OPEN'
              ? <Decide r={r} onDone={done} onError={setErr} />
              : <div className={`reply ${r.decision === 'ACCEPTED' ? 'ok' : r.decision === 'DECLINED' ? 'no' : 'info'}`}><b>Your reply · {fmtDate(r.reviewedAt, true)}</b><p>{r.feedback}</p></div>}
          </li>
        ))}
      </ul>
    </>
  );
}
