import { BookCard, EmptyState, Heading, Pages, ReviewCard, TabBar } from '@/components/shiori';
import { translateContent, useLanguage } from '@/i18n/LanguageProvider';
import { useApp, useCatalog } from '@/state/AppContext';
import { ArrowRight, Check } from 'lucide-react';
import { useState } from 'react';
import { Auth } from './AuthPage';
export function Library({ embedded = false }: { embedded?: boolean }) {
  const { BOOKS } = useCatalog();

  const { t } = useLanguage();
  const a = useApp(),
    [tab, setTab] = useState('saved'),
    [page, setPage] = useState(1);
  if (!a.auth) return <Auth mode="login" />;
  const saved = a.reviews.filter((r) => a.saved.includes(r.id)),
    books = BOOKS.filter((b) => a.shelves[b.id] === (tab === 'wish' ? 'WISH' : 'READ')),
    count = tab === 'saved' ? saved.length : books.length,
    size = 4,
    total = Math.max(1, Math.ceil(count / size)),
    shown = Math.min(page, total);
  return (
    <div className={embedded ? undefined : 'discovery-page'}>
      {translateContent(
        !embedded && (
          <Heading
            eyebrow="MY BOOKSHELF"
            title={t('\uB098\uC758 \uC791\uC740 \uC11C\uC7AC')}
            description={t(
              '\uC800\uC7A5\uD55C \uAC10\uC0C1, \uAE30\uB2E4\uB9AC\uB294 \uCC45, \uD568\uAED8\uD55C \uC2DC\uAC04\uC744 \uD55C \uACF3\uC5D0.',
            )}
          />
        ),
        t,
      )}
      <TabBar
        value={tab}
        onChange={(v) => {
          setTab(v);
          setPage(1);
        }}
        items={[
          { value: 'saved', label: `저장한 리뷰 (${saved.length})` },
          {
            value: 'wish',
            label: `읽고 싶은 책 (${Object.values(a.shelves).filter((x) => x === 'WISH').length})`,
          },
          {
            value: 'read',
            label: `읽은 책 (${Object.values(a.shelves).filter((x) => x === 'READ').length})`,
          },
        ]}
      />
      {translateContent(
        count ? (
          <>
            <div className="profile-shelf-grid">
              {translateContent(
                tab === 'saved'
                  ? saved
                      .slice((shown - 1) * size, shown * size)
                      .map((r) => <ReviewCard key={r.id} review={r} compact />)
                  : books.slice((shown - 1) * size, shown * size).map((b) => (
                      <div className="shelf-book" key={b.id}>
                        <BookCard book={b} />
                        {translateContent(
                          tab === 'wish' && (
                            <div className="shelf-actions">
                              <button
                                className="text-button"
                                onClick={() => a.setShelf(b.id, 'READ')}
                              >
                                <Check size={14} />
                                {t('\uC77D\uC74C\uC73C\uB85C \uAE30\uB85D')}
                              </button>
                              <button
                                className="icon-button tiny"
                                aria-label={t(
                                  '\uC77D\uACE0 \uC2F6\uC740 \uCC45\uC5D0\uC11C \uC81C\uAC70',
                                )}
                                onClick={() => a.setShelf(b.id, 'WISH')}
                              >
                                <XIcon />
                              </button>
                            </div>
                          ),
                          t,
                        )}
                      </div>
                    )),
                t,
              )}
            </div>
            <Pages page={shown} total={total} onChange={setPage} />
          </>
        ) : (
          <EmptyState
            title={t(
              tab === 'saved'
                ? '저장한 리뷰가 없어요'
                : tab === 'wish'
                  ? '기다리는 책이 없어요'
                  : '독서의 첫 페이지를 펼쳐보세요',
            )}
            description={t(
              '\uD0D0\uC0C9\uC5D0\uC11C \uB9C8\uC74C\uC5D0 \uB4DC\uB294 \uCC45\uACFC \uB9AC\uBDF0\uB97C \uB2F4\uC544\uBCF4\uC138\uC694.',
            )}
            action={
              <button
                className="primary"
                onClick={() => a.nav(tab === 'saved' ? '/reviews' : '/books')}
              >
                {t('\uD0D0\uC0C9\uD558\uAE30')}
                <ArrowRight size={16} />
              </button>
            }
          />
        ),
        t,
      )}
    </div>
  );
}
function XIcon() {
  return <span aria-hidden="true">×</span>;
}
