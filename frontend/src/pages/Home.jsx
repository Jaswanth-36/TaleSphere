import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api, qs } from '../api.js';
import { useApp } from '../context/AppContext.jsx';
import { MemeCard, QuoteCard, StoryCard, gradFor } from '../components/Cards.jsx';
import { Icon } from '../components/Icons.jsx';
import { LanguageTable } from '../components/Filters.jsx';
import { HeroScene, Lantern } from '../components/HeroScene.jsx';

function Hero({ children, to = '/stories', below = false }) {
  const { t } = useApp();
  return (
    <>
      <section className="hero-banner" aria-label="TaleSphere – A World of Stories & Smiles">
        <img src="/art/hero-banner.jpg" alt="TaleSphere: a world of stories and smiles. A boy reads a book beside a fox, with a castle behind." width="1814" height="413" />
        <Link className="hero-hit" to={to} aria-label={t('browse')} />
        {below && <div className="hero-below row">{children}</div>}
      </section>
      <section className="hero hero-mobile">
        <div className="hero-copy">
          <h1 className="wordmark">Tale<span>Sphere</span></h1>
          <p className="hero-tag">A World of Stories &amp; Smiles</p>
          <p className="hero-sub">{t('heroTitle')}</p>
          <div className="row">{children}</div>
        </div>
        <HeroScene />
      </section>
    </>
  );
}

function Feed() {
  const { t, content } = useApp();
  const [trending, setTrending] = useState([]);
  const [latest, setLatest] = useState([]);
  const [quote, setQuote] = useState(null);
  const [memes, setMemes] = useState([]);
  const [cats, setCats] = useState([]);
  const [error, setError] = useState('');

  useEffect(() => {
    (async () => {
      try {
        const [a, b, q, m, c] = await Promise.all([
          api(`/api/stories?${qs({ language: content, sort: 'views', size: 3 })}`),
          api(`/api/stories?${qs({ language: content, sort: 'newest', size: 3 })}`),
          api(`/api/quotes?${qs({ language: content, size: 50 })}`),
          api(`/api/memes?${qs({ language: content, size: 4 })}`),
          api(`/api/categories?type=stories&language=${content}`),
        ]);
        setTrending(a.items); setLatest(b.items); setMemes(m.items); setCats(c); setError('');
        const day = Math.floor(Date.now() / 86400000);
        setQuote(q.items.length ? q.items[day % q.items.length] : null);
      } catch (e) { setError(e.message); }
    })();
  }, [content]);

  return (
    <>
      <Hero><Link className="btn cta" to="/stories">{t('browse')} →</Link></Hero>
      {error && <p className="error">{error}</p>}
      <section className="box">
        <div className="sec-head"><h2>🌐 Library by language</h2></div>
        <LanguageTable />
      </section>
      {quote && (
        <aside className="qotd center" aria-label={t('qotd')}>
          <h2>{t('qotd')}</h2>
          <p className="qmark" aria-hidden="true">“</p>
          <blockquote className="lang-text">{quote.text}</blockquote>
          <small>— {quote.attribution}</small>
          <Lantern />
        </aside>
      )}
      <section className="box">
        <div className="sec-head"><h2>🔥 {t('trending')}</h2><Link to="/stories?sort=views">{t('all')} →</Link></div>
        <div className="grid g4">{trending.map((s) => <StoryCard key={s.id} s={s} />)}</div>
      </section>
      <section className="box">
        <div className="sec-head"><h2>🧭 {t('cats')}</h2></div>
        <div className="chips">
          {cats.map((c) => (
            <Link key={c} className="chip" style={{ background: gradFor(c) }} to={`/stories?category=${encodeURIComponent(c)}`}>{c}</Link>
          ))}
        </div>
      </section>
      <section className="box">
        <div className="sec-head"><h2>✨ {t('latest')}</h2><Link to="/stories">{t('all')} →</Link></div>
        <div className="grid g4">{latest.map((s) => <StoryCard key={s.id} s={s} />)}</div>
      </section>
      <section className="box">
        <div className="sec-head"><h2>😄 {t('laugh')}</h2><Link to="/memes">{t('all')} →</Link></div>
        <div className="grid g4">{memes.map((m) => <MemeCard key={m.id} m={m} />)}</div>
      </section>
    </>
  );
}

function Landing() {
  const { t } = useApp();
  const feats = [['book', 'stories', 'authP1', '/stories'], ['quote', 'quotes', 'authP2', '/quotes'], ['smile', 'memes', 'authP3', '/memes']];
  return (
    <>
      <Hero to="/register">
        <Link className="btn cta" to="/register">{t('register')} →</Link>
        <Link className="btn ghost-light" to="/login">{t('login')}</Link>
        <p className="lock"><Icon name="shield" size={18} /> {t('signinToRead')}</p>
      </Hero>
      <div className="grid feats">
        {feats.map(([icon, title, text, target]) => (
          <Link key={title} to="/login" state={{ from: target, notice: t('signinToRead') }} className="card feat feat-link">
            <span className="feat-ico"><Icon name={icon} size={26} /></span>
            <h3>{t(title)}</h3>
            <p className="muted">{t(text)}</p>
          </Link>
        ))}
      </div>
    </>
  );
}

export default function Home() {
  const { user, ready } = useApp();
  if (!ready) return null;
  return user ? <Feed /> : <Landing />;
}
