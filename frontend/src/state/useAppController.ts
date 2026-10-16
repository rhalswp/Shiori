import { API_MODE } from '@/api/http';
import { COMMENTS, NOTIFICATIONS, REVIEWS, SENTENCES, type Book, type Review } from '@/data';
import { useCallback, useEffect, useRef, useState } from 'react';
import type { AppModel } from './AppContext';
import { BLANK, type Draft, type Profile } from './AppContext';
import { useRemoteBindings } from './useRemoteBindings';
export function useAppController() {
  const [route, setRoute] = useState('/'),
    [auth, setAuth] = useState(false),
    [profile, setProfile] = useState<Profile>({
      name: 'Shiori_001',
      bio: '한 장씩, 나의 속도로. 책 사이에 마음을 꽂는 사람.',
      image: '',
      goal: 10,
      genres: ['소설', '에세이'],
      emotions: ['감동적임', '신선함'],
    }),
    [reviews, setReviews] = useState(REVIEWS),
    [comments, setComments] = useState(COMMENTS),
    [liked, setLiked] = useState<number[]>([]),
    [saved, setSaved] = useState<number[]>(API_MODE ? [] : [8, 10, 12, 14, 15]),
    [shelves, setShelves] = useState<Record<number, 'READ' | 'WISH'>>(
      API_MODE
        ? {}
        : {
            1: 'READ',
            2: 'READ',
            3: 'READ',
            4: 'READ',
            5: 'READ',
            6: 'READ',
            7: 'WISH',
            8: 'WISH',
            9: 'WISH',
          },
    ),
    [followed, setFollowed] = useState<number[]>([]),
    [notifications, setNotifications] = useState<AppModel['notifications']>(
      API_MODE ? [] : NOTIFICATIONS,
    ),
    [sentences, setSentences] = useState(SENTENCES),
    [drafts, setDrafts] = useState<Draft[]>([
      {
        ...BLANK,
        id: 1,
        title: '오늘의 작은 발견',
        bookId: 8,
        content: '다시 시작하는 마음을 적어두고 싶다.',
      },
    ]),
    [editor, setEditor] = useState<Draft>(BLANK),
    [dirty, setDirty] = useState(false),
    [quoteOpen, setQuoteOpen] = useState(false),
    [returnTo, setReturnTo] = useState('/'),
    [toast, setToast] = useState(''),
    [question, setQuestion] = useState<{
      title: string;
      description: string;
      action: () => void;
    } | null>(null);
  const routeRef = useRef(route),
    dirtyRef = useRef(dirty);
  routeRef.current = route;
  dirtyRef.current = dirty;
  const notify = (s: string) => setToast(s);
  const resetAccountState = useCallback(() => {
    dirtyRef.current = false;
    setAuth(false);
    setProfile({ name: '', bio: '', image: '', goal: 0, genres: [], emotions: [] });
    setReviews([]);
    setComments([]);
    setLiked([]);
    setSaved([]);
    setShelves({});
    setFollowed([]);
    setNotifications([]);
    setSentences([]);
    setDrafts([]);
    setEditor({ ...BLANK });
    setDirty(false);
    setQuoteOpen(false);
    setReturnTo('/');
    setQuestion(null);
    setToast('');
  }, []);
  const confirm = (title: string, description: string, action: () => void) =>
    setQuestion({ title, description, action });
  const go = (to: string) => {
    dirtyRef.current = false;
    setDirty(false);
    setRoute(to);
    window.location.hash = to;
    window.scrollTo({ top: 0, behavior: 'instant' });
  };
  const nav = (to: string) => {
    if (to === route) return;
    if (dirtyRef.current)
      confirm(
        '작성 중인 글을 나갈까요?',
        '임시저장하지 않은 내용은 새 글을 작성할 때 사라집니다.',
        () => go(to),
      );
    else go(to);
  };
  const needAuth = () => {
    if (auth) return true;
    setReturnTo(route);
    nav('/login');
    return false;
  };
  const toggle = (set: React.Dispatch<React.SetStateAction<number[]>>, id: number) => {
    if (needAuth()) set((v) => (v.includes(id) ? v.filter((x) => x !== id) : [...v, id]));
  };
  const setShelf = (id: number, kind: 'READ' | 'WISH') => {
    if (!needAuth()) return;
    if (shelves[id] === 'READ' && kind === 'WISH') {
      notify('이미 읽은 책이에요. 읽은 기록은 유지돼요.');
      return;
    }
    setShelves((s) => {
      const next = { ...s };
      if (s[id] === kind && kind === 'WISH') delete next[id];
      else next[id] = kind;
      return next;
    });
    notify(kind === 'READ' ? '읽은 책에 추가했어요.' : '읽고 싶은 책을 변경했어요.');
  };
  const openEditor = (review?: Review, book?: Book) => {
    if (!needAuth()) return;
    setEditor(
      review
        ? {
            id: 0,
            title: review.title,
            content: review.content,
            bookId: review.bookId,
            rating: review.rating ?? 0,
            emotions: review.emotions,
            tags: review.tags,
            images: review.images || [review.image],
            thumbnail: 0,
            editingId: review.id,
          }
        : { ...BLANK, bookId: book?.id || 0 },
    );
    setDirty(false);
    go('/write');
  };
  useEffect(() => {
    const initial = window.location.hash.slice(1);
    if (initial.startsWith('/')) setRoute(initial);
    const onHash = () => {
      const target = window.location.hash.slice(1) || '/';
      if (target === routeRef.current) return;
      if (dirtyRef.current) {
        window.history.replaceState(null, '', '#' + routeRef.current);
        confirm(
          '작성 중인 글을 나갈까요?',
          '저장하지 않은 내용이 있어요. 임시저장을 권장해요.',
          () => go(target),
        );
      } else {
        setRoute(target);
        window.scrollTo(0, 0);
      }
    };
    const unload = (e: BeforeUnloadEvent) => {
      if (dirtyRef.current) {
        e.preventDefault();
        e.returnValue = '';
      }
    };
    window.addEventListener('hashchange', onHash);
    window.addEventListener('beforeunload', unload);
    return () => {
      window.removeEventListener('hashchange', onHash);
      window.removeEventListener('beforeunload', unload);
    };
  }, []);
  useEffect(() => {
    if (!toast) return;
    const t = setTimeout(() => setToast(''), 3300);
    return () => clearTimeout(t);
  }, [toast]);
  const a = {
    resetAccountState,
    completeEditor: go,
    setRemoteFlag: (key: 'liked' | 'saved' | 'followed', id: number, selected: boolean) => {
      const setter = key === 'liked' ? setLiked : key === 'saved' ? setSaved : setFollowed;
      setter((v) => (selected ? [...v.filter((x) => x !== id), id] : v.filter((x) => x !== id)));
    },
    setRemoteShelf: (id: number, kind: 'READ' | 'WISH' | null) =>
      setShelves((s) => {
        const n = { ...s };
        if (kind) n[id] = kind;
        else delete n[id];
        return n;
      }),
    route,
    nav,
    auth,
    setAuth,
    needAuth,
    profile,
    setProfile,
    reviews,
    setReviews,
    comments,
    setComments,
    liked,
    saved,
    toggleLike: (id: number) => toggle(setLiked, id),
    toggleSave: (id: number) => toggle(setSaved, id),
    shelves,
    setShelf,
    followed,
    toggleFollow: (id: number) => toggle(setFollowed, id),
    notifications,
    setNotifications,
    sentences,
    setSentences,
    drafts,
    setDrafts,
    editor,
    setEditor,
    dirty,
    setDirty,
    openEditor,
    quoteOpen,
    setQuoteOpen,
    confirm,
    notify,
    returnTo,
    setReturnTo,
  };

  const remote = useRemoteBindings(a);
  return { a: remote, toast, question, setQuestion };
}
