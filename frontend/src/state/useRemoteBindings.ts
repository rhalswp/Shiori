import { bookDetailView,reviewView,selectedIds } from '@/api/adapters';
import type * as C from '@/api/contracts';
import { API_MODE,errorMessage,restoreSession } from '@/api/http';
import { mergeCursorItems,validateReview } from '@/api/policies';
import { authApi,booksApi,metaApi,notificationsApi,reviewsApi,usersApi } from '@/api/services';
import type { Book } from '@/types/domain';
import { useCallback,useEffect,useRef,useState } from 'react';
import type { AppModel,Draft,Profile } from './AppContext';

export interface RemoteBindings {
  ready: boolean;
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
    [error, setError] = useState(''),
    [attempt, setAttempt] = useState(0);
  const [books, setBooks] = useState<Book[]>([]),
    [genres, setGenres] = useState<C.GenreResponse[]>([]),
    [emotions, setEmotions] = useState<C.EmotionResponse[]>([]);
  const pending = useRef(new Set<string>()),
    noticePage = useRef(0);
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
            return old && item.metricsKnown === false
              ? {
                  ...item,
                  rating: old.rating,
                  reviews: old.reviews,
                  views: old.views,
                  genre: old.genre,
                  mood: old.mood,
                  metricsKnown: old.metricsKnown,
                  isRead: old.isRead,
                  isWished: old.isWished,
                }
              : item;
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
    const [list, count] = await Promise.all([notificationsApi.list(), notificationsApi.unread()]);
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
    await refreshProfile();
    a.setAuth(true);
    await Promise.allSettled([refreshNotices(), notificationsApi.settings().then(setSettings)]);
  };
  useEffect(() => {
    if (!API_MODE) return;
    let active = true;
    setReady(false);
    setError('');
    (async () => {
      try {
        const [g, e] = await Promise.all([metaApi.genres(), metaApi.emotions()]);
        if (!active) return;
        setGenres(g.genres);
        setEmotions(e.emotions);
        a.setReviews([]);
        a.setComments([]);
        a.setDrafts([]);
        a.setSentences([]);
        a.setNotifications([]);
        if (await restoreSession()) {
          await syncAuth();
        } else {
          a.setAuth(false);
        }
        if (active) setReady(true);
      } catch (failure) {
        if (active) setError(errorMessage(failure));
      }
    })();
    const expired = () => {
      a.setAuth(false);
      a.setNotifications([]);
      setUnreadCount(0);
    };
    window.addEventListener('shiori:session-expired', expired);
    return () => {
      active = false;
      window.removeEventListener('shiori:session-expired', expired);
    };
    // The configuration and bootstrap attempt are stable; avoid refetching on every context update.
  }, [attempt]);
  if (!API_MODE) return a;
  const withError = (action: () => Promise<unknown>, key = '') => {
    if (key && pending.current.has(key)) return;
    if (key) pending.current.add(key);
    void action()
      .catch((e) => a.notify(errorMessage(e)))
      .finally(() => pending.current.delete(key));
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
    a.setDirty(false);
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
      a.setEditor((v) => ({ ...v, id }));
      return id;
    },
    publish: async (draft) => {
      const id = await writeDraft(draft, 'PUBLISHED');
      a.completeEditor?.('/reviews/' + id);
      return id;
    },
    loadDraft: async (id) => {
      const detail = await reviewsApi.detail(id);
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
      if (detail.book) cacheBooks([bookDetailView(await booksApi.detail(detail.book.id))]);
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

      window.dispatchEvent(
          new Event('shiori:sentences-changed'),
      );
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
          if (kind === 'READ') await booksApi.read(id);
          else await booksApi.wish(id, a.shelves[id] !== 'WISH');
          const book = await booksApi.detail(id);
          cacheBooks([bookDetailView(book)]);
          updateShelf(id, book.isRead ? 'READ' : book.isWished ? 'WISH' : null);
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
        const d = await reviewsApi.detail(review.id);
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
        cacheBooks([bookDetailView(await booksApi.detail(d.book!.id))]);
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
}
