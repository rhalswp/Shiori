import { BOOKS, GENRES, MOODS, type Book, type Comment, type Review } from '@/data';
import { createContext, useContext, type Dispatch, type SetStateAction } from 'react';
export type Profile = {
  id?: number;
  email?: string;
  name: string;
  bio: string;
  image: string;
  goal: number;
  genres: string[];
  emotions: string[];
};
export type Draft = {
  id: number;
  title: string;
  content: string;
  bookId: number;
  rating: number;
  emotions: string[];
  tags: string[];
  images: string[];
  thumbnail: number;
  editingId?: number;
  bookTitle?: string;
  imageIds?: number[];
};
export const BLANK: Draft = {
  id: 0,
  title: '',
  content: '',
  bookId: 0,
  rating: 0,
  emotions: [],
  tags: [],
  images: [],
  thumbnail: 0,
};
export type AppModel = {
  resetAccountState?: () => void;
  completeEditor?: (to: string) => void;
  setRemoteFlag?: (key: 'liked' | 'saved' | 'followed', id: number, selected: boolean) => void;
  setRemoteShelf?: (id: number, kind: 'READ' | 'WISH' | null) => void;
  catalog?: {
    books: Book[];
    genres: { id: number; name: string }[];
    emotions: { id: number; name: string }[];
  };
  backend?: import('./useRemoteBindings').RemoteBindings;
  route: string;
  nav: (to: string) => void;
  auth: boolean;
  setAuth: Dispatch<SetStateAction<boolean>>;
  needAuth: () => boolean;
  profile: Profile;
  setProfile: Dispatch<SetStateAction<Profile>>;
  reviews: Review[];
  setReviews: Dispatch<SetStateAction<Review[]>>;
  comments: Comment[];
  setComments: Dispatch<SetStateAction<Comment[]>>;
  liked: number[];
  saved: number[];
  toggleLike: (id: number) => void;
  toggleSave: (id: number) => void;
  shelves: Record<number, 'READ' | 'WISH'>;
  setShelf: (id: number, kind: 'READ' | 'WISH') => void;
  followed: number[];
  toggleFollow: (id: number) => void;
  notifications: {
    id: number;
    type: string;
    name: string;
    message: string;
    target: number;
    targetType?: 'REVIEW' | 'COMMENT' | 'USER';
    read: boolean;
    time: string;
  }[];
  setNotifications: Dispatch<SetStateAction<AppModel['notifications']>>;
  sentences: { id: number; content: string; bookId: number }[];
  setSentences: Dispatch<SetStateAction<{ id: number; content: string; bookId: number }[]>>;
  drafts: Draft[];
  setDrafts: Dispatch<SetStateAction<Draft[]>>;
  editor: Draft;
  setEditor: Dispatch<SetStateAction<Draft>>;
  dirty: boolean;
  setDirty: Dispatch<SetStateAction<boolean>>;
  openEditor: (review?: Review, book?: Book) => void;
  quoteOpen: boolean;
  setQuoteOpen: Dispatch<SetStateAction<boolean>>;
  confirm: (title: string, description: string, action: () => void) => void;
  notify: (s: string) => void;
  returnTo: string;
  setReturnTo: Dispatch<SetStateAction<string>>;
};
export const AppContext = createContext<AppModel | null>(null);
export function useApp() {
  const c = useContext(AppContext);
  if (!c) throw new Error('App context missing');
  return c;
}

export function useCatalog() {
  const a = useApp();
  return {
    BOOKS: a.catalog?.books ?? BOOKS,
    GENRES: a.catalog?.genres.map((x) => x.name) ?? GENRES,
    MOODS: a.catalog?.emotions.map((x) => x.name) ?? MOODS,
  };
}
