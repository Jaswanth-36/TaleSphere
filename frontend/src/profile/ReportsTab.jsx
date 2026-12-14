import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api.js';
import { useApp } from '../context/AppContext.jsx';
import { Icon } from '../components/Icons.jsx';
import { StatusBadge, fmtDate } from './common.jsx';

const ICON = { STORY: 'book', QUOTE: 'quote', MEME: 'smile' };
const WORD = { STORY: 'Story', QUOTE: 'Quote', MEME: 'Meme' };

export default function ReportsTab() {
  const { refreshUnread } = useApp();
  const [items, setItems] = useState(null);
  const [filter, setFilter] = useState('ALL');
  const [err, setErr] = useState('');

  useEffect(() => {
    let live = true;
    api('/api/reports/mine').then(async (rows) => {
      if (!live) return;
      setItems(rows || []);
      if ((rows || []).some((r) => r.unread)) { try { await api('/api/reports/mine/seen', { method: 'POST' }); refreshUnread(); } catch { /* ignore */ } }
    }).catch((e) => live && setErr(e.message));
    return () => { live = false; };
  }, []); // eslint-disable-line

  if (err) return <p className="error">{err}</p>;
  if (!items) return <p className="muted">Loading…</p>;
  const shown = items.filter((r) => filter === 'ALL' || (filter === 'OPEN' ? r.status === 'OPEN' : r.decision === filter));
  const open = items.filter((r) => r.status === 'OPEN').length;

  return (
    <div className="pcard">
      <h2>My reports</h2>
      <p className="muted">Everything you reported, and what the TaleSphere team decided. {open > 0 && <b>{open} still under review.</b>}</p>
      <div className="seg small" role="tablist" aria-label="filter reports">
        {[['ALL', 'All'], ['OPEN', 'Under review'], ['ACCEPTED', 'Accepted'], ['DECLINED', 'Declined'], ['SUGGESTION', 'Suggestions']].map(([k, l]) => (
          <button key={k} type="button" className={filter === k ? 'on' : ''} onClick={() => setFilter(k)}>{l}</button>
        ))}
      </div>
      {items.length === 0 && (
        <div className="empty-state"><Icon name="flag" size={36} /><p>You have not reported anything. If you see a story, quote or meme that should not be here, use the “Report” button on it.</p>
          <Link className="btn" to="/stories">Browse stories</Link></div>
      )}
      {items.length > 0 && shown.length === 0 && <p className="muted">No reports in this group.</p>}
      <ul className="rlist">
        {shown.map((r) => (
          <li key={r.id} className={`rcard${r.unread ? ' fresh' : ''}`}>
            <div className="rhead">
              <span className="rtype"><Icon name={ICON[r.contentType]} size={16} /> {WORD[r.contentType]}</span>
              <StatusBadge status={r.status} decision={r.decision} />
              {r.unread && <span className="badge new">New reply</span>}
              <span className="spacer" /><span className="muted">{fmtDate(r.createdAt)}</span>
            </div>
            <p className="lang-text rpreview">“{r.preview}”</p>
            <p className="muted">Reason: <b>{r.reason}</b>{r.details ? ` · “${r.details}”` : ''}</p>
            {r.status === 'RESOLVED' && (
              <div className={`reply ${r.decision === 'ACCEPTED' ? 'ok' : r.decision === 'DECLINED' ? 'no' : 'info'}`}>
                <b>Reply from the TaleSphere team{r.reviewedAt ? ` · ${fmtDate(r.reviewedAt)}` : ''}</b>
                <p>{r.feedback || 'Thank you for helping us keep TaleSphere safe and accurate.'}</p>
              </div>
            )}
          </li>
        ))}
      </ul>
    </div>
  );
}
