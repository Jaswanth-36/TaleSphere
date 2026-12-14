import { useCallback, useEffect, useState } from 'react';
import { api } from '../api.js';
import { useApp } from '../context/AppContext.jsx';
import { Icon } from '../components/Icons.jsx';
import { AuditTab, ContentTab, MediaTab } from '../admin/Tabs.jsx';
import Overview from '../admin/Overview.jsx';
import UsersTab from '../admin/UsersTab.jsx';
import ReportsTab from '../admin/ReportsTab.jsx';
import LikesTab from '../admin/LikesTab.jsx';

export default function Admin() {
    const { user } = useApp();
    const [stats, setStats] = useState({});
    const [tab, setTab] = useState('overview');
    const [request, setRequest] = useState(null); // asks the content tab to open an editor
    const [err, setErr] = useState('');
    const reload = useCallback(() => api('/api/admin/analytics').then((s) => { setStats(s); setErr(''); }).catch((e) => setErr(e.message)), []);
    useEffect(() => { reload(); }, [reload]);

    const edit = (type, id) => { setRequest({ type, id, at: Date.now() }); setTab('content'); };
    const tabs = [['overview', 'Overview', 'chart'], ['content', 'Content', 'book'], ['reports', 'Reports', 'flag', stats.openReports],
        ['users', 'Users', 'users'], ['likes', 'Likes', 'bookmark'], ['media', 'Media', 'smile'], ['audit', 'Audit log', 'shield']];

    return (
        <div className="admin">
            <header className="admin-head">
                <div><h1>Admin console</h1><p className="muted">Signed in as {user.name}. Manage content, readers and reports.</p></div>
            <nav className="ptabs admin-tabs" role="tablist" aria-label="Admin sections">
                {tabs.map(([k, l, ic, n]) => (
                    <button key={k} role="tab" aria-selected={tab === k} className={tab === k ? 'on' : ''} onClick={() => { setRequest(null); setTab(k); }}>
                        <Icon name={ic} size={16} /> {l}{n > 0 && <b className="count-pill">{n}</b>}
                    </button>
                ))}
            </nav>
            </header>
            {err && <p className="error">{err}</p>}
            <div className="shell">
            <div className="ppane wide">
                {tab === 'overview' && <Overview stats={stats} onNew={(type) => edit(type, null)} onGo={(k) => { setRequest(null); setTab(k); }} />}
                {tab === 'content' && <ContentTab reload={reload} request={request} />}
                {tab === 'reports' && <ReportsTab reload={reload} onEdit={edit} />}
                {tab === 'users' && <UsersTab onChanged={reload} />}
                {tab === 'likes' && <LikesTab />}
                {tab === 'media' && <MediaTab />}
                {tab === 'audit' && <AuditTab />}
            </div>
            </div>
        </div>
    );
}