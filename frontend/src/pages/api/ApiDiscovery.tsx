import { CatalogResultCard } from '@/components/shiori/CatalogResultCard';
import { ExploreMasonry } from '@/components/shiori/ExploreMasonry';
import { bookView, reviewView, selectedIds } from '@/api/adapters';
import type * as C from '@/api/contracts';
import { errorMessage } from '@/api/http';
import { mergeCursorItems } from '@/api/policies';
import { booksApi, reviewsApi, searchApi } from '@/api/services';
import {
  BookCard,
  EmptyState,
  Filters,
  Heading,
  Pages,
  ReviewCard,
  TabBar,
} from '@/components/shiori';
import { useLanguage } from '@/i18n/LanguageProvider';
import { useApp } from '@/state/AppContext';
import { useEffect, useRef, useState } from 'react';
import { ApiStatus } from './ApiStatus';
import { useRemoteData } from './useRemoteData';
export function ApiDiscovery({
  kind,
  term,
  params,
}: {
  kind: string;
  term: string;
  params: URLSearchParams;
}) {
  const a = useApp(),
    { t } = useLanguage(),
    [type, setType] = useState<C.IntegratedSearchType>(
      kind === 'books' || kind === 'search' ? 'BOOK' : 'REVIEW',
    );
  const [genre, setGenre] = useState<string[]>(() =>
      params.getAll('genre').filter((name) => a.backend!.genres.some((item) => item.name === name)),
    ),
    [mood, setMood] = useState<string[]>(() =>
      params
        .getAll('mood')
        .filter((name) => a.backend!.emotions.some((item) => item.name === name)),
    ),
    [sort, setSort] = useState(
      params.get('sort') || (kind === 'search' ? '관련순' : kind === 'books' ? '인기순' : '최신순'),
    ),
    [page, setPage] = useState(1),
    [extra, setExtra] = useState<C.UserReviewSummaryResponse[]>([]),
    [cursor, setCursor] = useState<string | null>(null),
    [hasNext, setHasNext] = useState(false),
    [moreError, setMoreError] = useState(''),
    [moreBusy, setMoreBusy] = useState(false),
    moreLock = useRef(false),
    requestEpoch = useRef(0),
    [tag, setTag] = useState(term);
  const searching = kind === 'search',
    hash = kind === 'hashtags';
  const genreIds = selectedIds(genre, a.backend!.genres),
    emotionIds = selectedIds(mood, a.backend!.emotions);
  const sortCode =
    ({ 관련순: 'RELEVANCE', 최신순: 'LATEST', 인기순: 'POPULAR', 조회순: 'VIEW' } as const)[
      sort as '관련순' | '최신순' | '인기순' | '조회순'
    ] ?? 'RELEVANCE';
  const related = useRemoteData(
    () => (hash && term ? searchApi.relatedTags(term) : Promise.resolve(null)),
    [hash, term],
  );
  const filterKey = JSON.stringify({ genreIds, emotionIds, sortCode, type, term });
  useEffect(() => {
    setPage(1);
    setExtra([]);
    setCursor(null);
    setHasNext(false);
    setMoreError('');
    moreLock.current = false;
    setMoreBusy(false);
    requestEpoch.current++;
  }, [filterKey]);
  const query = { genreIds, emotionIds, sort: sortCode, page: page - 1, size: 12 };
  const q = useRemoteData(
    async (signal) => {
      if (hash && !term) return null;
      if (searching)
        return {
          mode: 'search' as const,
          value: await searchApi.search(type, { ...query, keyword: term }, signal),
        };
      if (type === 'BOOK')
        return { mode: 'book' as const, value: await booksApi.list(query, signal) };
      return {
        mode: 'review' as const,
        value: await reviewsApi.explore(
          {
            genreIds,
            emotionIds,
            size: 12,
            hashtag: hash ? term : undefined,
            sort: sortCode === 'RELEVANCE' ? 'LATEST' : sortCode,
          },
          signal,
        ),
      };
    },
    [filterKey, page],
  );
  useEffect(() => {
    if (q.data?.mode === 'review') {
      setExtra(q.data.value.content);
      setCursor(q.data.value.nextCursor);
      setHasNext(q.data.value.hasNext);
    }
  }, [q.data]);
  useEffect(() => {
    if (extra.length) a.backend?.cacheReviews(extra);
  }, [extra]);
  async function more() {
    if (moreLock.current || !hasNext || !cursor) return;
    const epoch = requestEpoch.current;
    moreLock.current = true;
    setMoreBusy(true);
    setMoreError('');
    try {
      const next = await reviewsApi.explore({
        genreIds,
        emotionIds,
        size: 12,
        hashtag: hash ? term : undefined,
        sort: sortCode === 'RELEVANCE' ? 'LATEST' : sortCode,
        cursor,
      });
      if (requestEpoch.current === epoch) {
        setExtra((v) => mergeCursorItems(v, next.content));
        setCursor(next.nextCursor);
        setHasNext(next.hasNext);
      }
    } catch (e) {
      if (requestEpoch.current === epoch) setMoreError(errorMessage(e));
    } finally {
      if (requestEpoch.current === epoch) {
        moreLock.current = false;
        setMoreBusy(false);
      }
    }
  }
  const searchResult = q.data?.mode === 'search' ? q.data.value : undefined;
  const result = searchResult?.result as
    | C.BookSearchResponse
    | C.IntegratedSearchPageResponse
    | undefined;
  const books =
    q.data?.mode === 'book'
      ? q.data.value.content
      : searching && type === 'BOOK'
        ? ((result?.content ?? []) as C.BookSearchItemResponse[])
        : [];
  const reviewItems = !searching && q.data?.mode === 'review' ? extra : [];
  const pageResult = q.data?.mode === 'book' ? q.data.value : result;
  return (
    <div className="discovery-page">
      <Heading
        eyebrow={
          searching
            ? 'SEARCH RESULTS'
            : hash
              ? 'DISCOVER BY HASHTAG'
              : type === 'BOOK'
                ? 'FIND YOUR NEXT BOOK'
                : 'EVERY READING HAS A STORY'
        }
        title={t(
          searching
            ? `“${term}” 검색 결과`
            : hash
              ? '취향을 잇는 해시태그'
              : type === 'BOOK'
                ? '다음에 읽을 책을 찾아보세요'
                : '다른 독자의 시선으로 읽기',
        )}
        action={
          type === 'REVIEW' && !searching ? (
            <button className="primary" onClick={() => a.openEditor()}>
              {t('리뷰 쓰기')}
            </button>
          ) : undefined
        }
      />
      {hash && (
        <form
          className="related-tags"
          onSubmit={(e) => {
            e.preventDefault();
            if (tag.trim()) a.nav('/hashtags/' + encodeURIComponent(tag.replace(/^#/, '').trim()));
          }}
        >
          <input
            maxLength={50}
            aria-label={t('해시태그 검색')}
            value={tag}
            onChange={(e) => setTag(e.target.value)}
            placeholder={t('다른 해시태그 찾기')}
          />
          <button className="secondary">{t('검색')}</button>
        </form>
      )}
      {hash && related.data && (
        <div className="related-tags">
          {related.data.relatedTags.map((h) => (
            <button key={h.id} onClick={() => a.nav('/hashtags/' + encodeURIComponent(h.name))}>
              #{h.name}
            </button>
          ))}
        </div>
      )}
      {searching && (
        <>
          <TabBar
            value={type}
            onChange={(v) => {
              setType(v as C.IntegratedSearchType);
              setSort('관련순');
            }}
            items={['BOOK', 'REVIEW', 'USER'].map((v) => ({
              value: v,
              label:
                t(v === 'BOOK' ? '도서' : v === 'REVIEW' ? '리뷰' : '사용자') +
                (searchResult
                  ? ' (' +
                    searchResult.counts[
                      v === 'BOOK' ? 'book' : v === 'REVIEW' ? 'review' : 'user'
                    ] +
                    ')'
                  : ''),
            }))}
          />
          <div className="related-tags">
            {searchResult?.related.map((item) => (
              <button
                key={item.type + item.id}
                onClick={() =>
                  a.nav(
                    item.type === 'BOOK'
                      ? '/books/' + item.id
                      : item.type === 'REVIEW'
                        ? '/reviews/' + item.id
                        : '/users/' + item.id,
                  )
                }
              >
                {item.title}
              </button>
            ))}
          </div>
        </>
      )}
      {type !== 'USER' && (
        <Filters
          genre={genre}
          mood={mood}
          setGenre={setGenre}
          setMood={setMood}
          sort={sort}
          setSort={setSort}
          search={searching}
          book={type === 'BOOK'}
        />
      )}
      {q.loading || q.error ? (
        <ApiStatus {...q} />
      ) : hash && !term ? (
        <EmptyState
          title={t('해시태그 검색')}
          description={t('# 뒤에 검색할 단어를 입력해주세요.')}
        />
      ) : type === 'BOOK' ? (
        <>
          <ExploreMasonry fullWidth>
            {books.map((b) => (
              <BookCard key={b.id} book={bookView(b)} />
            ))}
          </ExploreMasonry>
          {!books.length && <EmptyState title={t('검색 결과가 없어요.')} />}
        </>
      ) : searching && type === 'USER' ? (
        <ExploreMasonry fullWidth>
          {((result?.content ?? []) as C.IntegratedUserSearchItemResponse[]).map((u) => (
            <button
              className="review-card user-search-card"
              key={u.id}
              onClick={() => a.nav('/users/' + u.id)}
            >
              <h3>{u.nickname}</h3>
              <p>
                {t('팔로워')} {u.followerCount}
              </p>
            </button>
          ))}
        </ExploreMasonry>
      ) : searching ? (
        <ExploreMasonry fullWidth>
          {((result?.content ?? []) as C.IntegratedReviewSearchItemResponse[]).map((r) => (
            <CatalogResultCard
              key={r.id}
              title={r.title}
              image={r.thumbnailUrl}
              summary={r.content}
              author={r.authorNickname}
              bookTitle={r.bookTitle ?? undefined}
              onOpen={() => a.nav('/reviews/' + r.id)}
            />
          ))}
        </ExploreMasonry>
      ) : (
        <>
          <ExploreMasonry fullWidth>
            {reviewItems.map((r) => (
              <ReviewCard key={r.id} review={reviewView(r, a.profile.id)} />
            ))}
          </ExploreMasonry>
          {!reviewItems.length && <EmptyState title={t('새로운 리뷰를 기다리는 중이에요')} />}
          <div className="load-more-wrap">
            {moreError && <p role="alert">{t(moreError)}</p>}
            {hasNext && (
              <button className="secondary" disabled={moreBusy} onClick={more}>
                {t(moreBusy ? '화면을 불러오는 중이에요.' : '더 많은 리뷰 보기')}
              </button>
            )}
          </div>
        </>
      )}
      {pageResult && (
        <Pages
          page={page}
          total={Math.min(pageResult.totalPages, Math.floor(10000 / 12))}
          onChange={setPage}
        />
      )}
    </div>
  );
}
