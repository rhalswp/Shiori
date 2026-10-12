import { ExploreMasonry } from '@/components/shiori/ExploreMasonry';
import {
  Avatar,
  BookCard,
  Choice,
  EmptyState,
  Filters,
  Heading,
  Pages,
  ReviewCard,
  TabBar,
} from '@/components/shiori';
import { translateContent, useLanguage } from '@/i18n/LanguageProvider';
import { useApp, useCatalog } from '@/state/AppContext';
import { ArrowRight, BookOpen, Hash } from 'lucide-react';
import { useEffect, useRef, useState } from 'react';

export function Discovery({
  kind,
  term,
  params,
}: {
  kind: string;
  term: string;
  params: URLSearchParams;
}) {
  const { BOOKS } = useCatalog();

  const { t } = useLanguage();
  const a = useApp(),
    [type, setType] = useState(kind === 'search' ? 'book' : kind === 'books' ? 'book' : 'review'),
    [genre, setGenre] = useState<string[]>(params.get('genre') ? [params.get('genre')!] : []),
    [mood, setMood] = useState<string[]>(params.get('mood') ? [params.get('mood')!] : []),
    [sort, setSort] = useState(
      params.get('sort') || (kind === 'search' ? '관련순' : kind === 'books' ? '인기순' : '최신순'),
    ),
    [page, setPage] = useState(1),
    [limit, setLimit] = useState(8),
    [tagInput, setTagInput] = useState(term),
    load = useRef<HTMLDivElement>(null);
  const isSearch = kind === 'search',
    isHash = kind === 'hashtags',
    tag = term || '책리뷰',
    query = term.toLowerCase();
  const baseBooks = isSearch
    ? BOOKS.filter((b) =>
        (b.title + t(b.title) + b.author + b.genre + t(b.genre) + b.description + t(b.description))
          .toLowerCase()
          .includes(query),
      )
    : BOOKS;
  const baseReviews = isHash
    ? a.reviews.filter((r) => r.tags.includes(tag))
    : isSearch
      ? a.reviews.filter((r) =>
          (
            r.title +
            t(r.title) +
            r.content +
            t(r.summary) +
            r.author +
            BOOKS.find((b) => b.id === r.bookId)?.title
          )
            .toLowerCase()
            .includes(query),
        )
      : a.reviews;
  const people = Array.from(
    new Map(a.reviews.map((r) => [r.userId, { id: r.userId, name: r.author }])).values(),
  ).filter((u) => !isSearch || u.name.toLowerCase().includes(query));
  const tags = Array.from(new Set(a.reviews.flatMap((r) => r.tags))),
    foundTags = tags.filter((tagValue) => tagValue.includes(term));
  const condition = (bookId: number, emotions: string[]) => {
    const b = BOOKS.find((b) => b.id === bookId);
    return (
      (!genre.length || genre.includes(b?.genre || '')) &&
      (!mood.length || emotions.some((e) => mood.includes(e)))
    );
  };
  let books = baseBooks.filter((b) => condition(b.id, [b.emotion]));
  if (sort === '조회순') books = books.sort((x, y) => y.views - x.views);
  else if (sort === '인기순') books = books.sort((x, y) => y.reviews - x.reviews);
  let reviews = baseReviews.filter((r) => condition(r.bookId, r.emotions));
  if (sort === '인기순') reviews = reviews.sort((x, y) => y.likes - x.likes);
  else if (sort === '조회순') reviews = reviews.sort((x, y) => y.views - x.views);
  else if (sort === '최신순')
    reviews = reviews.sort((x, y) => y.date.localeCompare(x.date) || y.id - x.id);
  useEffect(() => {
    setPage(1);
    setLimit(8);
  }, [genre, mood, sort, type]);
  useEffect(() => {
    const el = load.current;
    if (!el || type !== 'review') return;
    const observer = new IntersectionObserver(
      (entries) => {
        if (entries[0].isIntersecting) setLimit((v) => Math.min(v + 4, reviews.length));
      },
      { rootMargin: '180px' },
    );
    observer.observe(el);
    return () => observer.disconnect();
  }, [reviews.length, type, limit]);
  return (
    <div className="discovery-page">
      <Heading
        eyebrow={
          isSearch
            ? 'SEARCH RESULTS'
            : isHash
              ? 'DISCOVER BY HASHTAG'
              : type === 'book'
                ? 'FIND YOUR NEXT BOOK'
                : 'EVERY READING HAS A STORY'
        }
        title={t(
          isSearch
            ? `“${term}” 검색 결과`
            : isHash
              ? '취향을 잇는 해시태그'
              : type === 'book'
                ? '다음에 읽을 책을 찾아보세요'
                : '다른 독자의 시선으로 읽기',
        )}
        description={t(
          isSearch
            ? `도서 ${baseBooks.length} · 리뷰 ${baseReviews.length} · 사용자 ${people.length} · 해시태그 ${foundTags.length}`
            : isHash
              ? '작은 단어 하나에서, 비슷한 마음의 리뷰를 만나보세요.'
              : '마음에 닿는 이야기를 찾고, 나만의 책갈피를 남겨보세요.',
        )}
        action={
          !isSearch && type === 'review' ? (
            <button className="primary" onClick={() => a.openEditor()}>
              {t('\uB9AC\uBDF0 \uC4F0\uAE30')}
              <ArrowRight size={16} />
            </button>
          ) : undefined
        }
      />
      {translateContent(
        isHash && (
          <div className="hashtag-banner">
            <Hash size={37} />
            <div>
              <h2>#{translateContent(tag, t)}</h2>
              <p>
                {translateContent(baseReviews.length, t)}
                {t('\uAC1C\uC758 \uC774\uC57C\uAE30\uAC00 \uBAA8\uC5EC \uC788\uC5B4\uC694.')}
              </p>
            </div>
            <form
              onSubmit={(e) => {
                e.preventDefault();
                if (tagInput.trim())
                  a.nav('/hashtags/' + encodeURIComponent(tagInput.replace(/^#/, '').trim()));
              }}
            >
              <label className="sr-only" htmlFor="tag-search">
                {t('\uD574\uC2DC\uD0DC\uADF8 \uAC80\uC0C9')}
              </label>
              <input
                id="tag-search"
                value={tagInput}
                onChange={(e) => setTagInput(e.target.value)}
                placeholder={t('\uB2E4\uB978 \uD574\uC2DC\uD0DC\uADF8 \uCC3E\uAE30')}
              />
              <button aria-label={t('\uD574\uC2DC\uD0DC\uADF8 \uAC80\uC0C9')}>
                <ArrowRight size={19} />
              </button>
            </form>
          </div>
        ),
        t,
      )}
      {translateContent(
        isHash && (
          <div className="related-tags">
            <span>{t('\uD568\uAED8 \uB9CE\uC774 \uC4F0\uC774\uB294 \uD0DC\uADF8')}</span>
            {translateContent(
              tags
                .filter((tagValue) => tagValue !== tag)
                .slice(0, 5)
                .map((tagValue) => (
                  <button
                    onClick={() => a.nav('/hashtags/' + encodeURIComponent(tagValue))}
                    key={tagValue}
                  >
                    #{translateContent(tagValue, t)}
                  </button>
                )),
              t,
            )}
          </div>
        ),
        t,
      )}
      {translateContent(
        isSearch && (
          <>
            <div className="related-tags">
              <span>{t('\uAD00\uB828 \uAC80\uC0C9\uC5B4')}</span>
              {translateContent(
                [...baseBooks.map((b) => b.title), ...foundTags.map((tagValue) => '#' + tagValue)]
                  .filter((tagValue) => tagValue !== term)
                  .slice(0, 5)
                  .map((tagValue) => (
                    <button
                      key={tagValue}
                      onClick={() =>
                        a.nav(
                          tagValue.startsWith('#')
                            ? '/hashtags/' + encodeURIComponent(tagValue.slice(1))
                            : '/search/' + encodeURIComponent(tagValue),
                        )
                      }
                    >
                      {translateContent(tagValue, t)}
                    </button>
                  )),
                t,
              )}
            </div>
            <TabBar
              value={type}
              onChange={(v) => {
                setType(v);
                setGenre([]);
                setMood([]);
                setSort('관련순');
              }}
              items={[
                { value: 'book', label: `도서 (${baseBooks.length})` },
                { value: 'review', label: `리뷰 (${baseReviews.length})` },
                { value: 'user', label: `사용자 (${people.length})` },
                { value: 'tag', label: `해시태그 (${foundTags.length})` },
              ]}
            />
          </>
        ),
        t,
      )}
      {translateContent(
        !['user', 'tag'].includes(type) && (
          <Filters
            genre={genre}
            mood={mood}
            setGenre={setGenre}
            setMood={setMood}
            sort={sort}
            setSort={setSort}
            book={type === 'book'}
            search={isSearch}
          />
        ),
        t,
      )}
      <div className="result-heading">
        <p>
          {translateContent(
            type === 'book'
              ? books.length
              : type === 'review'
                ? reviews.length
                : type === 'user'
                  ? people.length
                  : foundTags.length,
            t,
          )}
          {t('\uAC1C\uC758 ')}
          {translateContent(
            type === 'book'
              ? '책'
              : type === 'review'
                ? '리뷰'
                : type === 'user'
                  ? '독자'
                  : '해시태그',
            t,
          )}
        </p>
        {translateContent(
          type === 'user' && (
            <Choice
              label={t('\uC0AC\uC6A9\uC790 \uC815\uB82C')}
              value={sort}
              onChange={setSort}
              options={['관련순', '인기순', '조회순']}
            />
          ),
          t,
        )}
        <span>
          {translateContent(
            type === 'review'
              ? '각자의 속도로, 각자의 시선으로'
              : type === 'book'
                ? '다음 책갈피가 기다리는 곳'
                : '',
            t,
          )}
        </span>
      </div>
      {translateContent(
        type === 'book' ? (
          books.length ? (
            <>
              <ExploreMasonry fullWidth>
                {translateContent(
                  books
                    .slice((page - 1) * 12, page * 12)
                    .map((b) => <BookCard book={b} key={b.id} />),
                  t,
                )}
              </ExploreMasonry>
              <Pages
                page={page}
                total={Math.ceil(books.length / 12)}
                onChange={(p) => {
                  setPage(p);
                  document.getElementById('main')?.scrollIntoView();
                }}
              />
            </>
          ) : (
            <EmptyState
              title={t('\uC870\uAC74\uC5D0 \uB9DE\uB294 \uCC45\uC774 \uC5C6\uC5B4\uC694')}
            />
          )
        ) : type === 'review' ? (
          reviews.length ? (
            <>
              <ExploreMasonry fullWidth>
                {translateContent(
                  reviews.slice(0, limit).map((r) => <ReviewCard review={r} key={r.id} />),
                  t,
                )}
              </ExploreMasonry>
              <div ref={load} className="load-status">
                {translateContent(
                  limit < reviews.length ? (
                    <button className="secondary" onClick={() => setLimit((v) => v + 4)}>
                      {t('\uB354 \uB9CE\uC740 \uB9AC\uBDF0 \uBCF4\uAE30')}
                    </button>
                  ) : (
                    <>
                      <BookOpen size={18} />
                      {t('\uBAA8\uB4E0 \uC774\uC57C\uAE30\uB97C \uC77D\uC5C8\uC5B4\uC694.')}
                    </>
                  ),
                  t,
                )}
              </div>
            </>
          ) : (
            <EmptyState
              title={t(
                '\uC544\uC9C1 \uC774 \uC870\uAC74\uC758 \uB9AC\uBDF0\uAC00 \uC5C6\uC5B4\uC694',
              )}
            />
          )
        ) : type === 'user' ? (
          people.length ? (
            <div className="user-grid">
              {translateContent(
                [...people]
                  .sort((x, y) =>
                    sort === '관련순' ? 0 : sort === '인기순' ? y.id - x.id : x.id - y.id,
                  )
                  .map((u) => (
                    <article className="user-card" key={u.id}>
                      <button onClick={() => a.nav('/users/' + u.id)}>
                        <Avatar name={u.name} size="large" />
                        <h3>{u.name}</h3>
                        <p className="muted">
                          {t(
                            '\uCC45 \uC0AC\uC774\uC5D0\uC11C \uC0C8\uB85C\uC6B4 \uC774\uC57C\uAE30\uB97C \uBC1C\uACAC\uD574\uC694.',
                          )}
                        </p>
                        <span>
                          {t('\uB9AC\uBDF0 ')}
                          {translateContent(a.reviews.filter((r) => r.userId === u.id).length, t)}
                        </span>
                      </button>
                      {translateContent(
                        u.id !== 1 && (
                          <button
                            className={a.followed.includes(u.id) ? 'secondary' : 'primary'}
                            onClick={() => a.toggleFollow(u.id)}
                          >
                            {translateContent(a.followed.includes(u.id) ? '팔로잉' : '팔로우', t)}
                          </button>
                        ),
                        t,
                      )}
                    </article>
                  )),
                t,
              )}
            </div>
          ) : (
            <EmptyState title={t('\uCC3E\uB294 \uB3C5\uC790\uAC00 \uC5C6\uC5B4\uC694')} />
          )
        ) : (
          <div className="tag-grid">
            {translateContent(
              foundTags.length ? (
                foundTags.map((tagValue) => (
                  <button
                    key={tagValue}
                    onClick={() => a.nav('/hashtags/' + encodeURIComponent(tagValue))}
                  >
                    <Hash size={24} />
                    <h3>{translateContent(tagValue, t)}</h3>
                    <span>
                      {translateContent(
                        a.reviews.filter((r) => r.tags.includes(tagValue)).length,
                        t,
                      )}
                      {t('\uAC1C\uC758 \uB9AC\uBDF0')}
                      <ArrowRight size={17} />
                    </span>
                  </button>
                ))
              ) : (
                <EmptyState
                  title={t('\uCC3E\uB294 \uD574\uC2DC\uD0DC\uADF8\uAC00 \uC5C6\uC5B4\uC694')}
                />
              ),
              t,
            )}
          </div>
        ),
        t,
      )}
    </div>
  );
}
