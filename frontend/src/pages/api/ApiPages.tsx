import { invalidateReviewReports } from '@/api/reportCache';
import { ApiBestBooks } from './ApiBestBooks';
import { ApiBookReviews } from './ApiBookReviews';
import { CatalogResultCard } from '@/components/shiori/CatalogResultCard';
import { HomeHero, type HeroSlide } from '@/components/shiori/HomeHero';
import { QuoteStrip } from '@/components/shiori/QuoteStrip';
import { Progress } from '@/components/ui/progress';
import { ArrowRight, PenLine, Settings as SettingsIcon, Target } from 'lucide-react';
import {
  bookDetailView,
  bookView,
  detailReviewView,
  formatRelativeTime,
  reviewView,
} from '@/api/adapters';
import type * as C from '@/api/contracts';
import { errorMessage, getSessionVersion } from '@/api/http';
import { LIMITS, mergeCursorItems } from '@/api/policies';
import { booksApi, mainApi, reviewsApi, usersApi } from '@/api/services';
import {
  Avatar,
  BookCard,
  Cover,
  EmptyState,
  Heading,
  Pages,
  Rating,
  ReviewCard,
  SectionHead,
  TabBar,
} from '@/components/shiori';
import { ReviewPreviewCard } from '@/components/shiori/ReviewPreviewCard';
import { useLanguage } from '@/i18n/LanguageProvider';
import { useApp } from '@/state/AppContext';
import { lazy, Suspense, useEffect, useRef, useState } from 'react';
import { Auth } from '../AuthPage';
import { ApiCurationRow } from './ApiCurationRow';
import { ApiFollowDialog } from './ApiFollowDialog';
import { ApiStatus } from './ApiStatus';
import { useRemoteData } from './useRemoteData';
const Reports = lazy(() => import('./ApiReports'));
export function ApiHome() {
  const a = useApp(),
    { t } = useLanguage();
  // Each section keeps its own loading/error/retry state so a partial outage
  // cannot hide unrelated home content.
  const backend = a.backend!;
  const hero = useRemoteData(mainApi.hero, []);
  const recommended = useRemoteData(mainApi.recommended, []);
  const popular = useRemoteData(mainApi.popularReviews, []);
  const sentences = useRemoteData(mainApi.sentences, []);
  const memberKey = backend.authReady && a.auth ? getSessionVersion() + ':' + a.profile.id : null;
  const personal = useRemoteData(async () => {
    if (memberKey === null) return null;
    return { memberKey, result: await mainApi.personal() };
  }, [memberKey]);
  // Child effects run first. Mount metadata-dependent rows after the hero request starts.
  const [started, setStarted] = useState(false);
  useEffect(() => setStarted(true), []);
  const memberResult = personal.data?.memberKey === memberKey ? personal.data : null;
  const waiting = !backend.authReady || (a.auth && !memberResult && !personal.error);
  const d = {
      hero: hero.data ?? { recentlyRead: null, emotion: null, genre: null },
      popular: popular.data ?? { reviews: [] },
      recommended: recommended.data ?? { books: [], generatedDate: '' },
      sentences: sentences.data ?? { sentences: [] },
      personal: memberResult?.result,
    },
    cards = [
      d.hero.recentlyRead,
      d.hero.emotion?.book,
      d.hero.genre?.book,
      d.personal?.book,
    ].filter((b): b is NonNullable<typeof b> => !!b),
    heroBooks = [d.hero.recentlyRead, d.hero.emotion?.book, d.hero.genre?.book, d.personal?.book];
  const fallback = cards[0] ?? d.recommended.books[0];
  const slideBook = (i: number) => {
    const raw = heroBooks[i] ?? d.recommended.books[i] ?? fallback;
    return raw ? { ...bookView(raw), genre: i === 2 ? (d.hero.genre?.themeName ?? '') : '' } : null;
  };
  const [todayBook, emotionBook, genreBook, personalBook] = heroBooks.map((_, i) => slideBook(i));
  const slides: HeroSlide[] = [
    {
      label: '오늘의 책',
      title: '조용한 밤,\n책 한 권의 온기.',
      text: '서두르지 않아도 괜찮아요.\n오늘 당신의 마음에 남을 이야기를 만나보세요.',
      cta: '오늘의 책 만나기',
      book: todayBook,
      onAction: () => a.nav(todayBook ? '/books/' + todayBook.id : '/books'),
    },
    {
      label: '마음으로 고르는 책',
      title: '지금의 마음을\n문장으로 만나세요.',
      text: '즐거움도, 그리움도, 작은 용기도.\n내 마음과 닮은 책을 함께 찾아요.',
      cta: '감정으로 탐색하기',
      book: emotionBook,
      onAction: () =>
        a.nav(
          d.hero.emotion?.themeName
            ? '/reviews?mood=' + encodeURIComponent(d.hero.emotion.themeName)
            : '/reviews',
        ),
    },
    {
      label: '새로운 세계',
      title: '한 장을 넘기면,\n다른 세계가 열려요.',
      text: '익숙한 하루에 낯선 상상 한 조각.\n다음에 펼칠 이야기를 골라보세요.',
      cta: '새로운 책 찾아보기',
      book: genreBook,
      onAction: () => a.nav('/books'),
    },
    {
      label: a.auth ? '당신을 위한 추천' : '함께 읽는 마음',
      title: a.auth ? '당신의 취향이\n다음 책을 안내해요.' : '좋은 책은\n함께 읽을 때 더 좋아요.',
      text: a.auth
        ? d.personal?.reason?.trim() ||
          '좋아하는 장르와 마음에 남은 감정으로\n새로운 이야기를 찾아보세요.'
        : '누군가의 감상에서 새로운 시선을 발견하고\n당신만의 독서 기록을 남겨보세요.',
      cta: a.auth ? '내 취향 둘러보기' : '리뷰 탐색하기',
      book: personalBook,
      onAction: () => a.nav(d.personal?.book ? '/books/' + d.personal.book.id : '/reviews'),
    },
  ];
  // Keep the public introduction first for guests; members start with their recommendation.
  const orderedSlides = d.personal?.book
    ? [slides[3], ...slides.slice(0, 3)]
    : a.auth
      ? slides.slice(0, 3)
      : slides;
  return (
    <>
      {waiting || (hero.loading && !d.personal?.book) ? (
        <section className="hero-banner" aria-busy="true" aria-label={t('홈 추천 배너')}>
          <div className="hero-placeholder" role="status" />
        </section>
      ) : hero.error && !d.personal?.book ? (
        <section aria-label={t('홈 추천 배너')}>
          <ApiStatus {...hero} />
        </section>
      ) : (
        <HomeHero key={memberKey} slides={orderedSlides} />
      )}
      {a.auth && personal.error && (
        <section aria-label={t('회원 추천')}>
          <ApiStatus {...personal} />
        </section>
      )}
      <section className="home-section">
        <SectionHead eyebrow="A LITTLE RECOMMENDATION" title={t('다음 책장을 채울 이야기')} />
        {recommended.loading || recommended.error ? (
          <ApiStatus {...recommended} />
        ) : (
          <>
            <p className="section-note">{d.recommended.generatedDate}</p>
            <div className="recommend-grid">
              {d.recommended.books.map((b) => (
                <BookCard key={b.id} book={bookView(b)} />
              ))}
            </div>
          </>
        )}
      </section>
      <section className="home-section">
        <SectionHead
          eyebrow="READERS’ NOTES"
          title={t('좋은 책 곁에는, 좋은 리뷰')}
          onMore={() => a.nav('/reviews?sort=' + encodeURIComponent('인기순'))}
        />
        {popular.loading || popular.error ? (
          <ApiStatus {...popular} />
        ) : (
          <div className="home-reviews home-review-row">
            {d.popular.reviews.slice(0, 4).map((r) => (
              <ReviewPreviewCard
                key={r.id}
                review={{
                  id: r.id,
                  title: r.title,
                  book: r.book ? bookView({ ...r.book, thumbnailUrl: r.thumbnailUrl }) : null,
                  author: r.author.nickname,
                  userId: r.author.id,
                  rating: r.rating,
                  likes: r.likeCount,
                }}
              />
            ))}
          </div>
        )}
      </section>
      {backend.error ? (
        <ApiStatus loading={false} error={backend.error} retry={backend.retry} />
      ) : started && backend.ready ? (
        <>
          <section className="home-section curation-section">
            <SectionHead eyebrow="YOUR NEXT CHAPTER" title={t('어떤 이야기를 읽고 싶나요?')} />
            <ApiCurationRow kind="GENRE" knownBooks={[...d.recommended.books, ...cards]} />
            <ApiCurationRow kind="EMOTION" knownBooks={[...d.recommended.books, ...cards]} />
          </section>
          <ApiBestBooks />
        </>
      ) : null}
      {sentences.loading || sentences.error ? (
        <section className="home-section" aria-label={t('책 속 문장')}>
          <ApiStatus {...sentences} />
        </section>
      ) : (
        <QuoteStrip
          items={d.sentences.sentences.map((sentence) => ({
            id: sentence.id,
            content: sentence.content,
            attribution: [
              sentence.book ? `『${sentence.book.title}』` : '',
              sentence.author.nickname,
            ]
              .filter(Boolean)
              .join(' · '),
            onOpen: sentence.book ? () => a.nav('/books/' + sentence.book!.id) : undefined,
          }))}
        />
      )}
    </>
  );
}
export function ApiBookDetail({ id }: { id: number }) {
  const a = useApp(),
    { t } = useLanguage(),
    [tab, setTab] = useState('소개');
  const q = useRemoteData((s) => booksApi.detail(id, s), [id]);
  const sentences = useRemoteData(() => booksApi.sentences(id), [id]);
  useEffect(() => {
    if (q.data) {
      a.backend!.cacheBooks([bookDetailView(q.data)]);
      a.setRemoteShelf?.(id, q.data.isRead ? 'READ' : q.data.isWished ? 'WISH' : null);
    }
  }, [q.data]);
  const report = (
    <section key="report" className="book-report">
      <SectionHead eyebrow="READING INSIGHTS" title={t('이 책을 읽은 마음들')} />
      <Suspense fallback={<ApiStatus loading error="" />}>
        <Reports id={id} kind="book" />
      </Suspense>
    </section>
  );
  if (q.loading)
    return (
      <>
        <ApiStatus {...q} />
        {report}
      </>
    );
  if (q.error || !q.data) return <ApiStatus {...q} />;
  const b = {
    ...q.data,
    ...(a.catalog?.books.find((book) => book.id === id)?.isRead !== undefined
      ? {
          isRead: a.catalog.books.find((book) => book.id === id)!.isRead,
          isWished: a.catalog.books.find((book) => book.id === id)!.isWished,
        }
      : {}),
  };
  return (
    <>
      <button className="back-link" onClick={() => a.nav('/books')}>
        {t('책 탐색')}
      </button>
      <section className="book-detail-top">
        <div className="detail-cover">
          <Cover book={bookDetailView(b)} />
        </div>
        <div className="book-detail-info">
          <p className="eyebrow">{t(b.genre.name)}</p>
          <h1>{b.title}</h1>
          <p className="book-author">{b.author}</p>
          <p className="muted">
            {b.publisher} {b.publishedAt}
          </p>
          <p className="book-description">{b.bookIntro}</p>
          <div className="book-detail-stats">
            <strong>
              {b.averageRating ?? '—'}
              <small>{t('10점 만점')}</small>
            </strong>
            <div>
              <b>{b.reviewCount}</b>
              <small>{t('독자의 리뷰')}</small>
            </div>
          </div>
          <div className="detail-actions">
            <button
              className="secondary"
              disabled={b.isRead}
              onClick={() => a.setShelf(id, 'WISH')}
            >
              {t(b.isWished ? '읽고 싶은 책에 담김' : '읽고 싶은 책')}
            </button>
            <button className="secondary" onClick={() => a.setShelf(id, 'READ')}>
              {t(b.isRead ? '읽은 책' : '읽음으로 기록')}
            </button>
            <button className="primary" onClick={() => a.openEditor(undefined, bookDetailView(b))}>
              {t('리뷰 쓰기')}
            </button>
          </div>
        </div>
      </section>
      {report}
      <TabBar
        value={tab}
        onChange={setTab}
        items={['소개', '리뷰', '문장'].map((value) => ({ value, label: t(value) }))}
      />
      {tab === '소개' ? (
        <section className="book-introduction">
          <div>
            {b.bookIntro && (
              <>
                <h2>{t('책 소개')}</h2>
                <p>{b.bookIntro}</p>
              </>
            )}
            {b.toc && (
              <>
                <h2>{t('목차')}</h2>
                <p className="api-preline">{b.toc}</p>
              </>
            )}
            {b.authorIntro && (
              <>
                <h2>{t('저자 소개')}</h2>
                <p>{b.authorIntro}</p>
              </>
            )}
          </div>
        </section>
      ) : tab === '리뷰' ? (
        <section className="detail-section">
          <ApiBookReviews key={id} id={id} />
        </section>
      ) : (
        <section className="detail-section">
          {sentences.loading || sentences.error ? (
            <ApiStatus {...sentences} />
          ) : (
            sentences.data?.sentences.map((s) => (
              <div className="sentence-row" key={s.id}>
                <p>{s.content}</p>
                <small>{s.author.nickname}</small>
              </div>
            ))
          )}
          <button
            className="secondary"
            onClick={() => {
              if (a.needAuth()) a.setQuoteOpen(true);
            }}
          >
            {t('문장 기록하기')}
          </button>
        </section>
      )}
    </>
  );
}
export function ApiReviewDetail({ id }: { id: number }) {
  const a = useApp(),
    { t, language } = useLanguage(),
    [revision, setRevision] = useState(0),
    [text, setText] = useState(''),
    [reply, setReply] = useState<number | null>(null),
    [edit, setEdit] = useState<number | null>(null),
    [busy, setBusy] = useState(false),
    [error, setError] = useState(''),
    [image, setImage] = useState(0);
  const commentLock = useRef(false);
  const q = useRemoteData(
    () => Promise.all([reviewsApi.detail(id), reviewsApi.comments(id)]),
    [id, revision],
  );
  useEffect(() => {
    if (q.data) {
      const r = q.data[0];
      a.setReviews((rs) => mergeCursorItems(rs, [detailReviewView(r)]));
      a.setRemoteFlag?.('liked', id, r.isLiked);
      a.setRemoteFlag?.('saved', id, r.isBookmarked);
    }
  }, [q.data]);
  const commentValue = new URLSearchParams(a.route.split('?')[1] ?? '').get('commentId');
  const targetComment =
    commentValue &&
    /^\d+$/.test(commentValue) &&
    Number.isSafeInteger(Number(commentValue)) &&
    Number(commentValue) > 0
      ? Number(commentValue)
      : null;
  const focusedComment = useRef('');
  useEffect(() => {
    if (!targetComment || q.loading || !q.data) return;
    const key = id + ':' + targetComment;
    if (focusedComment.current === key) return;
    focusedComment.current = key;
    const node = document.getElementById('review-' + id + '-comment-' + targetComment);
    if (!node) {
      a.notify(t('대상 댓글을 찾을 수 없어요. 삭제되었을 수 있어요.'));
      return;
    }
    node.scrollIntoView?.({
      block: 'center',
      behavior: window.matchMedia?.('(prefers-reduced-motion: reduce)').matches ? 'auto' : 'smooth',
    });
    node.focus({ preventScroll: true });
  }, [id, targetComment, q.loading, q.data]);
  if (q.loading || q.error || !q.data) return <ApiStatus {...q} />;
  const [r, comments] = q.data,
    photos = [...r.images].sort((x, y) => x.displayOrder - y.displayOrder),
    current = a.reviews.find((x) => x.id === id);
  async function run(action: () => Promise<unknown>) {
    if (commentLock.current) return;
    commentLock.current = true;
    setBusy(true);
    setError('');
    try {
      await action();
      setRevision((v) => v + 1);
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      commentLock.current = false;
      setBusy(false);
    }
  }
  async function submit() {
    if (busy || commentLock.current) return;
    if (!a.needAuth()) return;
    if (!text.trim() || text.length > LIMITS.comment) {
      setError('댓글은 1–1000자로 입력해주세요.');
      return;
    }
    await run(async () => {
      if (edit) await reviewsApi.updateComment(edit, text.trim());
      else await reviewsApi.createComment(id, { content: text.trim(), replyToCommentId: reply });
      setText('');
      setReply(null);
      setEdit(null);
    });
  }
  function cancelCompose() {
    setText('');
    setReply(null);
    setEdit(null);
    setError('');
  }
  function row(c: C.CommentResponse, child = false) {
    return (
      <div
        key={c.id}
        id={'review-' + id + '-comment-' + c.id}
        tabIndex={c.id === targetComment ? -1 : undefined}
        aria-current={c.id === targetComment ? 'location' : undefined}
        className={
          'comment-row ' +
          (child ? 'reply-row ' : '') +
          (c.id === targetComment ? 'comment-target' : '')
        }
      >
        <Avatar name={c.author.nickname} image={c.author.profileImageUrl ?? undefined} />
        <div className="comment-body">
          {c.id === targetComment && (
            <span className="comment-target-label">{t('알림에서 이동한 댓글')}</span>
          )}
          <b>{c.author.nickname}</b>
          <small>{formatRelativeTime(c.createdAt, language)}</small>
          <p>
            {c.replyToUser && !c.isDeleted && '@' + c.replyToUser.nickname + ' '}
            {c.isDeleted ? t('삭제된 댓글입니다.') : c.content}
          </p>
          {!c.isDeleted && (
            <button
              className="text-button"
              disabled={busy}
              onClick={() => {
                if (a.needAuth()) {
                  setReply(c.id);
                  setEdit(null);
                  setText('');
                  setError('');
                }
              }}
            >
              {t('답글 달기')}
            </button>
          )}
          {c.isMine && !c.isDeleted && (
            <>
              <button
                className="text-button"
                disabled={busy}
                onClick={() => {
                  setEdit(c.id);
                  setText(c.content);
                  setReply(null);
                  setError('');
                }}
              >
                {t('수정')}
              </button>
              <button
                className="text-button danger"
                disabled={busy}
                onClick={() =>
                  a.confirm(
                    '댓글을 삭제할까요?',
                    '답글이 있는 댓글은 삭제 표시를 남깁니다.',
                    () => void run(() => reviewsApi.removeComment(c.id)),
                  )
                }
              >
                {t('삭제')}
              </button>
            </>
          )}
        </div>
      </div>
    );
  }
  return (
    <>
      <button className="back-link" onClick={() => a.nav('/reviews')}>
        {t('리뷰 탐색')}
      </button>
      <article className="review-detail">
        <div className="review-detail-heading">
          <p className="eyebrow">A READER’S NOTE</p>
          <h1>{r.title}</h1>
          <div className="detail-author-row">
            <button className="author-line" onClick={() => a.nav('/users/' + r.author.id)}>
              <Avatar name={r.author.nickname} image={r.author.profileImageUrl ?? undefined} />
              {r.author.nickname}
            </button>
            {r.isMine && (
              <button className="secondary" onClick={() => a.openEditor(detailReviewView(r))}>
                {t('수정')}
              </button>
            )}
          </div>
          <Rating value={r.rating} />
        </div>
        {photos.length > 0 && (
          <div className="review-detail-image">
            <img
              src={photos[Math.min(image, photos.length - 1)]?.imageUrl ?? undefined}
              alt={r.title ?? ''}
            />
            {photos.length > 1 && (
              <div className="image-controls">
                <button
                  className="secondary"
                  onClick={() => setImage((v) => (v + photos.length - 1) % photos.length)}
                >
                  {t('이전 이미지')}
                </button>
                <span>
                  {image + 1}/{photos.length}
                </span>
                <button
                  className="secondary"
                  onClick={() => setImage((v) => (v + 1) % photos.length)}
                >
                  {t('다음 이미지')}
                </button>
              </div>
            )}
          </div>
        )}
        <div className="review-prose">
          {(r.content ?? '').split('\n').map((p, i) => (
            <p key={i}>{p}</p>
          ))}
        </div>
        <div className="chips">
          {r.hashtags.map((h) => (
            <button
              className="chip"
              key={h.id}
              onClick={() => a.nav('/hashtags/' + encodeURIComponent(h.name))}
            >
              #{h.name}
            </button>
          ))}
        </div>
        <div className="review-detail-actions">
          <button className="secondary" onClick={() => a.toggleLike(id)}>
            {t(a.liked.includes(id) ? '좋아요 취소' : '좋아요')}{' '}
            {(current?.likes ?? r.likeCount - (r.isLiked ? 1 : 0)) + (a.liked.includes(id) ? 1 : 0)}
          </button>
          <button className="secondary" onClick={() => a.toggleSave(id)}>
            {t(a.saved.includes(id) ? '저장됨' : '리뷰 저장')}
          </button>
          {r.isMine && (
            <button
              className="text-button danger"
              onClick={() =>
                a.confirm(
                  '리뷰를 삭제할까요?',
                  '읽은 책 기록은 유지돼요.',
                  () =>
                    void run(async () => {
                      await reviewsApi.remove(id);
                      invalidateReviewReports(r.author.id, r.book?.id ?? null);
                      a.nav('/mypage');
                    }),
                )
              }
            >
              {t('삭제')}
            </button>
          )}
        </div>
        {r.book && (
          <button className="review-book-link" onClick={() => a.nav('/books/' + r.book!.id)}>
            <h3>{r.book?.title}</h3>
            <p>{r.book.author}</p>
          </button>
        )}
        <section className="comments-section">
          <h2>
            {t('함께 나누는 이야기')} ({r.commentCount})
          </h2>
          {comments.content.map((c) => (
            <div key={c.id}>
              {row(c)}
              {c.replies.map((x) => row(x, true))}
            </div>
          ))}
          <div className="comment-compose">
            {(reply || edit) && (
              <p>
                {t(edit ? '댓글 수정 중' : '답글 달기')}{' '}
                <button className="text-button" disabled={busy} onClick={cancelCompose}>
                  {t('취소')}
                </button>
              </p>
            )}
            <textarea
              disabled={busy}
              maxLength={1000}
              id="comment-input"
              aria-label={t('댓글 입력')}
              placeholder={t('책에 대한 마음을 함께 나눠보세요.')}
              value={text}
              onChange={(e) => {
                setText(e.target.value);
                setError('');
              }}
            />
            <div className="comment-compose-footer">
              <span>{text.length}/1000</span>
              <button className="primary" disabled={busy} onClick={submit}>
                {t(edit ? '댓글 수정' : '댓글 등록')}
              </button>
            </div>
          </div>
          {error && (
            <p role="alert" className="error">
              {t(error)}
            </p>
          )}
        </section>
      </article>
    </>
  );
}
export function ApiLibrary({ embedded = false }: { embedded?: boolean }) {
  const a = useApp(),
    { t } = useLanguage(),
    [type, setType] = useState<'BOOKMARK' | 'WISH' | 'READ'>('BOOKMARK'),
    [page, setPage] = useState(1),
    [revision, setRevision] = useState(0),
    [error, setError] = useState('');
  const q = useRemoteData(
    () => (a.auth ? usersApi.library(type, { page: page - 1, size: 4 }) : Promise.resolve(null)),
    [a.auth, type, page, revision],
  );
  if (!a.auth) return <Auth mode="login" />;
  return (
    <div className={embedded ? 'profile-shelf' : 'discovery-page'}>
      {!embedded && <Heading eyebrow="MY BOOKSHELF" title={t('나의 작은 서재')} />}
      <TabBar
        value={type}
        onChange={(v) => {
          setType(v as typeof type);
          setPage(1);
        }}
        items={[
          { value: 'BOOKMARK', label: t('저장한 리뷰') },
          { value: 'WISH', label: t('읽고 싶은 책') },
          { value: 'READ', label: t('읽은 책') },
        ]}
      />
      {q.loading || q.error ? (
        <ApiStatus {...q} />
      ) : (
        <>
          <div className="profile-shelf-grid">
            {q.data?.content.map((item, i) => (
              <CatalogResultCard
                key={item.review?.id ?? item.book?.id ?? i}
                title={item.review?.title ?? item.book?.title ?? ''}
                image={item.review?.thumbnailUrl ?? item.book?.thumbnailUrl}
                author={item.book?.author}
                bookTitle={item.review ? (item.book?.title ?? undefined) : undefined}
                onOpen={() =>
                  item.review
                    ? a.nav('/reviews/' + item.review.id)
                    : item.book && a.nav('/books/' + item.book.id)
                }
              >
                {type === 'WISH' && item.book && (
                  <button
                    className="secondary"
                    onClick={async () => {
                      try {
                        await booksApi.read(item.book!.id);
                        setRevision((v) => v + 1);
                      } catch (e) {
                        setError(errorMessage(e));
                      }
                    }}
                  >
                    {t('읽음으로 기록')}
                  </button>
                )}
              </CatalogResultCard>
            ))}
          </div>
          {!q.data?.content.length && <EmptyState title={t('아직 기록이 없어요')} />}
          <Pages page={page} total={q.data?.totalPages ?? 0} onChange={setPage} />
          {error && <p role="alert">{t(error)}</p>}
        </>
      )}
    </div>
  );
}
export function ApiProfile({ userId }: { userId?: number }) {
  const a = useApp(),
    { t } = useLanguage(),
    id = userId ?? (a.auth ? a.profile.id : undefined),
    [page, setPage] = useState(1),
    [follows, setFollows] = useState<'followers' | 'followings' | null>(null);
  const q = useRemoteData(async () => {
    if (!id) return null;
    const [profile, reviews, sentences, goal] = await Promise.all([
      usersApi.profile(id),
      reviewsApi.userList(id, { page: page - 1, size: 4 }),
      usersApi.sentences(id),
      a.auth && id === a.profile.id ? usersApi.goal() : Promise.resolve(null),
    ]);
    return { profile, reviews, sentences, goal };
  }, [id, page]);
  useEffect(() => {
    const refreshSentences = () => {
      void q.retry();
    };

    window.addEventListener('shiori:sentences-changed', refreshSentences);

    return () => {
      window.removeEventListener('shiori:sentences-changed', refreshSentences);
    };
  }, [q.retry]);
  useEffect(() => {
    if (q.data) a.backend?.cacheReviews(q.data.reviews.content);
  }, [q.data]);
  if (!id && !a.auth) return <Auth mode="login" />;
  const report = (
    <section key="report" className="home-section">
      <SectionHead eyebrow="MY READING REPORT" title={t('책으로 그려보는 나의 취향')} />
      {a.auth ? (
        <Suspense fallback={<ApiStatus loading error="" />}>
          <Reports id={id!} kind="user" />
        </Suspense>
      ) : (
        <EmptyState title={t('로그인하면 독서 취향을 볼 수 있어요')} />
      )}
    </section>
  );
  if (q.loading)
    return (
      <div className="profile-page">
        <ApiStatus {...q} />
        {report}
      </div>
    );
  if (q.error || !q.data) return <ApiStatus {...q} />;
  const { profile, reviews, sentences, goal } = q.data;
  return (
    <div className="profile-page">
      <section className="profile-banner">
        <div className="profile-person">
          <Avatar
            name={profile.nickname}
            image={profile.profileImageUrl ?? undefined}
            size="profile"
          />
          <div>
            <p className="eyebrow">MY READING JOURNEY</p>
            <h1>{profile.nickname}</h1>
            <p>{profile.bio}</p>
            <div className="profile-counts">
              <span>
                {t('리뷰')} {profile.reviewCount}
              </span>
              <button className="text-button" onClick={() => setFollows('followers')}>
                {t('팔로워')} {profile.followerCount}
              </button>
              <button className="text-button" onClick={() => setFollows('followings')}>
                {t('팔로잉')} {profile.followingCount}
              </button>
            </div>
          </div>
        </div>
        {profile.isMe ? (
          <div className="profile-tools">
            <button className="secondary" onClick={() => a.nav('/settings')}>
              <SettingsIcon size={17} />
              {t('프로필 수정')}
            </button>
            <button className="primary" onClick={() => a.openEditor()}>
              <PenLine size={17} />
              {t('리뷰 쓰기')}
            </button>
          </div>
        ) : (
          <button
            className="secondary"
            onClick={() => {
              if (a.needAuth())
                void usersApi
                  .follow(profile.id, !profile.isFollowing)
                  .then(q.retry)
                  .catch((e) => a.notify(errorMessage(e)));
            }}
          >
            {t(profile.isFollowing ? '팔로잉' : '팔로우')}
          </button>
        )}
      </section>
      {follows && <ApiFollowDialog id={id!} kind={follows} close={() => setFollows(null)} />}
      {goal && (
        <section className="goal-panel">
          <Target size={27} />
          <div>
            <h3>{t('이번 달, 책과 함께한 시간')}</h3>
            <p>{t('작은 한 권이 모여 나의 한 달이 돼요.')}</p>
          </div>
          <div className="goal-progress">
            <p>
              <strong>{goal.readCount}</strong> / {goal.monthlyGoal}
              {t('권')}
              <span>
                {goal.monthlyGoal > 0
                  ? Math.min(100, Math.round((goal.readCount / goal.monthlyGoal) * 100))
                  : 0}
                %
              </span>
            </p>
            <Progress
              value={
                goal.monthlyGoal > 0 ? Math.min(100, (goal.readCount / goal.monthlyGoal) * 100) : 0
              }
            />
          </div>
          <button className="text-button" onClick={() => a.nav('/settings#goal')}>
            {t('목표 변경')}
            <ArrowRight size={14} />
          </button>
        </section>
      )}
      {report}
      <section className="home-section">
        <SectionHead
          eyebrow="READING NOTES"
          title={t(profile.isMe ? '나의 리뷰' : profile.nickname + ' 님의 리뷰')}
        />
        <div className="profile-shelf-grid">
          {reviews.content.map((r) => (
            <ReviewCard key={r.id} review={reviewView(r, a.profile.id)} />
          ))}
        </div>
        <Pages page={page} total={reviews.totalPages} onChange={setPage} />
      </section>
      {profile.isMe && (
        <section className="home-section">
          <SectionHead
            eyebrow="MY BOOKSHELF"
            title={t('나의 작은 서재')}
            onMore={() => a.nav('/library')}
          />
          <ApiLibrary embedded />
        </section>
      )}
      <section className="home-section">
        <SectionHead title={t('책 속에서 간직한 문장')} />
        {sentences.sentences.map((s) => (
          <div className="sentence-row" key={s.id}>
            <p>{s.content}</p>
            <small>{s.book?.title}</small>
            {profile.isMe && (
              <button
                className="text-button danger"
                onClick={() =>
                  a.confirm(
                    '문장을 삭제할까요?',
                    '삭제한 문장은 되돌릴 수 없어요.',
                    () =>
                      void usersApi
                        .removeSentence(s.id)
                        .then(q.retry)
                        .catch((e) => a.notify(errorMessage(e))),
                  )
                }
              >
                {t('삭제')}
              </button>
            )}
          </div>
        ))}
        {profile.isMe && (
          <button className="secondary" onClick={() => a.setQuoteOpen(true)}>
            {t('문장 기록')}
          </button>
        )}
      </section>
    </div>
  );
}
