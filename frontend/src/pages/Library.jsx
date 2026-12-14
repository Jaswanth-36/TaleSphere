import { useState } from 'react';
import { Link } from 'react-router-dom';
import { Chips, ResultBar, SearchBox } from '../components/Filters.jsx';
import { useApp } from '../context/AppContext.jsx';
import { Icon } from '../components/Icons.jsx';

const GROUPS = [['STORY', 'stories', 'book'], ['QUOTE', 'quotes', 'quote'], ['MEME', 'memes', 'smile']];

export default function Library() {
  const { t, bookmarks, toggleBookmark } = useApp();
  const [q, setQ] = useState('');
  const [kind, setKind] = useState('');
  const needle = q.trim().toLowerCase();
  const shown = bookmarks.filter((b) => (!kind || b.contentType === kind) && (!needle || (b.label || '').toLowerCase().includes(needle)));
  return (
    <>
      <h1 className="page-title"><Icon name="bookmark" size={28} filled /> {t('library')}</h1>
      {bookmarks.length === 0 && (
        <div className="card empty-state">
          <Icon name="bookmark" size={40} />
          <p>{t('empty')}</p>
          <Link className="btn" to="/stories">{t('browse')}</Link>
        </div>
      )}
      {bookmarks.length > 0 && (
        <>
          <div className="filters"><SearchBox value={q} onSearch={setQ} placeholder={t('search')} /></div>
          <Chips label={t('library')} value={kind} onChange={setKind} options={[['', t('all')], ...GROUPS.map(([type, key]) => [type, t(key)])]} />
          <ResultBar total={shown.length} active={!!(q || kind)} onClear={() => { setQ(''); setKind(''); }} />
          {shown.length === 0 && <div className="card empty-state"><p>{t('none')}</p></div>}
        </>
      )}
      {GROUPS.map(([type, key, icon]) => {
        const items = shown.filter((b) => b.contentType === type);
        if (!items.length) return null;
        return (
          <section key={type}>
            <h2 className="sec-title"><Icon name={icon} size={22} /> {t(key)} <span className="count">{items.length}</span></h2>
            <ul className="list">
              {items.map((b) => (
                <li key={b.id} className="card row between">
                  <span className="lang-text">
                    {type === 'STORY' ? <Link to={`/stories/${b.contentId}`}>{b.label}</Link> : b.label}
                  </span>
                  <button className="btn small ghost with-ico" onClick={() => toggleBookmark(b.contentType, b.contentId)}>
                    <Icon name="trash" size={15} />{t('remove')}
                  </button>
                </li>
              ))}
            </ul>
          </section>
        );
      })}
    </>
  );
}
