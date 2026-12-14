import { useEffect, useState } from 'react';
import { api, img, uploadImage } from '../api.js';
import { COVER_FILTERS, coverCss } from '../coverFilters.js';
import { CONTENT_LANGS } from '../i18n.js';

const words = (s) => (s && s.trim() ? s.trim().split(/\s+/).length : 0);

function LangSelect({ value, onChange, disabled }) {
  return <select value={value} disabled={disabled} onChange={(e) => onChange(e.target.value)}>{CONTENT_LANGS.map((l) => <option key={l.code} value={l.code}>{l.label}</option>)}</select>;
}

/** A labelled form row. */
function Field({ label, children }) {
  return <label className="field"><span>{label}</span>{children}</label>;
}

/** Upload to Cloudinary through the backend, or paste an existing URL. */
export function ImageField({ label, value, onChange }) {
  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState('');
  const pick = async (e) => {
    const file = e.target.files[0];
    if (!file) return;
    setBusy(true); setErr('');
    try { const m = await uploadImage(file); onChange(m.secureUrl); } catch (x) { setErr(x.message); }
    setBusy(false); e.target.value = '';
  };
  return (
    <div className="field">
      <span>{label}</span>
      {value && <img className="thumb" src={img(value, 400)} alt="preview" />}
      {value && <button type="button" className="btn small danger remove-img" onClick={() => onChange('')}>Remove image</button>}
      <input type="file" accept="image/jpeg,image/png,image/webp,image/gif" onChange={pick} disabled={busy} />
      <input placeholder="https://res.cloudinary.com/…" value={value || ''} onChange={(e) => onChange(e.target.value)} />
      {busy && <span className="muted">Uploading…</span>}{err && <span className="error">{err}</span>}
    </div>
  );
}

