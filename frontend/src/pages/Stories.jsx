import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { api, qs } from '../api.js';
import { useApp } from '../context/AppContext.jsx';
import { Pager, StoryCard } from '../components/Cards.jsx';
import { Chips, ListState, ResultBar, SearchBox, useList } from '../components/Filters.jsx';

export default function Stories() {
  const { t, content } = useApp();
  const [params, setParams] = useSearchParams();
  const q = params.get('q') || '';
  const category = params.get('category') || '';
  const length = params.get('length') || '';
  const sort = params.get('sort') || 'newest';
  const [cats, setCats] = useState([]);

  useEffect(() => { api(`/api/categories?type=stories&language=${content}`).then(setCats).catch(() => setCats([])); }, [content]);
  const { data, error, setPage, retry } = useList(`/api/stories?${qs({ language: content, category, q, sort, length, size: 9 })}`);

  const set = (k, v) => { const p = new URLSearchParams(params); v ? p.set(k, v) : p.delete(k); setParams(p, { replace: true }); };

  return (
    <>
      <h1>{t('stories')}</h1>
      <div className="filters">
        <SearchBox value={q} onSearch={(v) => set('q', v)} placeholder={t('search')} />
        <select value={length} onChange={(e) => set('length', e.target.value)} aria-label={t('length')}>
          <option value="">{t('length')}: {t('all')}</option>
          <option value="short">{t('short')}</option><option value="medium">{t('medium')}</option><option value="long">{t('long')}</option>
        </select>
        <select value={sort} onChange={(e) => set('sort', e.target.value)} aria-label={t('sort')}>
          <option value="newest">{t('newest')}</option><option value="oldest">{t('oldest')}</option>
          <option value="views">{t('views')}</option><option value="title">{t('title')}</option>
        </select>
      </div>
      <Chips label={t('category')} value={category} onChange={(v) => set('category', v)} options={[['', t('all')], ...cats.map((c) => [c, c])]} />
      <ResultBar total={data?.total} active={!!(q || category || length || sort !== 'newest')} onClear={() => setParams({})} />
      <ListState data={data} error={error} retry={retry}>
        <div className="grid">{data?.items.map((s) => <StoryCard key={s.id} s={s} />)}</div>
      </ListState>
      {data && <Pager page={data.page} totalPages={data.totalPages} onPage={setPage} />}
    </>
  );
}
