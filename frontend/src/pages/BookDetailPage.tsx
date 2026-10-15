import { Cover, EmptyState, SectionHead, TabBar } from '@/components/shiori';
import { BookReviewPage, BOOK_REVIEW_PAGE_SIZE } from '@/components/shiori/BookReviewPage';
import { DemoBookReport } from '@/components/shiori/ReadingReport';
import { translateContent, useLanguage } from '@/i18n/LanguageProvider';
import { useApp, useCatalog } from '@/state/AppContext';
import { ArrowLeft, Bookmark, BookOpen, Check, PenLine, Quote } from 'lucide-react';
import { useState } from 'react';
export function BookDetail({ id }: { id: number }) {
  const { BOOKS } = useCatalog();

  const { t } = useLanguage();
  const a = useApp(),
    book = BOOKS.find((b) => b.id === id),
    [tab, setTab] = useState('소개'),
    [page, setPage] = useState(1);
  if (!book)
    return (
      <EmptyState
        title={t('\uCC45\uC744 \uCC3E\uC744 \uC218 \uC5C6\uC5B4\uC694')}
        action={
          <button className="primary" onClick={() => a.nav('/books')}>
            {t('\uCC45 \uD0D0\uC0C9')}
          </button>
        }
      />
    );
  const rs = a.reviews.filter((r) => r.bookId === id),
    quotes = a.sentences.filter((q) => q.bookId === id),
    mine = rs.find((r) => r.mine);
  return (
    <>
      <button className="back-link" onClick={() => a.nav('/books')}>
        <ArrowLeft size={16} />
        {t('\uCC45 \uD0D0\uC0C9')}
      </button>
      <section className="book-detail-top">
        <div className="detail-cover">
          <Cover book={book} />
        </div>
        <div className="book-detail-info">
          <p className="eyebrow">
            {translateContent(book.genre, t)} · {translateContent(book.mood, t)}
          </p>
          <h1>{translateContent(book.title, t)}</h1>
          <p className="book-author">
            {book.author}
            {t(' \uC9C0\uC74C')}
            <span> {translateContent(book.publisher, t)} · 2026</span>
          </p>
          <p className="book-description">{translateContent(book.description, t)}</p>
          <div className="book-detail-stats">
            <strong>
              {translateContent(book.rating === null ? '—' : book.rating.toFixed(1), t)}
              <small>{t('10\uC810 \uB9CC\uC810')}</small>
            </strong>
            <div>
              <b>{translateContent(book.reviews, t)}</b>
              <small>{t('\uB3C5\uC790\uC758 \uB9AC\uBDF0')}</small>
            </div>
            <div>
              <b>{translateContent(book.views.toLocaleString(), t)}</b>
              <small>{t('\uD568\uAED8 \uC0B4\uD3B4\uBCF8 \uCC45')}</small>
            </div>
          </div>
          <div className="detail-actions">
            <button
              className={'secondary ' + (a.shelves[id] === 'WISH' ? 'selected' : '')}
              disabled={a.auth && a.shelves[id] === 'READ'}
              onClick={() => a.setShelf(id, 'WISH')}
            >
              <Bookmark size={17} fill={a.shelves[id] === 'WISH' ? 'currentColor' : 'none'} />
              {translateContent(
                a.auth && a.shelves[id] === 'WISH' ? '읽고 싶은 책에 담김' : '읽고 싶은 책',
                t,
              )}
            </button>
            <button className="secondary" onClick={() => a.setShelf(id, 'READ')}>
              <Check size={17} />
              {translateContent(
                a.auth && a.shelves[id] === 'READ' ? '읽은 책' : '읽음으로 기록',
                t,
              )}
            </button>
            <button className="primary" onClick={() => a.openEditor(mine, book)}>
              <PenLine size={17} />
              {translateContent(mine && a.auth ? '내 리뷰 수정' : '리뷰 쓰기', t)}
            </button>
          </div>
        </div>
      </section>
      <section className="book-report">
        <SectionHead
          eyebrow="READING INSIGHTS"
          title={t('\uC774 \uCC45\uC744 \uC77D\uC740 \uB9C8\uC74C\uB4E4')}
        />
        <p className="section-note">
          {t(
            '\uC0D8\uD50C \uB3C5\uC790\uC758 \uB3C5\uC11C \uACBD\uD5A5\uC744 \uC0B4\uD3B4\uBCF4\uC138\uC694.',
          )}
        </p>
        <DemoBookReport />
      </section>
      <div className="sticky-tabs">
        <TabBar
          value={tab}
          onChange={(v) => {
            setTab(v);
            setPage(1);
          }}
          items={['소개', '리뷰', '문장'].map((v) => ({
            value: v,
            label:
              v + (v === '리뷰' ? ` (${rs.length})` : v === '문장' ? ` (${quotes.length})` : ''),
          }))}
        />
      </div>
      {translateContent(
        tab === '소개' ? (
          <section className="book-introduction">
            <div>
              <p className="eyebrow">ABOUT THIS BOOK</p>
              <h2>{t('\uCC45 \uC18C\uAC1C')}</h2>
              <p>{translateContent(book.description, t)}</p>
              <p>
                {t(
                  '\uB9E4\uC77C \uC9C0\uB098\uCE58\uB294 \uC775\uC219\uD55C \uD48D\uACBD\uC5D0\uC11C \uC0C8\uB85C\uC6B4 \uC758\uBBF8\uB97C \uBC1C\uACAC\uD558\uB294 \uC774\uC57C\uAE30. \uD55C \uC7A5\uC529 \uCC9C\uCC9C\uD788 \uC77D\uC73C\uBA70 \uB098\uC758 \uACBD\uD5D8\uACFC \uACB9\uCCD0\uBCF4\uC138\uC694. \uCC45 \uC18D\uC5D0\uC11C \uB9CC\uB09C \uB9C8\uC74C\uC740 \uB9C8\uC9C0\uB9C9 \uD398\uC774\uC9C0 \uC774\uD6C4\uC5D0\uB3C4 \uB2F9\uC2E0\uC758 \uC77C\uC0C1\uC5D0 \uC791\uC740 \uC628\uAE30\uB85C \uB0A8\uC2B5\uB2C8\uB2E4.',
                )}
              </p>
              <h2>{t('\uBAA9\uCC28')}</h2>
              <ol>
                <li>{t('\uCC98\uC74C \uB9CC\uB098\uB294 \uD48D\uACBD')}</li>
                <li>{t('\uB9C8\uC74C\uC774 \uBA38\uBB34\uB294 \uC790\uB9AC')}</li>
                <li>{t('\uC791\uC740 \uBC1C\uACAC\uC758 \uC2DC\uAC04')}</li>
                <li>{t('\uB2E4\uC2DC, \uB098\uC758 \uC18D\uB3C4\uB85C')}</li>
              </ol>
              <h2>{t('\uC800\uC790 \uC18C\uAC1C')}</h2>
              <h3>{book.author}</h3>
              <p>
                {t(
                  '\uC77C\uC0C1\uC758 \uC791\uACE0 \uC12C\uC138\uD55C \uC21C\uAC04\uC744 \uAE30\uB85D\uD558\uB294 \uC791\uAC00. \uC8FC\uBCC0\uC758 \uD48D\uACBD\uACFC \uC0AC\uB78C\uB4E4\uC5D0\uC11C \uBC1C\uACAC\uD55C \uC774\uC57C\uAE30\uB97C \uC870\uC6A9\uD558\uACE0 \uB2E4\uC815\uD55C \uBB38\uC7A5\uC73C\uB85C \uC804\uD569\uB2C8\uB2E4.',
                )}
              </p>
            </div>
            <aside>
              <BookOpen size={25} />
              <h3>{t('\uB3C4\uC11C \uC815\uBCF4')}</h3>
              <dl>
                <dt>{t('\uBD84\uB958')}</dt>
                <dd>{translateContent(book.genre, t)}</dd>
                <dt>{t('\uCD9C\uD310\uC0AC')}</dt>
                <dd>{translateContent(book.publisher, t)}</dd>
                <dt>{t('\uBC1C\uD589\uC77C')}</dt>
                <dd>2026.05.12</dd>
                <dt>{t('\uCABD\uC218')}</dt>
                <dd>{t('288\uCABD')}</dd>
                <dt>{t('\uAE30\uB85D')}</dt>
                <dd>{t('\uAC00\uC0C1 \uC0D8\uD50C \uB3C4\uC11C')}</dd>
              </dl>
            </aside>
          </section>
        ) : tab === '리뷰' ? (
          <section className="detail-section">
            <SectionHead title={t('\uC774 \uCC45\uC744 \uC77D\uC740 \uC774\uC57C\uAE30')} />
            {translateContent(
              rs.length ? (
                <>
                  <BookReviewPage
                    reviews={rs
                      .slice((page - 1) * BOOK_REVIEW_PAGE_SIZE, page * BOOK_REVIEW_PAGE_SIZE)
                      .map((r) => ({
                        id: r.id,
                        title: r.title,
                        book: { ...book, thumbnailUrl: r.image || book.thumbnailUrl },
                        author: r.author,
                        userId: r.userId,
                        rating: r.rating,
                        likes: r.likes,
                      }))}
                    page={page}
                    total={Math.ceil(rs.length / BOOK_REVIEW_PAGE_SIZE)}
                    hasNext={page < Math.ceil(rs.length / BOOK_REVIEW_PAGE_SIZE)}
                    onPrevious={() => setPage((value) => Math.max(1, value - 1))}
                    onNext={() => setPage((value) => value + 1)}
                  />
                </>
              ) : (
                <EmptyState
                  title={t('\uCCAB \uB9AC\uBDF0\uB97C \uB0A8\uACA8\uC8FC\uC138\uC694')}
                  action={
                    <button className="primary" onClick={() => a.openEditor(undefined, book)}>
                      {t('\uB9AC\uBDF0 \uC4F0\uAE30')}
                    </button>
                  }
                />
              ),
              t,
            )}
          </section>
        ) : (
          <section className="detail-section">
            <SectionHead title={t('\uC774 \uCC45\uC5D0\uC11C \uAC04\uC9C1\uD55C \uBB38\uC7A5')} />
            {translateContent(
              quotes.length ? (
                <div className="sentences-list">
                  {translateContent(
                    quotes.map((q) => (
                      <div className="sentence-row" key={q.id}>
                        <Quote size={20} />
                        <p>{translateContent(q.content, t)}</p>
                      </div>
                    )),
                    t,
                  )}
                </div>
              ) : (
                <EmptyState
                  title={t('\uC544\uC9C1 \uAE30\uB85D\uD55C \uBB38\uC7A5\uC774 \uC5C6\uC5B4\uC694')}
                  description={t(
                    '\uB9C8\uC74C\uC5D0 \uB0A8\uC740 \uBB38\uC7A5\uC744 \uAE30\uB85D\uD574\uBCF4\uC138\uC694.',
                  )}
                />
              ),
              t,
            )}
            <button
              className="secondary"
              onClick={() => {
                if (a.needAuth()) a.setQuoteOpen(true);
              }}
            >
              {t('\uBB38\uC7A5 \uAE30\uB85D\uD558\uAE30')}
            </button>
          </section>
        ),
        t,
      )}
    </>
  );
}