export function StoryEditor({ id, onDone, onOpen }) {
  const empty = { category: '', lang: 'en', title: '', description: '', body: '', moral: '', tags: '', coverUrl: '', coverFilter: 'none' };
  const [f, setF] = useState(empty);
  const [meta, setMeta] = useState(null); // existing edition: { id, storyId, status }
  const [preview, setPreview] = useState(false);
  const [editions, setEditions] = useState([]);
  const [adding, setAdding] = useState(null); // writing a new language: { storyId, from, meta }
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');

  useEffect(() => {
    if (!id) { setF(empty); setMeta(null); return; }
    api(`/api/admin/stories/edition/${id}`).then((s) => {
      setF({ category: s.category, lang: s.lang, title: s.title, description: s.description || '', body: s.body || '', moral: s.moral || '',
        tags: s.tags || '', coverUrl: s.coverUrl || '', coverFilter: s.coverFilter || 'none' });
      setMeta({ id: s.id, storyId: s.storyId, status: s.status });
      return api(`/api/admin/stories/${s.storyId}/editions`).then(setEditions);
    }).catch((e) => setErr(e.message));
  }, [id]); // eslint-disable-line

  const set = (k) => (e) => setF({ ...f, [k]: e.target.value });
  const save = async () => {
    setErr(''); setMsg('');
    try {
      if (meta) {
        const r = await api(`/api/admin/stories/edition/${meta.id}`, { method: 'PUT', body: f });
        setMsg('Saved.'); return r;
      }
      const url = adding ? `/api/admin/stories/${adding.storyId}/translations` : '/api/admin/stories';
      const r = await api(url, { method: 'POST', body: f });
      // Remember the new edition, so saving again updates it instead of creating a duplicate.
      const created = await api(`/api/admin/stories/edition/${r.id}`);
      setMeta({ id: created.id, storyId: created.storyId, status: created.status });
      setEditions(await api(`/api/admin/stories/${created.storyId}/editions`));
      setAdding(null);
      setMsg('Saved.'); return r;
    } catch (e) { setErr(e.message); return null; }
  };
  const publish = async () => {
    const r = await save();
    if (!r) return;
    try { await api(`/api/admin/stories/${r.id}/status?value=PUBLISHED`, { method: 'POST' }); setMsg('Published.'); onDone(); }
    catch (e) { setErr(e.message); }
  };
  const startLanguage = (lang) => {
    setErr(''); setMsg(''); setPreview(false);
    setAdding({ storyId: meta.storyId, from: f, meta });
    setMeta(null);
    setF({ ...f, lang, title: '', description: '', body: '', moral: '' });
  };
  const cancelLanguage = () => { setF(adding.from); setMeta(adding.meta); setAdding(null); setErr(''); };
  const langName = (code) => CONTENT_LANGS.find((l) => l.code === code)?.label || code;

  return (
    <div className="panel wide">
      <h2>{meta ? `Edit story edition #${meta.id} (${meta.status})` : adding ? `New ${langName(f.lang)} edition` : 'New story'}</h2>
      {adding && (
        <details className="reference" open>
          <summary>Original text ({langName(adding.from.lang)}) to translate from</summary>
          <p><strong>{adding.from.title}</strong></p>
          <p>{adding.from.description}</p>
          <p className="pre">{adding.from.body}</p>
          <p><em>Moral: {adding.from.moral}</em></p>
        </details>
      )}
      <Field label="Category"><input value={f.category} onChange={set('category')} disabled={!!adding} /></Field>
      <Field label="Language"><LangSelect value={f.lang} onChange={(v) => setF({ ...f, lang: v })} disabled={!!meta || !!adding} /></Field>
      <Field label="Title"><input value={f.title} onChange={set('title')} /></Field>
      <Field label="Short description"><input value={f.description} onChange={set('description')} /></Field>
      <Field label={`Story (leave a blank line between paragraphs) · ${words(f.body)} words`}><textarea className="big" value={f.body} onChange={set('body')} /></Field>
      <Field label="Moral / lesson (required to publish)"><input value={f.moral} onChange={set('moral')} /></Field>
      <Field label="Tags (comma separated)"><input value={f.tags} onChange={set('tags')} /></Field>
      <ImageField label="Cover image" value={f.coverUrl} onChange={(v) => setF({ ...f, coverUrl: v, coverFilter: v ? f.coverFilter : 'none' })} />
      {f.coverUrl && (
        <div className="field">
          <span>Cover filter</span>
          <div className="filter-row" role="radiogroup" aria-label="Cover filter">
            {COVER_FILTERS.map((c) => (
              <button type="button" key={c.id} role="radio" aria-checked={f.coverFilter === c.id}
                className={`filter-chip${f.coverFilter === c.id ? ' on' : ''}`} onClick={() => setF({ ...f, coverFilter: c.id })}>
                <img src={img(f.coverUrl, 160)} alt="" style={{ filter: c.css || undefined }} />
                <span>{c.label}</span>
              </button>
            ))}
          </div>
        </div>
      )}
      {err && <p className="error">{err}</p>}{msg && <p>{msg}</p>}
      <div className="row">
        <button className="btn" onClick={async () => { if (await save()) onDone(); }}>Save draft</button>
        <button className="btn ghost" onClick={() => setPreview(!preview)}>{preview ? 'Hide preview' : 'Preview'}</button>
        <button className="btn" onClick={publish}>Save &amp; publish</button>
        <button className="btn ghost" onClick={onDone}>Close</button>
        {adding && <button className="btn ghost" onClick={cancelLanguage}>Back to {langName(adding.from.lang)}</button>}
      </div>
      {meta && (
        <div className="field">
          <span>Language editions</span>
          <div className="row">
            {CONTENT_LANGS.filter((l) => l.code !== f.lang).map((l) => {
              const have = editions.find((e) => e.lang === l.code);
              return (
                <button type="button" key={l.code} className="btn small ghost" onClick={() => (have ? onOpen(have.id) : startLanguage(l.code))}>
                  {have ? `Edit ${l.label}` : `+ Add ${l.label}`}
                </button>
              );
            })}
          </div>
          <span className="muted">Save your changes before switching to another existing edition.</span>
        </div>
      )}
      {preview && (
        <article className="reader preview">
          {f.coverUrl && <img className="thumb wide-thumb" src={img(f.coverUrl, 900)} alt="" style={{ filter: coverCss(f.coverFilter) || undefined }} />}
          <h1 className="lang-text">{f.title}</h1>
          <div className="story-body lang-text">{f.body.split('\n\n').map((p, i) => <p key={i}>{p}</p>)}</div>
          {f.moral && <aside className="moral lang-text"><strong>Moral:</strong> {f.moral}</aside>}
        </article>
      )}
    </div>
  );
}

