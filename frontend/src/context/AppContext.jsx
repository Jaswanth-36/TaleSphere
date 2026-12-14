import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState } from 'react';
import { api } from '../api.js';
import { STR } from '../i18n.js';

const Ctx = createContext(null);
export const useApp = () => useContext(Ctx);

const read = (k, d) => localStorage.getItem(k) || d;

export function AppProvider({ children }) {
  const [ui, setUi] = useState(read('ts_ui', 'en'));
  const [content, setContent] = useState(read('ts_content', 'en'));
  const [theme, setTheme] = useState(read('ts_theme', 'light'));
  const [user, setUser] = useState(null);
  const [bookmarks, setBookmarks] = useState([]);
  const [unreadReports, setUnreadReports] = useState(0);
  const [ready, setReady] = useState(false);
  const fontTimer = useRef(null);

  useEffect(() => { localStorage.setItem('ts_ui', ui); document.documentElement.lang = ui; }, [ui]);
  useEffect(() => { localStorage.setItem('ts_content', content); }, [content]);
  useEffect(() => { localStorage.setItem('ts_theme', theme); document.documentElement.dataset.theme = theme; }, [theme]);
  // Reading text size from the profile is applied everywhere (the reader uses var(--reader-size)).
  useEffect(() => { document.documentElement.style.setProperty('--reader-size', `${user?.fontSize || 19}px`); }, [user?.fontSize]);

  const loadBookmarks = useCallback(async () => {
    try { setBookmarks((await api('/api/bookmarks')) || []); } catch { setBookmarks([]); }
  }, []);
  const refreshUnread = useCallback(async () => {
    try { setUnreadReports(((await api('/api/reports/mine/unread-count')) || {}).count || 0); } catch { setUnreadReports(0); }
  }, []);

  const applyPrefs = useCallback((u) => {
    if (u.interfaceLanguage) setUi(u.interfaceLanguage);
    if (u.preferredLanguage) setContent(u.preferredLanguage);
    if (u.theme) setTheme(u.theme);
  }, []);

  useEffect(() => {
    (async () => {
      if (localStorage.getItem('ts_token')) {
        try {
          const u = await api('/api/users/me');
          setUser(u);
          applyPrefs(u); // the saved profile wins over whatever this browser remembered
          loadBookmarks(); refreshUnread();
        } catch { localStorage.removeItem('ts_token'); }
      }
      setReady(true);
    })();
  }, [loadBookmarks, refreshUnread, applyPrefs]);

  const clearSession = useCallback(() => {
    localStorage.removeItem('ts_token'); localStorage.removeItem('ts_refresh'); setUser(null); setBookmarks([]); setUnreadReports(0);
  }, []);
  const login = async ({ token, refreshToken, user: u }) => {
    localStorage.setItem('ts_token', token); localStorage.setItem('ts_refresh', refreshToken);
    setUser(u); applyPrefs(u); loadBookmarks(); refreshUnread(); // not awaited: the page opens straight away
  };
  const logout = async () => {
    const rt = localStorage.getItem('ts_refresh');
    if (rt) { try { await api('/api/auth/logout', { method: 'POST', body: { refreshToken: rt } }); } catch { /* ignore */ } }
    clearSession();
  };
  const updateProfile = async (patch) => { const u = await api('/api/users/me', { method: 'PUT', body: patch }); setUser(u); applyPrefs(u); return u; };

  // Quick switches in the header (language, theme) and the reader (text size) are saved to the profile too,
  // so they are not lost on the next sign-in or on another device.
  const persist = useCallback(async (patch) => {
    if (!localStorage.getItem('ts_token')) return;
    try { setUser(await api('/api/users/me', { method: 'PUT', body: patch })); } catch { /* keep the local choice */ }
  }, []);
  const changeUi = (v) => { setUi(v); persist({ interfaceLanguage: v }); };
  const changeContent = (v) => { setContent(v); persist({ preferredLanguage: v }); };
  const changeTheme = (v) => { setTheme(v); persist({ theme: v }); };
  const changeFontSize = (n) => {
    const size = Math.max(15, Math.min(30, n));
    setUser((u) => (u ? { ...u, fontSize: size } : u));
    clearTimeout(fontTimer.current);
    fontTimer.current = setTimeout(() => persist({ fontSize: size }), 600);
  };

  useEffect(() => {
    window.addEventListener('ts:logout', clearSession);
    return () => window.removeEventListener('ts:logout', clearSession);
  }, [clearSession]);

  const bookmarkOf = (type, id) => bookmarks.find((b) => b.contentType === type && b.contentId === id);
  const toggleBookmark = async (type, id) => {
    const existing = bookmarkOf(type, id);
    if (existing) await api(`/api/bookmarks/${existing.id}`, { method: 'DELETE' });
    else await api('/api/bookmarks', { method: 'POST', body: { contentType: type, contentId: id } });
    await loadBookmarks();
  };

  const t = (k) => STR[ui][k] ?? STR.en[k] ?? k;
  const value = useMemo(() => ({ ui, setUi: changeUi, content, setContent: changeContent, theme, setTheme: changeTheme,
    changeFontSize, user, login, logout, clearSession, updateProfile, bookmarks, bookmarkOf, toggleBookmark, t, ready,
    unreadReports, refreshUnread }), [ui, content, theme, user, bookmarks, ready, unreadReports]); // eslint-disable-line
  return <Ctx.Provider value={value}>{children}</Ctx.Provider>;
}
