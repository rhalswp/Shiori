import { invalidateReviewReports } from '@/api/reportCache';
import { bookView, reviewView, selectedIds } from '@/api/adapters';
import type * as C from '@/api/contracts';
import {
  API_MODE,
  clearSession,
  errorMessage,
  getAccessToken,
  getSessionVersion,
  restoreSession,
} from '@/api/http';
import { mergeCursorItems, validateReview } from '@/api/policies';
import { authApi, booksApi, metaApi, notificationsApi, reviewsApi, usersApi } from '@/api/services';
import type { Book } from '@/types/domain';
import { useCallback, useEffect, useRef, useState } from 'react';
import type { AppModel, Draft, Profile } from './AppContext';

export interface RemoteBindings {
  ready: boolean;
  authReady: boolean;
  error: string;
  retry: () => void;
  loadMoreNotices: () => Promise<void>;
  noticesHasNext: boolean;
  cacheReviews: (reviews: C.UserReviewSummaryResponse[]) => void;
  genres: C.GenreResponse[];
  emotions: C.EmotionResponse[];
  cacheBooks: (books: Book[]) => void;
  login: (email: string, password: string) => Promise<void>;
  signup: (input: C.SignupRequest) => Promise<void>;
  logout: () => Promise<void>;
  refreshProfile: () => Promise<void>;
  saveDraft: (draft: Draft) => Promise<number>;
  publish: (draft: Draft) => Promise<number>;
  loadDraft: (id: number) => Promise<void>;
  deleteDraft: (id: number) => Promise<void>;
  uploadImages: (files: File[]) => Promise<C.ImageUploadResponse>;
  readAll: () => Promise<void>;
  refreshNotices: () => Promise<void>;
  unreadCount: number;
  saveSentence: (content: string, bookId: number) => Promise<void>;
  updateProfile: (profile: Profile) => Promise<void>;
  settings: C.NotificationSettingsResponse | null;
  updateSettings: (input: C.UpdateNotificationSettingsRequest) => Promise<void>;
}
export function useRemoteBindings(a: AppModel): AppModel {
  const [ready, setReady] = useState(false),
    [authReady, setAuthReady] = useState(false),
    [error, setError] = useState(''),
    [attempt, setAttempt] = useState(0);
  const [books, setBooks] = useState<Book[]>([]),
    [genres, setGenres] = useState<C.GenreResponse[]>([]),
    [emotions, setEmotions] = useState<C.EmotionResponse[]>([]);
  const pending = useRef(new Set<string>()),
    noticePage = useRef(0);
  const currentApp = useRef(a);
  currentApp.current = a;
  const [noticesHasNext, setNoticesHasNext] = useState(false);
  const [unreadCount, setUnreadCount] = useState(0),
    [settings, setSettings] = useState<C.NotificationSettingsResponse | null>(null);
  const cacheBooks = useCallback(
    (items: Book[]) =>
      setBooks((current) =>
        mergeCursorItems(
          current,
          items.map((item) => {
            const old = current.find((b) => b.id === item.id);
            if (!old) return item;
            return {
              ...item,
              ...(item.metricsKnown === false
                ? {
                    rating: old.rating,
                    reviews: old.reviews,
                    views: old.views,
                    genre: old.genre,
                    mood: old.mood,
                    metricsKnown: old.metricsKnown,
                  }
                : {}),
              // Search/review summaries omit personal flags; omission is not false.
              isRead: item.isRead ?? old.isRead,
              isWished: item.isWished ?? old.isWished,
              thumbnailUrl: item.thumbnailUrl?.trim() || old.thumbnailUrl,
            };
          }),
        ),
      ),
    [],
  );
  const applyProfile = (p: C.MyProfileResponse) =>
    a.setProfile({
      id: p.id,
      email: p.email ?? '',
      name: p.nickname,
      bio: p.bio ?? '',
      image: p.profileImageUrl ?? '',
      goal: p.monthlyGoal,
      genres: p.genres.map((x) => x.name),
      emotions: p.emotions.map((x) => x.name),
    });
  const refreshProfile = async () => applyProfile(await usersApi.me());
  const refreshNotices = async () => {
    const version = getSessionVersion();
    const [list, count] = await Promise.all([notificationsApi.list(), notificationsApi.unread()]);
    if (version !== getSessionVersion()) return;
    noticePage.current = 0;
    setNoticesHasNext(list.hasNext);
    setUnreadCount(count.unreadCount);
    a.setNotifications(
      list.notifications.map((n) => ({
        id: n.id,
        type: n.type,
        name: n.actorNickname,
        message: n.message,
        target: n.targetId,
        targetType: n.targetType,
        read: n.read,
        time: n.createdAt,
      })),
    );
  };
  const syncAuth = async () => {
    const version = getSessionVersion();
    await refreshProfile();
    if (version !== getSessionVersion()) return;
    a.setAuth(true);
    void Promise.allSettled([
      refreshNotices(),
      notificationsApi.settings().then((value) => {
        if (version === getSessionVersion()) setSettings(value);
      }),
    ]);
  };
  useEffect(() => {
    if (!API_MODE) return;
    let active = true;
    const reset = () => {
      a.resetAccountState?.();
      setBooks([]);
      setSettings(null);
      noticePage.current = 0;
      setNoticesHasNext(false);
      setUnreadCount(0);
      pending.current.clear();
    };
    window.addEventListener('shiori:session-changed', reset);
    setReady(false);
    setAuthReady(false);
    setError('');
    (async () => {
      try {
        const metadata = Promise.all([metaApi.genres(), metaApi.emotions()]).then(([g, e]) => {
          if (!active) return;
          setGenres(g.genres);
          setEmotions(e.emotions);
        });
        const session = async () => {
          a.setReviews([]);
          a.setComments([]);
          a.setDrafts([]);
          a.setSentences([]);
          a.setNotifications([]);
          const version = getSessionVersion();
          try {
            if (await restoreSession()) {
              if (!active) return;
              await syncAuth();
            } else {
              if (!active) return;
              a.setAuth(false);
            }
          } catch (failure) {
            if (!active) return;
            if (!(failure instanceof DOMException && failure.name === 'AbortError')) {
              if (version === getSessionVersion()) clearSession();
              if (!getAccessToken()) {
                a.setAuth(false);
                a.notify('로그인 상태를 확인하지 못했어요. 다시 로그인해주세요.');
              }
            }
          }
          if (active) setAuthReady(true);
        };
        await Promise.all([metadata, session()]);
        if (active) setReady(true);
      } catch (failure) {
        if (active) setError(errorMessage(failure));
      }
    })();
    const expired = reset;
    window.addEventListener('shiori:session-expired', expired);
    return () => {
      active = false;
      window.removeEventListener('shiori:session-expired', expired);
      window.removeEventListener('shiori:session-changed', reset);
    };
    // The configuration and bootstrap attempt are stable; avoid refetching on every context update.
  }, [attempt]);
  if (!API_MODE) return a;
  const withError = (action: () => Promise<unknown>, key = '') => {
    const version = getSessionVersion();
    const pendingKey = key ? version + ':' + key : '';
    if (pendingKey && pending.current.has(pendingKey)) return;
    if (pendingKey) pending.current.add(pendingKey);
    void action()
      .catch((e) => {
        if (
          version === getSessionVersion() &&
          !(e instanceof DOMException && e.name === 'AbortError')
        )
          a.notify(errorMessage(e));
      })
      .finally(() => pending.current.delete(pendingKey));
  };
  const writeDraft = async (draft: Draft, status: C.ReviewStatus) => {
    const invalid = validateReview(draft, status);
    if (invalid) throw Error(invalid);
    const imageIds = draft.imageIds ?? [];
    if (draft.images.length !== imageIds.length)
      throw Error('이미지 업로드가 완료된 후 저장해주세요.');
    const result = await reviewsApi.save(
      {
        title: draft.title || null,
        content: draft.content || null,
        bookId: draft.bookId || null,
        rating: draft.rating || null,
        emotionIds: selectedIds(draft.emotions, emotions),
        hashtags: draft.tags,
        imageIds,
        thumbnailImageId: imageIds[draft.thumbnail] ?? null,
        status,
      },
      draft.editingId || draft.id || undefined,
    );
    if (status === 'PUBLISHED' || draft.editingId) {
      invalidateReviewReports(a.profile.id, draft.editingId ? undefined : draft.bookId || null);
    }
    if (currentApp.current.editor === draft) a.setDirty(false);
    return result.id;
  };
  const backend: RemoteBindings = {
    cacheReviews: (items) => {
      a.setReviews((rs) =>
        mergeCursorItems(
          rs,
          items.map((r) => ({
            ...reviewView(r, a.profile.id),
            likes: r.likeCount - (r.isLiked ? 1 : 0),
          })),
        ),
      );
      items.forEach((r) => {
        a.setRemoteFlag?.('liked', r.id, r.isLiked);
        a.setRemoteFlag?.('saved', r.id, r.isBookmarked);
      });
    },
    ready,
    authReady,
    error,
    noticesHasNext,
    loadMoreNotices: async () => {
      if (pending.current.has('notices')) return;
      pending.current.add('notices');
      try {
        const r = await notificationsApi.list({ page: noticePage.current + 1 });
        noticePage.current = r.page;
        setNoticesHasNext(r.hasNext);
        a.setNotifications((v) =>
          mergeCursorItems(
            v,
            r.notifications.map((n) => ({
              id: n.id,
              type: n.type,
              name: n.actorNickname,
              message: n.message,
              target: n.targetId,
              targetType: n.targetType,
              read: n.read,
              time: n.createdAt,
            })),
          ),
        );
      } finally {
        pending.current.delete('notices');
      }
    },
    retry: () => setAttempt((v) => v + 1),
    genres,
    emotions,
    cacheBooks,
    unreadCount,
    settings,
    login: async (email, password) => {
      await authApi.login({ email, password });
      await syncAuth();
    },
    signup: async (input) => {
      await authApi.signup(input);
      await syncAuth();
    },
    logout: async () => {
      await authApi.logout();
      a.setAuth(false);
      a.setNotifications([]);
      setUnreadCount(0);
      a.nav('/');
    },
    refreshProfile,
    refreshNotices,
    readAll: async () => {
      await notificationsApi.readAll();
      await refreshNotices();
    },
    uploadImages: reviewsApi.upload,
    saveDraft: async (draft) => {
      const id = await writeDraft(draft, 'DRAFT');
      a.setEditor((v) => (v === draft ? { ...v, id } : v));
      return id;
    },
    publish: async (draft) => {
      const id = await writeDraft(draft, 'PUBLISHED');
      if (currentApp.current.editor === draft && currentApp.current.route === '/write')
        a.completeEditor?.('/reviews/' + id);
      return id;
    },
    loadDraft: async (id) => {
      const editor = currentApp.current.editor;
      const route = currentApp.current.route;
      const detail = await reviewsApi.detail(id);
      if (currentApp.current.editor !== editor || currentApp.current.route !== route) return;
      if (detail.status !== 'DRAFT') throw Error('발행된 리뷰는 수정 화면에서 열어주세요.');
      const selected = [...detail.images].sort((x, y) => x.displayOrder - y.displayOrder);
      a.setEditor({
        id: detail.id,
        title: detail.title ?? '',
        content: detail.content ?? '',
        bookId: detail.book?.id ?? 0,
        rating: detail.rating ?? 0,
        emotions: detail.emotions.map((e) => e.name),
        tags: detail.hashtags.map((h) => h.name),
        images: selected.map((i) => i.imageUrl ?? ''),
        imageIds: selected.map((i) => i.id),
        thumbnail: Math.max(
          0,
          selected.findIndex((i) => i.isThumbnail),
        ),
      });
      if (detail.book) cacheBooks([bookView(detail.book)]);
      a.setDirty(false);
    },
    deleteDraft: async (id) => {
      await reviewsApi.remove(id);
      a.setDrafts((ds) => ds.filter((d) => d.id !== id));
    },
    saveSentence: async (content, bookId) => {
      await usersApi.addSentence({ content, bookId });

      if (a.profile.id) {
        const r = await usersApi.sentences(a.profile.id);

        a.setSentences(
          r.sentences.map((s) => ({
            id: s.id,
            content: s.content,
            bookId: s.book!.id,
          })),
        );
      }

      window.dispatchEvent(new Event('shiori:sentences-changed'));
    },
    updateProfile: async (profile) =>
      applyProfile(
        await usersApi.update({
          nickname: profile.name,
          bio: profile.bio,
          monthlyGoal: profile.goal,
          genreIds: selectedIds(profile.genres, genres),
          emotionIds: selectedIds(profile.emotions, emotions),
        }),
      ),
    updateSettings: async (input) => setSettings(await notificationsApi.updateSettings(input)),
  };
  return {
    ...a,
    catalog: { books, genres, emotions },
    backend,
    toggleLike: (id) => {
      if (a.needAuth())
        withError(async () => {
          const r = await reviewsApi.like(id, !a.liked.includes(id));
          a.setReviews((rs) =>
            rs.map((x) => (x.id === id ? { ...x, likes: r.likeCount - (r.isLiked ? 1 : 0) } : x)),
          );
          updateFlag('liked', id, r.isLiked);
        }, 'like' + id);
    },
    toggleSave: (id) => {
      if (a.needAuth())
        withError(async () => {
          const r = await reviewsApi.bookmark(id, !a.saved.includes(id));
          updateFlag('saved', id, r.isBookmarked);
        }, 'save' + id);
    },
    setShelf: (id, kind) => {
      if (a.needAuth())
        withError(async () => {
          if (kind === 'READ') {
            const state = await booksApi.read(id);
            applyShelfState(id, state);
          } else {
            const book = books.find((b) => b.id === id);
            const isRead = book?.isRead ?? a.shelves[id] === 'READ';
            if (isRead) {
              a.notify('이미 읽은 책이에요. 읽은 기록은 유지돼요.');
              return;
            }
            const isWished = !(book?.isWished ?? a.shelves[id] === 'WISH');
            // Wish endpoints return 204: update only after the command succeeds.
            await booksApi.wish(id, isWished);
            applyShelfState(id, { isRead, isWished });
          }
        }, 'shelf' + id);
    },
    toggleFollow: (id) => {
      if (a.needAuth())
        withError(async () => {
          const r = await usersApi.follow(id, !a.followed.includes(id));
          updateFlag('followed', id, r.isFollowing);
        }, 'follow' + id);
    },
    openEditor: (review, book) => {
      if (!a.needAuth()) return;
      if (!review) {
        a.openEditor(undefined, book);
        return;
      }
      withError(async () => {
        const editor = currentApp.current.editor;
        const route = currentApp.current.route;
        const d = await reviewsApi.detail(review.id);
        if (currentApp.current.editor !== editor || currentApp.current.route !== route) return;
        if (!d.book) throw Error('연결된 도서 정보를 찾을 수 없어요.');
        const imgs = [...d.images].sort((x, y) => x.displayOrder - y.displayOrder);
        a.setEditor({
          id: 0,
          editingId: d.id,
          title: d.title ?? '',
          content: d.content ?? '',
          bookId: d.book!.id,
          rating: d.rating ?? 0,
          emotions: d.emotions.map((e) => e.name),
          tags: d.hashtags.map((h) => h.name),
          images: imgs.map((i) => i.imageUrl ?? ''),
          imageIds: imgs.map((i) => i.id),
          thumbnail: Math.max(
            0,
            imgs.findIndex((i) => i.isThumbnail),
          ),
        });
        cacheBooks([bookView(d.book)]);
        a.setDirty(false);
        a.nav('/write');
      });
    },
  };
  function updateFlag(key: 'liked' | 'saved' | 'followed', id: number, selected: boolean) {
    // The demo controller exposes numeric flags through one state action for remote responses.
    a.setRemoteFlag?.(key, id, selected);
  }
  function updateShelf(id: number, kind: 'READ' | 'WISH' | null) {
    a.setRemoteShelf?.(id, kind);
  }
  function applyShelfState(id: number, state: { isRead: boolean; isWished: boolean }) {
    setBooks((current) => current.map((book) => (book.id === id ? { ...book, ...state } : book)));
    updateShelf(id, state.isRead ? 'READ' : state.isWished ? 'WISH' : null);
  }
}