export function QuoteEditor({ id, onDone }) {
  const [f, setF] = useState({ category: '', lang: 'en', text: '', attribution: '' });
  const [err, setErr] = useState('');
  useEffect(() => {
    if (id) api(`/api/admin/quotes/edition/${id}`).then((q) => setF({ category: q.category, lang: q.lang, text: q.text, attribution: q.attribution || '' })).catch((e) => setErr(e.message));
  }, [id]);
  const save = async (publish = false) => {
    setErr('');
    try {
      const r = await (id ? api(`/api/admin/quotes/edition/${id}`, { method: 'PUT', body: f }) : api('/api/admin/quotes', { method: 'POST', body: f }));
      if (publish) await api(`/api/admin/quotes/${r.id}/status?value=PUBLISHED`, { method: 'POST' });
      onDone();
    } catch (e) { setErr(e.message); }
  };
  return (
    <div className="panel wide">
      <h2>{id ? `Edit quote #${id}` : 'New quote'}</h2>
      <div className="row"><input placeholder="Category" value={f.category} onChange={(e) => setF({ ...f, category: e.target.value })} />
        <LangSelect value={f.lang} onChange={(v) => setF({ ...f, lang: v })} disabled={!!id} /></div>
      <textarea rows={3} placeholder="Quote text" value={f.text} onChange={(e) => setF({ ...f, text: e.target.value })} />
      <input placeholder="Attribution (leave empty = Original). Only name a person if verified." value={f.attribution} onChange={(e) => setF({ ...f, attribution: e.target.value })} />
      {err && <p className="error">{err}</p>}
      <div className="row"><button className="btn ghost" onClick={() => save(false)}>Save draft</button><button className="btn" onClick={() => save(true)}>Save &amp; publish</button><button className="btn ghost" onClick={onDone}>Close</button></div>
    </div>
  );
}

export function MemeEditor({ id, onDone }) {
  const [f, setF] = useState({ category: '', lang: 'en', caption: '', altText: '', tags: '', imageUrl: '' });
  const [err, setErr] = useState('');
  useEffect(() => {
    if (id) api(`/api/admin/memes/edition/${id}`).then((m) => setF({ category: m.category, lang: m.lang, caption: m.caption, altText: m.altText || '', tags: m.tags || '', imageUrl: m.imageUrl || '' })).catch((e) => setErr(e.message));
  }, [id]);
  const save = async (publish = false) => {
    setErr('');
    try {
      const r = await (id ? api(`/api/admin/memes/edition/${id}`, { method: 'PUT', body: f }) : api('/api/admin/memes', { method: 'POST', body: f }));
      if (publish) await api(`/api/admin/memes/${r.id}/status?value=PUBLISHED`, { method: 'POST' });
      onDone();
    } catch (e) { setErr(e.message); }
  };
  return (
    <div className="panel wide">
      <h2>{id ? `Edit meme #${id}` : 'New meme'}</h2>
      <div className="row"><input placeholder="Category" value={f.category} onChange={(e) => setF({ ...f, category: e.target.value })} />
        <LangSelect value={f.lang} onChange={(v) => setF({ ...f, lang: v })} disabled={!!id} /></div>
      <textarea rows={3} placeholder="Localized caption" value={f.caption} onChange={(e) => setF({ ...f, caption: e.target.value })} />
      <input placeholder="Alt text (describe the image)" value={f.altText} onChange={(e) => setF({ ...f, altText: e.target.value })} />
      <input placeholder="Tags, comma separated" value={f.tags} onChange={(e) => setF({ ...f, tags: e.target.value })} />
      <ImageField label="Meme image (original or licensed only)" value={f.imageUrl} onChange={(v) => setF({ ...f, imageUrl: v })} />
      {err && <p className="error">{err}</p>}
      <div className="row"><button className="btn ghost" onClick={() => save(false)}>Save draft</button><button className="btn" onClick={() => save(true)}>Save &amp; publish</button><button className="btn ghost" onClick={onDone}>Close</button></div>
    </div>
  );
}
