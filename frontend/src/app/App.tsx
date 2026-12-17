import { useNotificationNavigation } from './useNotificationNavigation';
import { formatRelativeTime } from '@/api/adapters';
import type { SearchSuggestResponse } from '@/api/contracts';
import { errorMessage, getSessionVersion } from '@/api/http';
import { decodeRouteSegment } from '@/lib/routes';
import { searchApi } from '@/api/services';
import { Avatar, QuoteModal } from '@/components/shiori';
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
} from '@/components/ui/alert-dialog';
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu';
import { Popover, PopoverContent, PopoverTrigger } from '@/components/ui/popover';
import { BOOKS as MOCK_BOOKS } from '@/data';
import { translateContent, useLanguage } from '@/i18n/LanguageProvider';
import { Home } from '@/pages/HomePage';
import { AppContext } from '@/state/AppContext';
import { useAppController } from '@/state/useAppController';
import {
  Bell,
  CheckCheck,
  ChevronRight,
  LogOut,
  Menu,
  Search,
  X,
  LoaderCircle,
} from 'lucide-react';
import { Suspense, lazy, useEffect, useState } from 'react';
const Discovery = lazy(() =>
  import('@/pages/DiscoveryPage').then((m) => ({ default: m.Discovery })),
);
const BookDetail = lazy(() =>
  import('@/pages/BookDetailPage').then((m) => ({ default: m.BookDetail })),
);
const ReviewDetail = lazy(() =>
  import('@/pages/ReviewDetailPage').then((m) => ({ default: m.ReviewDetail })),
);
const MyPage = lazy(() => import('@/pages/MyPage').then((m) => ({ default: m.MyPage })));
const Library = lazy(() => import('@/pages/LibraryPage').then((m) => ({ default: m.Library })));
const Settings = lazy(() => import('@/pages/SettingsPage').then((m) => ({ default: m.Settings })));
const Auth = lazy(() => import('@/pages/AuthPage').then((m) => ({ default: m.Auth })));
const Editor = lazy(() => import('@/pages/ReviewEditorPage').then((m) => ({ default: m.Editor })));
const ApiScreen = lazy(() => import('@/pages/api/ApiScreen'));
export default function App() {
  const { t, language, setLanguage } = useLanguage();
  const { a, toast, question, setQuestion } = useAppController();
  const [notificationsOpen, setNotificationsOpen] = useState(false);
  const notificationNavigation = useNotificationNavigation({
    route: a.route,
    nav: a.nav,
    notify: a.notify,
    close: () => setNotificationsOpen(false),
  });
  const BOOKS = a.catalog?.books ?? MOCK_BOOKS;
  const {
    route,
    nav,
    auth,
    setAuth,
    profile,
    reviews,
    notifications,
    setNotifications,
    notify,
    setReturnTo,
  } = a;
  const [profileMenuAnchor, setProfileMenuAnchor] = useState<HTMLDivElement | null>(null);
  const [query, setQuery] = useState(''),
    [debounced, setDebounced] = useState(''),
    [suggest, setSuggest] = useState(false),
    [mobile, setMobile] = useState(false),
    [hidden, setHidden] = useState(false);
  useEffect(() => {
    setMobile(false);
    setSuggest(false);
  }, [route]);
  useEffect(() => {
    const timer = setTimeout(() => setDebounced(query.trim()), 300);
    return () => clearTimeout(timer);
  }, [query]);
  useEffect(() => {
    let last = window.scrollY,
      scheduled = false;
    const onScroll = () => {
      if (scheduled) return;
      scheduled = true;
      requestAnimationFrame(() => {
        const y = window.scrollY;
        setHidden(y > 160 && y > last + 2 && !mobile);
        last = y;
        scheduled = false;
      });
    };
    window.addEventListener('scroll', onScroll, { passive: true });
    return () => window.removeEventListener('scroll', onScroll);
  }, [mobile]);
  const path = route.split(/[?#]/)[0],
    parts = path.split('/').filter(Boolean),
    id = Number(parts[1]);
  const accountKey = a.backend ? getSessionVersion() : auth ? (profile.id ?? 'demo') : 'guest';
  const search = () => {
    if (!query.trim()) return;
    if (query.trim() === '#') {
      notify('# 뒤에 검색할 단어를 입력해주세요.');
      return;
    }
    nav(
      query.trim().startsWith('#')
        ? '/hashtags/' + encodeURIComponent(query.trim().slice(1))
        : '/search/' + encodeURIComponent(query.trim()),
    );
    setSuggest(false);
  };
  const users = Array.from(
    new Map(reviews.map((r) => [r.userId, { id: r.userId, name: r.author }])).values(),
  );
  const [remoteSuggestions, setRemoteSuggestions] = useState<SearchSuggestResponse | null>(null),
    [suggestError, setSuggestError] = useState('');
  useEffect(() => {
    if (!a.backend || !debounced || debounced.startsWith('#')) {
      setRemoteSuggestions(null);
      return;
    }
    const control = new AbortController();
    setRemoteSuggestions(null);
    setSuggestError('');
    searchApi
      .suggest(debounced, control.signal)
      .then((r) => {
        if (!control.signal.aborted) setRemoteSuggestions(r);
      })
      .catch((e) => {
        if (!control.signal.aborted) setSuggestError(errorMessage(e));
      });
    return () => control.abort();
  }, [debounced, !!a.backend]);
  const suggestions = a.backend
    ? [
        {
          label: '도서',
          items:
            remoteSuggestions?.books.map((b) => ({
              label: b.title,
              sub: b.author,
              to: '/books/' + b.id,
            })) ?? [],
        },
        {
          label: '리뷰',
          items:
            remoteSuggestions?.reviews.map((r) => ({
              label: r.title,
              sub: r.authorNickname,
              to: '/reviews/' + r.id,
            })) ?? [],
        },
        {
          label: '사용자',
          items:
            remoteSuggestions?.users.map((u) => ({
              label: u.nickname,
              sub: '독서 기록 보기',
              to: '/users/' + u.id,
            })) ?? [],
        },
      ]
    : [
        {
          label: '도서',
          items: BOOKS.filter((b) => (b.title + t(b.title) + b.author).includes(debounced))
            .slice(0, 5)
            .map((b) => ({ label: b.title, sub: b.author, to: '/books/' + b.id })),
        },
        {
          label: '리뷰',
          items: reviews
            .filter((r) => (r.title + t(r.title) + r.content + t(r.summary)).includes(debounced))
            .slice(0, 5)
            .map((r) => ({ label: r.title, sub: r.author, to: '/reviews/' + r.id })),
        },
        {
          label: '사용자',
          items: users
            .filter((u) => u.name.includes(debounced))
            .slice(0, 5)
            .map((u) => ({ label: u.name, sub: '독서 기록 보기', to: '/users/' + u.id })),
        },
      ];
  return (
    <AppContext.Provider value={a}>
      <a
        className="skip-link"
        href="#main"
        onClick={(event) => {
          event.preventDefault();
          document.getElementById('main')?.focus();
        }}
      >
        {t('\uBCF8\uBB38\uC73C\uB85C \uC774\uB3D9')}
      </a>
      <header className={'site-header ' + (hidden ? 'is-hidden' : '')}>
        <div className="header-inner">
          <button className="brand" onClick={() => nav('/')} aria-label={t('Shiori \uD648')}>
            <span className="brand-icon">S</span>Shiori
          </button>
          <nav
            className={'primary-nav ' + (mobile ? 'mobile-open' : '')}
            aria-label={t('\uC8FC\uC694 \uBA54\uB274')}
          >
            {translateContent(
              [
                ['/reviews', '리뷰 탐색'],
                ['/books', '책 탐색'],
                ['/hashtags', '해시태그'],
              ].map(([to, label]) => (
                <button
                  className={path.startsWith(to) ? 'selected' : ''}
                  key={to}
                  onClick={() => nav(to)}
                >
                  {translateContent(label, t)}
                </button>
              )),
              t,
            )}
          </nav>
          <div className="header-search">
            <form
              onSubmit={(e) => {
                e.preventDefault();
                search();
              }}
            >
              <Search size={17} />
              <input
                aria-label={t('\uCC45, \uB9AC\uBDF0, \uC0AC\uC6A9\uC790 \uAC80\uC0C9')}
                placeholder={t(
                  '\uCC45, \uB9AC\uBDF0, \uC0AC\uC6A9\uC790\uB97C \uAC80\uC0C9\uD574\uBCF4\uC138\uC694',
                )}
                value={query}
                onChange={(e) => {
                  setQuery(e.target.value);
                  setSuggest(true);
                }}
                onFocus={() => setSuggest(true)}
                onBlur={() => setTimeout(() => setSuggest(false), 180)}
              />
              {translateContent(
                query && (
                  <button
                    type="button"
                    aria-label={t('\uAC80\uC0C9\uC5B4 \uC9C0\uC6B0\uAE30')}
                    onClick={() => setQuery('')}
                  >
                    <X size={15} />
                  </button>
                ),
                t,
              )}
            </form>
            {translateContent(
              suggest && debounced && (
                <div className="search-suggestions">
                  {translateContent(
                    debounced.startsWith('#') ? (
                      <button onMouseDown={(e) => e.preventDefault()} onClick={search}>
                        {translateContent(
                          debounced === '#'
                            ? '# 뒤에 단어를 입력해주세요'
                            : debounced + ' 해시태그 탐색',
                          t,
                        )}
                        <ChevronRight size={16} />
                      </button>
                    ) : (
                      <>
                        {translateContent(
                          suggestions.map(
                            (g) =>
                              g.items.length > 0 && (
                                <section key={g.label}>
                                  <p>{translateContent(g.label, t)}</p>
                                  {translateContent(
                                    g.items.map((item) => (
                                      <button
                                        key={item.to}
                                        onMouseDown={(e) => e.preventDefault()}
                                        onClick={() => nav(item.to)}
                                      >
                                        <span>
                                          {translateContent(item.label, t)}
                                          <small>{translateContent(item.sub, t)}</small>
                                        </span>
                                        <ChevronRight size={15} />
                                      </button>
                                    )),
                                    t,
                                  )}
                                </section>
                              ),
                          ),
                          t,
                        )}
                        {translateContent(
                          suggestions.every((g) => !g.items.length) && (
                            <p className="muted">
                              {t(
                                suggestError ||
                                  (a.backend && !remoteSuggestions
                                    ? '화면을 불러오는 중이에요.'
                                    : '일치하는 결과가 없어요.'),
                              )}
                            </p>
                          ),
                          t,
                        )}
                        <button
                          className="search-all"
                          onMouseDown={(e) => e.preventDefault()}
                          onClick={search}
                        >
                          {t('\uAC80\uC0C9 \uACB0\uACFC \uC804\uCCB4 \uBCF4\uAE30')}
                          <ChevronRight size={16} />
                        </button>
                      </>
                    ),
                    t,
                  )}
                </div>
              ),
              t,
            )}
          </div>
          <div className="header-actions">
            <div
              className="language-switch"
              role="group"
              aria-label={language === 'ja' ? '表示言語' : '표시 언어'}
            >
              <button
                type="button"
                lang="ko"
                aria-label="한국어"
                aria-pressed={language === 'ko'}
                onClick={() => setLanguage('ko')}
              >
                KR
              </button>
              <span aria-hidden="true">/</span>
              <button
                type="button"
                lang="ja"
                aria-label="日本語"
                aria-pressed={language === 'ja'}
                onClick={() => setLanguage('ja')}
              >
                JP
              </button>
            </div>
            <Popover open={notificationsOpen} onOpenChange={setNotificationsOpen}>
              <PopoverTrigger
                className="icon-button notification-button"
                aria-label={t('\uC54C\uB9BC')}
              >
                <Bell size={21} />
                {translateContent(
                  auth &&
                    (a.backend
                      ? a.backend.unreadCount > 0
                      : notifications.some((n) => !n.read)) && (
                      <span className="notification-dot" />
                    ),
                  t,
                )}
              </PopoverTrigger>
              <PopoverContent className="notifications" align="end">
                <div className="panel-title">
                  <h3>{t('\uC54C\uB9BC')}</h3>
                  {translateContent(
                    auth && (
                      <button
                        className="text-button"
                        onClick={() =>
                          a.backend
                            ? void a.backend.readAll().catch((e) => notify(errorMessage(e)))
                            : setNotifications((ns) => ns.map((n) => ({ ...n, read: true })))
                        }
                      >
                        <CheckCheck size={15} />
                        {t('\uBAA8\uB450 \uC77D\uC74C')}
                      </button>
                    ),
                    t,
                  )}
                </div>
                {translateContent(
                  auth ? (
                    notifications.map((n) => (
                      <button
                        className={'notification-row ' + (!n.read ? 'unread' : '')}
                        key={n.id}
                        disabled={notificationNavigation.openingId === n.id}
                        aria-busy={notificationNavigation.openingId === n.id || undefined}
                        onClick={() => {
                          if (!a.backend)
                            setNotifications((ns) =>
                              ns.map((x) => (x.id === n.id ? { ...x, read: true } : x)),
                            );
                          if (a.backend) void notificationNavigation.open(n);
                          else {
                            setNotificationsOpen(false);
                            nav(
                              n.type === 'FOLLOW' ? '/users/' + n.target : '/reviews/' + n.target,
                            );
                          }
                        }}
                      >
                        <Avatar name={n.name} />
                        <span>
                          <b>{n.name}</b> {translateContent(n.message, t)}
                          {notificationNavigation.openingId === n.id && (
                            <LoaderCircle
                              className="notification-link-spinner"
                              size={14}
                              aria-hidden="true"
                            />
                          )}
                          <small>
                            {a.backend
                              ? formatRelativeTime(n.time, language)
                              : translateContent(n.time, t)}
                          </small>
                        </span>
                        {translateContent(!n.read && <i />, t)}
                      </button>
                    ))
                  ) : (
                    <div className="popover-empty">
                      <p>
                        {t(
                          '\uB0B4 \uAE30\uB85D\uC5D0 \uB3C4\uCC29\uD55C \uC18C\uC2DD\uC744 \uB9CC\uB098\uBCF4\uC138\uC694.',
                        )}
                      </p>
                      <button
                        className="primary"
                        onClick={() => {
                          setReturnTo(route);
                          nav('/login');
                        }}
                      >
                        {t('\uB85C\uADF8\uC778')}
                      </button>
                    </div>
                  ),
                  t,
                )}
                {a.backend && auth && a.backend.noticesHasNext && (
                  <button
                    className="secondary"
                    onClick={() =>
                      void a.backend!.loadMoreNotices().catch((e) => notify(errorMessage(e)))
                    }
                  >
                    {t('더 보기')}
                  </button>
                )}
                {auth && !notifications.length && (
                  <p className="popover-empty">{t('아직 알림이 없어요')}</p>
                )}
              </PopoverContent>
            </Popover>
            {translateContent(
              auth ? (
                <div className="profile-menu-anchor" ref={setProfileMenuAnchor}>
                  <DropdownMenu modal={false}>
                    <DropdownMenuTrigger
                      className="profile-trigger"
                      aria-label={t('\uACC4\uC815 \uBA54\uB274')}
                    >
                      <Avatar name={profile.name} image={profile.image} />
                    </DropdownMenuTrigger>
                    <DropdownMenuContent
                      align="end"
                      side="bottom"
                      portalContainer={profileMenuAnchor ?? undefined}
                      className="profile-menu-content"
                    >
                      <DropdownMenuItem onClick={() => nav('/mypage')}>
                        {t('\uB9C8\uC774\uD398\uC774\uC9C0')}
                      </DropdownMenuItem>
                      <DropdownMenuItem onClick={() => nav('/library')}>
                        {t('\uB0B4 \uC11C\uC7AC')}
                      </DropdownMenuItem>
                      <DropdownMenuItem onClick={() => nav('/settings')}>
                        {t('\uC124\uC815')}
                      </DropdownMenuItem>
                      <DropdownMenuItem
                        onClick={() => {
                          if (a.backend) {
                            void a.backend.logout().catch((e) => notify(errorMessage(e)));
                            return;
                          }
                          setAuth(false);
                          nav('/');
                          notify('샘플 계정에서 로그아웃했어요.');
                        }}
                      >
                        <LogOut />
                        {t('\uB85C\uADF8\uC544\uC6C3')}
                      </DropdownMenuItem>
                    </DropdownMenuContent>
                  </DropdownMenu>
                </div>
              ) : (
                <button
                  className="login-button"
                  onClick={() => {
                    setReturnTo(route);
                    nav('/login');
                  }}
                >
                  {t('\uB85C\uADF8\uC778')}
                </button>
              ),
              t,
            )}
            <button
              className="icon-button mobile-menu"
              aria-label={t('\uBA54\uB274')}
              onClick={() => setMobile(!mobile)}
            >
              {translateContent(mobile ? <X /> : <Menu />, t)}
            </button>
          </div>
        </div>
      </header>
      <main
        id="main"
        tabIndex={-1}
        className={'main-container ' + (path === '/write' ? 'editor-container' : '')}
      >
        <Suspense
          fallback={
            <div className="route-loading" role="status">
              {t('화면을 불러오는 중이에요.')}
            </div>
          }
        >
          {translateContent(
            a.backend ? (
              <ApiScreen key={parts.length ? route + ':' + accountKey : route} />
            ) : parts.length === 0 ? (
              <Home />
            ) : parts[0] === 'books' && id ? (
              <BookDetail id={id} />
            ) : parts[0] === 'reviews' && id ? (
              <ReviewDetail id={id} />
            ) : ['books', 'reviews', 'hashtags', 'search'].includes(parts[0]) ? (
              <Discovery
                key={route}
                kind={parts[0]}
                term={decodeRouteSegment(parts[1])}
                params={new URLSearchParams(route.split('?')[1] || '')}
              />
            ) : parts[0] === 'write' ? (
              auth ? (
                <Editor />
              ) : (
                <Auth mode="login" />
              )
            ) : parts[0] === 'mypage' || parts[0] === 'users' ? (
              <MyPage userId={parts[0] === 'mypage' ? 1 : id || 1} />
            ) : parts[0] === 'library' ? (
              <Library />
            ) : parts[0] === 'settings' ? (
              <Settings />
            ) : parts[0] === 'signup' ? (
              <Auth mode="signup" />
            ) : (
              <Auth mode="login" />
            ),
            t,
          )}
        </Suspense>
      </main>
      <footer className="site-footer">
        <div>
          <button className="brand" onClick={() => nav('/')}>
            <span className="brand-icon">S</span>Shiori
          </button>
          <p>{t('\uCC45 \uC0AC\uC774\uC5D0 \uB9C8\uC74C\uC744 \uAF42\uB2E4.')}</p>
        </div>
        <div>
          <p>
            {t(
              '\uD55C \uAD8C\uC758 \uCC45\uC774, \uB610 \uB2E4\uB978 \uC774\uC57C\uAE30\uAC00 \uB418\uB3C4\uB85D.',
            )}
          </p>
          <small>
            {t(
              a.backend
                ? '© 2026 Shiori'
                : '\u00A9 2026 Shiori \u00B7 \uBAA8\uB4E0 \uB3C4\uC11C\uC640 \uCF58\uD150\uCE20\uB294 \uAC00\uC0C1 \uC0D8\uD50C\uC785\uB2C8\uB2E4.',
            )}
          </small>
        </div>
      </footer>
      <QuoteModal key={accountKey} />
      <AlertDialog open={!!question} onOpenChange={(open) => !open && setQuestion(null)}>
        <AlertDialogContent className="shiori-dialog">
          <AlertDialogHeader>
            <AlertDialogTitle>{translateContent(question?.title, t)}</AlertDialogTitle>
            <AlertDialogDescription>
              {translateContent(question?.description, t)}
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel>{t('\uCDE8\uC18C')}</AlertDialogCancel>
            <AlertDialogAction
              onClick={() => {
                const action = question?.action;
                setQuestion(null);
                action?.();
              }}
            >
              {t('\uD655\uC778')}
            </AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
      {translateContent(
        toast && (
          <div role="status" className="toast">
            <CheckCheck size={18} />
            {translateContent(toast, t)}
          </div>
        ),
        t,
      )}
    </AppContext.Provider>
  );
}
