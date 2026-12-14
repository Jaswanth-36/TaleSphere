export const fmtDate = (iso, withTime = false) => {
  if (!iso) return '—';
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return '—';
  return withTime
    ? d.toLocaleString(undefined, { day: 'numeric', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit' })
    : d.toLocaleDateString(undefined, { day: 'numeric', month: 'short', year: 'numeric' });
};

export const DECISION = {
  ACCEPTED: { label: 'Accepted', cls: 'ok', hint: 'Your report was valid and action was taken.' },
  DECLINED: { label: 'Declined', cls: 'no', hint: 'We reviewed it and found no problem.' },
  SUGGESTION: { label: 'Suggestion', cls: 'info', hint: 'The team sent you a suggestion.' },
};

export function StatusBadge({ status, decision }) {
  if (status !== 'RESOLVED') return <span className="badge warn">Under review</span>;
  const d = DECISION[decision] || { label: 'Answered', cls: 'info' };
  return <span className={`badge ${d.cls}`}>{d.label}</span>;
}
