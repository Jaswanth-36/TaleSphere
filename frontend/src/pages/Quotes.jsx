import { useEffect, useState } from 'react';
import { api, qs } from '../api.js';
import { useApp } from '../context/AppContext.jsx';
import { QuoteCard, Pager } from '../components/Cards.jsx';
import { Chips, ListState, ResultBar, SearchBox, useList } from '../components/Filters.jsx';

export default function Quotes() {
  const { t, content } = useApp();
  const [category, setCategory] = useState('');
  const [q, setQ] = useState('');
  const [sort, setSort] = useState('newest');
  const [cats, setCats] = useState([]);

  useEffect(() => { setCategory(''); api(`/api/categories?type=quotes&language=${content}`).then(setCats).catch(() => setCats([])); }, [content]);
  const { data, error, setPage, retry } = useList(`/api/quotes?${qs({ language: content, category, q, sort, size: 12 })}`);
  const clear = () => { setCategory(''); setQ(''); setSort('newest'); };

  return (
    <>
      <h1>{t('quotes')}</h1>
      <div className="filters">
        <SearchBox value={q} onSearch={setQ} placeholder={t('search')} />
        <select value={sort} onChange={(e) => setSort(e.target.value)} aria-label={t('sort')}>
          <option value="newest">{t('newest')}</option><option value="oldest">{t('oldest')}</option>
        </select>
      </div>
      <Chips label={t('category')} value={category} onChange={setCategory} options={[['', t('all')], ...cats.map((c) => [c, c])]} />
      <ResultBar total={data?.total} active={!!(q || category || sort !== 'newest')} onClear={clear} />
      <ListState data={data} error={error} retry={retry}>
        <div className="grid">{data?.items.map((q) => <QuoteCard key={q.id} q={q} />)}</div>
      </ListState>
      {data && <Pager page={data.page} totalPages={data.totalPages} onPage={setPage} />}
    </>
  );
}
