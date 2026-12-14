import { useCallback, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { useApp } from '../context/AppContext.jsx';
import DangerDialog from '../components/DangerDialog.jsx';
import { Icon } from '../components/Icons.jsx';
import DetailsTab from '../profile/DetailsTab.jsx';
import PreferencesTab from '../profile/PreferencesTab.jsx';
import SecurityTab from '../profile/SecurityTab.jsx';
import ReportsTab from '../profile/ReportsTab.jsx';
import { fmtDate } from '../profile/common.jsx';

const TABS = [['details', 'Details', 'user'], ['preferences', 'Preferences', 'type'], ['security', 'Security', 'lock'], ['reports', 'My reports', 'flag'], ['account', 'Account', 'shield']];

export default function Profile() {
  const { t, user, clearSession, unreadReports } = useApp();
  const nav = useNavigate();
  const [sp, setSp] = useSearchParams();
  const tab = TABS.some(([k]) => k === sp.get('tab')) ? sp.get('tab') : 'details';
  const [dlg, setDlg] = useState(null); // null | 'deactivate' | 'delete'
  const isAdmin = user.role === 'ROLE_ADMIN';

  const closeDlg = useCallback(() => setDlg(null), []);
  const done = () => {
    const kind = dlg;
    setDlg(null); clearSession();
    if (kind === 'deactivate') nav('/login', { state: { notice: t('deactivatedDone') } }); else nav('/');
  };

  return (
    <div className="profile">
      <header className="phero">
        <div className="pavatar" aria-hidden="true">{(user.name || '?').trim().charAt(0).toUpperCase()}</div>
        <div className="pinfo">
          <h1>{user.name}</h1>
          <p className="muted">{user.email}</p>
          <p className="pmeta">
            <span className={`badge ${isAdmin ? 'info' : 'ok'}`}>{isAdmin ? 'Administrator' : 'Reader'}</span>
            <span className="muted">Member since {fmtDate(user.createdAt)}</span>
            <span className="muted">Last sign-in {fmtDate(user.lastLoginAt, true)}</span>
          </p>
          {user.bio && <p className="pbio">{user.bio}</p>}
        </div>
      </header>

      <div className="shell">
      <nav className="ptabs side" role="tablist" aria-label="Profile sections">
        {TABS.map(([k, label, ic]) => (
          <button key={k} role="tab" aria-selected={tab === k} className={tab === k ? 'on' : ''} onClick={() => setSp(k === 'details' ? {} : { tab: k })}>
            <Icon name={ic} size={16} /> {label}{k === 'reports' && unreadReports > 0 && <b className="count-pill">{unreadReports}</b>}
          </button>
        ))}
      </nav>

      <div className="ppane">
        {tab === 'details' && <DetailsTab />}
        {tab === 'preferences' && <PreferencesTab />}
        {tab === 'security' && <SecurityTab />}
        {tab === 'reports' && <ReportsTab />}
        {tab === 'account' && (
          <div className="pcard">
            <h2>Account</h2>
            {isAdmin ? <p className="muted">{t('adminNoDelete')}</p> : (
              <>
                <p className="muted">Deactivating keeps your data for 30 days. Deleting removes it for good.</p>
                <div className="row">
                  <button className="btn ghost" onClick={() => setDlg('deactivate')}>{t('deactivate')}</button>
                  <button className="btn danger" onClick={() => setDlg('delete')}>{t('deleteAccount')}</button>
                </div>
              </>
            )}
          </div>
        )}
      </div>
      </div>
      {dlg && <DangerDialog kind={dlg} onClose={closeDlg} onDone={done} />}
    </div>
  );
}
