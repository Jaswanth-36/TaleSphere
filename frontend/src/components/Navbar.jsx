import { useEffect, useRef, useState } from 'react';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import { useApp } from '../context/AppContext.jsx';
import { LANGS, CONTENT_LANGS } from '../i18n.js';
import { Icon, LogoMark } from './Icons.jsx';

function NavItem({ to, icon, label, end }) {
  return (
    <NavLink to={to} end={end} data-tip={label} aria-label={label}>
      <Icon name={icon} size={19} /><span className="lbl">{label}</span>
    </NavLink>
  );
}

function AccountMenu({ user, t, onLogout, unread }) {
  const [open, setOpen] = useState(false);
  const box = useRef(null);
  useEffect(() => {
    if (!open) return undefined;
    const away = (e) => { if (box.current && !box.current.contains(e.target)) setOpen(false); };
    const esc = (e) => { if (e.key === 'Escape') setOpen(false); };
    document.addEventListener('mousedown', away); document.addEventListener('keydown', esc);
    return () => { document.removeEventListener('mousedown', away); document.removeEventListener('keydown', esc); };
  }, [open]);
  return (
    <div className="acct" ref={box}>
      <button className="avatar" onClick={() => setOpen(!open)} aria-haspopup="menu" aria-expanded={open} aria-label={t('profile')}>
        {(user.name || '?').trim().charAt(0).toUpperCase()}
        {unread > 0 && <i className="dot" aria-label={`${unread} new`} />}
      </button>
      {open && (
        <div className="menu" role="menu" onClick={() => setOpen(false)}>
          <div className="menu-head"><b>{user.name}</b><small>{user.email}</small></div>
          <Link to="/profile" role="menuitem"><Icon name="user" size={17} />{t('profile')}</Link>
          <Link to="/library" role="menuitem"><Icon name="bookmark" size={17} />{t('library')}</Link>
          <Link to="/profile?tab=reports" role="menuitem"><Icon name="flag" size={17} />{t('myReports')}{unread > 0 && <b className="count-pill">{unread}</b>}</Link>
          {user.role === 'ROLE_ADMIN' && <Link to="/admin" role="menuitem"><Icon name="shield" size={17} />{t('admin')}</Link>}
          <button role="menuitem" className="out" onClick={onLogout}><Icon name="logout" size={17} />{t('logout')}</button>
        </div>
      )}
    </div>
  );
}

export default function Navbar() {
  const { t, ui, setUi, content, setContent, theme, setTheme, user, logout, unreadReports } = useApp();
  const [q, setQ] = useState('');
  const nav = useNavigate();
  const submit = (e) => { e.preventDefault(); nav(`/stories?q=${encodeURIComponent(q)}`); };

  return (
    <header className="nav">
      <div className="nav-inner">
        <Link to="/" className="brand" aria-label="TaleSphere – A World of Stories & Smiles">
          <img className="brand-img" src="/art/logo-nav.png" alt="TaleSphere" width="594" height="134" />
        </Link>

        <nav className="links" aria-label="main">
          <NavItem to="/" end icon="home" label={t('home')} />
          {user && <NavItem to="/stories" icon="book" label={t('stories')} />}
          {user && <NavItem to="/quotes" icon="quote" label={t('quotes')} />}
          {user && <NavItem to="/memes" icon="smile" label={t('memes')} />}
          {user && <NavItem to="/library" icon="bookmark" label={t('library')} />}
        </nav>

        {user ? (
          <form onSubmit={submit} className="search" role="search">
            <label>
              <Icon name="search" size={17} />
              <input value={q} onChange={(e) => setQ(e.target.value)} placeholder={t('search')} aria-label="search" />
            </label>
          </form>
        ) : <span className="spacer" />}

        <div className="tools">
          <label className="pill" data-tip={t('uiLang')}>
            <Icon name="globe" size={17} />
            <select value={ui} onChange={(e) => setUi(e.target.value)} aria-label={t('uiLang')}>
              {LANGS.map((l) => <option key={l.code} value={l.code}>{l.label}</option>)}
            </select>
          </label>
          {user && (
            <label className="pill" data-tip={t('contentLang')}>
              <Icon name="book" size={17} />
              <select value={content} onChange={(e) => setContent(e.target.value)} aria-label={t('contentLang')}>
                {CONTENT_LANGS.map((l) => <option key={l.code} value={l.code}>{l.label}</option>)}
              </select>
            </label>
          )}
          <button className="round" onClick={() => setTheme(theme === 'light' ? 'dark' : 'light')}
            data-tip={t('theme')} aria-label={t('theme')}>
            <Icon name={theme === 'light' ? 'moon' : 'sun'} size={18} />
          </button>
          {user ? (
            <AccountMenu user={user} t={t} unread={unreadReports} onLogout={async () => { await logout(); nav('/'); }} />
          ) : (
            <>
              <Link className="signin ghost" to="/login"><Icon name="login" size={17} /><span>{t('login')}</span></Link>
              <Link className="signin" to="/register"><Icon name="user" size={17} /><span>{t('register')}</span></Link>
            </>
          )}
        </div>
      </div>
    </header>
  );
}
