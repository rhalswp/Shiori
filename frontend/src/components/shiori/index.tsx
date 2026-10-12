import { bookView } from '@/api/adapters';
import { errorMessage } from '@/api/http';
import { booksApi } from '@/api/services';
import { CatalogResultCard } from './CatalogResultCard';
import {
  Combobox,
  ComboboxContent,
  ComboboxEmpty,
  ComboboxInput,
  ComboboxItem,
  ComboboxList,
} from '@/components/ui/combobox';
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog';
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu';
import {
  Empty,
  EmptyContent,
  EmptyDescription,
  EmptyHeader,
  EmptyMedia,
  EmptyTitle,
} from '@/components/ui/empty';
import {
  Pagination,
  PaginationContent,
  PaginationEllipsis,
  PaginationItem,
  PaginationLink,
} from '@/components/ui/pagination';
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select';
import { Tabs, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { type Book, type Review } from '@/data';
import { translateContent, useLanguage } from '@/i18n/LanguageProvider';
import { useApp, useCatalog } from '@/state/AppContext';
import {
  Bookmark,
  BookOpen,
  ChevronLeft,
  ChevronRight,
  Heart,
  MoreHorizontal,
  PenLine,
  RotateCcw,
  Star,
  Trash2,
} from 'lucide-react';
import { useEffect, useState } from 'react';
export function Cover({ book, small = false }: { book: Book; small?: boolean }) {
  const { t } = useLanguage();
  const [failed, setFailed] = useState(false);
  useEffect(() => setFailed(false), [book.thumbnailUrl]);
  const hasCover = !!book.thumbnailUrl && !failed;
  return (
    <div
      className={
        'book-cover ' + (hasCover ? 'has-cover' : 'fallback-cover') + (small ? ' small' : '')
      }
    >
      <img
        src={hasCover ? book.thumbnailUrl! : '/assets/cover.png'}
        alt={hasCover ? book.title + ' ' + t('표지') : ''}
        loading="lazy"
        onError={() => hasCover && setFailed(true)}
        style={{ filter: `hue-rotate(${book.hue}deg)` }}
      />
      {!hasCover && (
        <div className="cover-type">
          <span>SHIORI BOOKS</span>
          <strong>{translateContent(book.title, t)}</strong>
          <small>{book.author}</small>
        </div>
      )}
    </div>
  );
}

export function Avatar({
  name,
  image,
  size = '',
}: {
  name: string;
  image?: string;
  size?: string;
}) {
  const { t } = useLanguage();
  return (
    <span className={'avatar ' + size}>
      {translateContent(image ? <img src={image} alt={name} /> : name.slice(0, 1), t)}
    </span>
  );
}
export function BookCard({ book, rank }: { book: Book; rank?: number }) {
  const { t } = useLanguage();
  const a = useApp();
  return (
    <button className="book-card" onClick={() => a.nav('/books/' + book.id)}>
      {translateContent(rank && <span className="rank">{translateContent(rank, t)}</span>, t)}
      <Cover book={book} />
      {(book.genre || book.mood) && (
        <span className="category">
          {[book.genre, book.mood]
            .filter(Boolean)
            .map((value) => t(value))
            .join(' · ')}
        </span>
      )}
      <h3>{translateContent(book.title, t)}</h3>
      <p className="muted">{book.author}</p>
      <span className="book-stats" hidden={book.metricsKnown === false}>
        <Star size={15} />
        <b>{translateContent(book.rating === null ? '—' : book.rating.toFixed(1), t)}</b>
        <span>
          {t('\uB9AC\uBDF0 ')}
          {translateContent(book.reviews, t)}
        </span>
      </span>
    </button>
  );
}
export function ReviewCard({ review, compact = false }: { review: Review; compact?: boolean }) {
  const { BOOKS } = useCatalog();

  const { t } = useLanguage();
  const a = useApp(),
    book =
      review.book ||
      BOOKS.find((b) => b.id === review.bookId) ||
      (!a.backend ? BOOKS[0] : undefined);
  if (a.backend) review = a.reviews.find((r) => r.id === review.id) || review;
  if (!book)
    return (
      <CatalogResultCard
        title={review.title}
        image={review.image || null}
        summary={review.summary}
        author={review.author}
        onOpen={() => a.nav('/reviews/' + review.id)}
      />
    );
  return (
    <article className={'review-card ' + (compact ? 'compact' : '')}>
      <button
        className="review-photo"
        onClick={() => a.nav('/reviews/' + review.id)}
        aria-label={t(review.title)}
      >
        <img
          src={review.image || book.thumbnailUrl || '/assets/cover.png'}
          alt={t(review.title)}
          loading="lazy"
        />
        <span className="rating-flag">
          <Star size={13} fill="currentColor" />
          {translateContent(review.rating === null ? '—' : review.rating.toFixed(1), t)}
        </span>
      </button>
      <div className="review-card-content">
        <button className="author-line" onClick={() => a.nav('/users/' + review.userId)}>
          <Avatar name={review.author} />
          <span>
            {review.author}
            <small>{translateContent(review.date, t)}</small>
          </span>
        </button>
        <button className="review-title" onClick={() => a.nav('/reviews/' + review.id)}>
          <h3>{translateContent(review.title, t)}</h3>
        </button>
        {translateContent(
          !compact && <p className="review-summary">{translateContent(review.summary, t)}</p>,
          t,
        )}
        <button className="book-mini" onClick={() => a.nav('/books/' + book.id)}>
          <BookOpen size={16} />
          <span>
            {translateContent(book.title, t)}
            <small>{book.author}</small>
          </span>
        </button>
        <div className="review-bottom">
          <button
            aria-label={t(a.liked.includes(review.id) ? '좋아요 취소' : '좋아요')}
            aria-pressed={a.liked.includes(review.id)}
            className={a.liked.includes(review.id) ? 'heart active' : 'heart'}
            onClick={() => a.toggleLike(review.id)}
          >
            <Heart size={18} fill={a.liked.includes(review.id) ? 'currentColor' : 'none'} />
            {translateContent(review.likes + a.liked.filter((id) => id === review.id).length, t)}
          </button>
          <button
            className="tag-link"
            onClick={() => a.nav('/hashtags/' + encodeURIComponent(review.tags[1] || '책리뷰'))}
          >
            #{translateContent(review.tags[1] || '책리뷰', t)}
          </button>
          <button
            className={a.saved.includes(review.id) ? 'save active' : 'save'}
            aria-label={t(a.saved.includes(review.id) ? '저장 해제' : '리뷰 저장')}
            aria-pressed={a.saved.includes(review.id)}
            onClick={() => a.toggleSave(review.id)}
          >
            <Bookmark size={19} fill={a.saved.includes(review.id) ? 'currentColor' : 'none'} />
          </button>
          {translateContent(
            review.mine && a.auth && !a.backend && (
              <DropdownMenu>
                <DropdownMenuTrigger
                  aria-label={t('\uB9AC\uBDF0 \uBA54\uB274')}
                  className="icon-button tiny"
                >
                  <MoreHorizontal size={18} />
                </DropdownMenuTrigger>
                <DropdownMenuContent>
                  <DropdownMenuItem onClick={() => a.openEditor(review)}>
                    <PenLine />
                    {t('\uC218\uC815')}
                  </DropdownMenuItem>
                  <DropdownMenuItem
                    onClick={() =>
                      a.confirm(
                        '리뷰를 삭제할까요?',
                        '삭제 후에도 읽은 책 기록은 유지됩니다.',
                        () => {
                          a.setReviews((rs) => rs.filter((r) => r.id !== review.id));
                          a.notify('리뷰를 삭제했어요.');
                        },
                      )
                    }
                  >
                    <Trash2 />
                    {t('\uC0AD\uC81C')}
                  </DropdownMenuItem>
                </DropdownMenuContent>
              </DropdownMenu>
            ),
            t,
          )}
        </div>
      </div>
    </article>
  );
}
export function Heading({
  eyebrow,
  title,
  description,
  action,
}: {
  eyebrow: string;
  title: string;
  description?: string;
  action?: React.ReactNode;
}) {
  const { t } = useLanguage();
  return (
    <div className="page-heading">
      <div>
        <p className="eyebrow">{translateContent(eyebrow, t)}</p>
        <h1>{translateContent(title, t)}</h1>
        {translateContent(
          description && <p className="muted">{translateContent(description, t)}</p>,
          t,
        )}
      </div>
      {translateContent(action, t)}
    </div>
  );
}
export function SectionHead({
  eyebrow,
  title,
  onMore,
  moreLabel = '전체 보기',
  moreAriaLabel,
}: {
  eyebrow?: string;
  title: string;
  onMore?: () => void;
  moreLabel?: string;
  moreAriaLabel?: string;
}) {
  const { t } = useLanguage();
  return (
    <div className="section-heading">
      <div>
        {translateContent(eyebrow && <p className="eyebrow">{translateContent(eyebrow, t)}</p>, t)}
        <h2>{translateContent(title, t)}</h2>
      </div>
      {translateContent(
        onMore && (
          <button
            className="text-button"
            onClick={onMore}
            aria-label={moreAriaLabel ? t(moreAriaLabel) : undefined}
          >
            {t(moreLabel)}
          </button>
        ),
        t,
      )}
    </div>
  );
}
export function EmptyState({
  title = '아직 기록이 없어요',
  description = '다른 조건으로 찾아보세요.',
  action,
}: {
  title?: string;
  description?: string;
  action?: React.ReactNode;
}) {
  const { t } = useLanguage();
  return (
    <Empty className="empty-state">
      <EmptyHeader>
        <EmptyMedia variant="icon">
          <BookOpen />
        </EmptyMedia>
        <EmptyTitle>{translateContent(title, t)}</EmptyTitle>
        <EmptyDescription>{translateContent(description, t)}</EmptyDescription>
      </EmptyHeader>
      {translateContent(action && <EmptyContent>{translateContent(action, t)}</EmptyContent>, t)}
    </Empty>
  );
}
export function Choice({
  value,
  onChange,
  options,
  label,
}: {
  value: string;
  onChange: (v: string) => void;
  options: string[];
  label: string;
}) {
  const { t } = useLanguage();
  return (
    <Select value={value} onValueChange={onChange}>
      <SelectTrigger aria-label={t(label)} className="choice">
        <SelectValue />
      </SelectTrigger>
      <SelectContent>
        {translateContent(
          options.map((o) => (
            <SelectItem key={o} value={o}>
              {translateContent(o, t)}
            </SelectItem>
          )),
          t,
        )}
      </SelectContent>
    </Select>
  );
}
export function TabBar({
  value,
  onChange,
  items,
}: {
  value: string;
  onChange: (v: string) => void;
  items: {
    value: string;
    label: string;
  }[];
}) {
  const { t } = useLanguage();
  return (
    <Tabs value={value} onValueChange={onChange} className="app-tabs">
      <TabsList variant="line">
        {translateContent(
          items.map((i) => (
            <TabsTrigger key={i.value} value={i.value}>
              {translateContent(i.label, t)}
            </TabsTrigger>
          )),
          t,
        )}
      </TabsList>
    </Tabs>
  );
}
export function ChipGroup({
  values,
  selected,
  onToggle,
}: {
  values: string[];
  selected: string[];
  onToggle: (s: string) => void;
}) {
  const { t } = useLanguage();
  return (
    <div className="chips">
      {translateContent(
        values.map((s) => (
          <button
            key={s}
            className={'chip ' + (selected.includes(s) ? 'selected' : '')}
            aria-pressed={selected.includes(s)}
            onClick={() => onToggle(s)}
          >
            {translateContent(s, t)}
          </button>
        )),
        t,
      )}
    </div>
  );
}
export function Filters({
  genre,
  mood,
  setGenre,
  setMood,
  sort,
  setSort,
  book = false,
  search = false,
}: {
  genre: string[];
  mood: string[];
  setGenre: (s: string[]) => void;
  setMood: (s: string[]) => void;
  sort: string;
  setSort: (s: string) => void;
  book?: boolean;
  search?: boolean;
}) {
  const { GENRES, MOODS } = useCatalog();

  const { t } = useLanguage();
  const [group, setGroup] = useState(mood.length && !genre.length ? '감정' : '장르'),
    list = group === '장르' ? GENRES : MOODS,
    selected = group === '장르' ? genre : mood;
  return (
    <section className="filters" aria-label={t('\uD0D0\uC0C9 \uD544\uD130')}>
      <div className="filter-top">
        <TabBar
          value={group}
          onChange={setGroup}
          items={[
            { value: '장르', label: '장르' },
            { value: '감정', label: '감정' },
          ]}
        />
        <div className="filter-right">
          <button
            className="text-button"
            onClick={() => {
              setGenre([]);
              setMood([]);
              setSort(search ? '관련순' : book ? '인기순' : '최신순');
            }}
          >
            <RotateCcw size={14} />
            {t('\uCD08\uAE30\uD654')}
          </button>
          <Choice
            label={t('\uC815\uB82C')}
            value={sort}
            onChange={setSort}
            options={
              search
                ? book
                  ? ['관련순', '인기순', '조회순']
                  : ['관련순', '최신순', '인기순', '조회순']
                : book
                  ? ['인기순', '조회순']
                  : ['최신순', '인기순', '조회순']
            }
          />
        </div>
      </div>
      <ChipGroup
        values={list}
        selected={selected}
        onToggle={(s) =>
          (group === '장르' ? setGenre : setMood)(
            selected.includes(s) ? selected.filter((x) => x !== s) : [...selected, s],
          )
        }
      />
      {translateContent(
        genre.length + mood.length > 0 && (
          <div className="selected-filter">
            <span>{t('\uC120\uD0DD\uD55C \uC870\uAC74')}</span>
            {translateContent(
              [...genre, ...mood].map((s) => (
                <button
                  key={s}
                  onClick={() =>
                    GENRES.includes(s)
                      ? setGenre(genre.filter((x) => x !== s))
                      : setMood(mood.filter((x) => x !== s))
                  }
                >
                  {translateContent(s, t)} ×
                </button>
              )),
              t,
            )}
          </div>
        ),
        t,
      )}
    </section>
  );
}
export function Pages({
  page,
  total,
  onChange,
}: {
  page: number;
  total: number;
  onChange: (v: number) => void;
}) {
  const { t } = useLanguage();
  if (total <= 1) return null;
  const pages = Array.from({ length: total }, (_, i) => i + 1).filter(
    (i) => i === 1 || i === total || Math.abs(i - page) < 3,
  );
  return (
    <Pagination className="pages">
      <PaginationContent>
        <PaginationItem>
          <PaginationLink
            size="default"
            className="gap-1 px-2.5"
            href="#"
            aria-label={t('\uC774\uC804 \uD398\uC774\uC9C0')}
            onClick={(e) => {
              e.preventDefault();
              if (page > 1) onChange(page - 1);
            }}
            aria-disabled={page === 1}
          >
            <ChevronLeft size={16} />
            {t('이전')}
          </PaginationLink>
        </PaginationItem>
        {translateContent(
          pages.map((n, i) => (
            <span className="flex" key={n}>
              {translateContent(i > 0 && n - pages[i - 1] > 1 && <PaginationEllipsis />, t)}
              <PaginationItem>
                <PaginationLink
                  href="#"
                  isActive={page === n}
                  onClick={(e) => {
                    e.preventDefault();
                    onChange(n);
                  }}
                >
                  {translateContent(n, t)}
                </PaginationLink>
              </PaginationItem>
            </span>
          )),
          t,
        )}
        <PaginationItem>
          <PaginationLink
            size="default"
            className="gap-1 px-2.5"
            href="#"
            aria-label={t('\uB2E4\uC74C \uD398\uC774\uC9C0')}
            aria-disabled={page === total}
            onClick={(e) => {
              e.preventDefault();
              if (page < total) onChange(page + 1);
            }}
          >
            {t('다음')}
            <ChevronRight size={16} />
          </PaginationLink>
        </PaginationItem>
      </PaginationContent>
    </Pagination>
  );
}
export function BookPicker({
  value,
  onChange,
  disabled = false,
}: {
  value: number;
  onChange: (n: number) => void;
  disabled?: boolean;
}) {
  const { BOOKS } = useCatalog();

  const { t } = useLanguage();
  const a = useApp(),
    [keyword, setKeyword] = useState(''),
    [searchError, setSearchError] = useState(''),
    [remoteBooks, setRemoteBooks] = useState<Book[]>([]);
  useEffect(() => {
    if (!a.backend) return;
    const control = new AbortController();
    const timer = setTimeout(() => {
      void booksApi
        .list({ keyword, size: 12 }, control.signal)
        .then((r) => {
          if (!control.signal.aborted) {
            const items = r.content.map(bookView);
            setRemoteBooks(items);
            a.backend?.cacheBooks(items);
          }
        })
        .catch((e) => {
          if (!control.signal.aborted) setSearchError(errorMessage(e));
        });
    }, 300);
    return () => {
      clearTimeout(timer);
      control.abort();
    };
  }, [keyword]);
  const b = BOOKS.find((x) => x.id === value);
  return (
    <Combobox
      items={a.backend ? remoteBooks : BOOKS}
      value={b ?? null}
      onValueChange={(item) => onChange(item?.id ?? 0)}
      itemToStringLabel={(item: Book) => t(item.title) + ' · ' + item.author}
      disabled={disabled}
    >
      <ComboboxInput
        onChange={
          a.backend
            ? (e) => {
                setKeyword(e.target.value);
                setSearchError('');
              }
            : undefined
        }
        placeholder={t('\uCC45 \uC81C\uBAA9\uC774\uB098 \uC791\uAC00\uB85C \uAC80\uC0C9')}
        aria-label={t('\uB9AC\uBDF0 \uB3C4\uC11C \uAC80\uC0C9')}
        className="book-picker"
        disabled={disabled}
        showClear={!disabled}
      />
      <ComboboxContent>
        <ComboboxEmpty>
          {searchError ? t(searchError) : t('\uAC80\uC0C9 \uACB0\uACFC\uAC00 \uC5C6\uC5B4\uC694.')}
        </ComboboxEmpty>
        <ComboboxList>
          {translateContent(
            (item: Book) => (
              <ComboboxItem key={item.id} value={item}>
                <BookOpen size={16} />
                {translateContent(item.title, t)}
                <span className="muted">{item.author}</span>
              </ComboboxItem>
            ),
            t,
          )}
        </ComboboxList>
      </ComboboxContent>
    </Combobox>
  );
}
export function QuoteModal() {
  const { t } = useLanguage();
  const a = useApp(),
    [content, setContent] = useState(''),
    [bookId, setBookId] = useState(0),
    [error, setError] = useState(''),
    [busy, setBusy] = useState(false);
  return (
    <Dialog open={a.quoteOpen} onOpenChange={a.setQuoteOpen}>
      <DialogContent
        className="shiori-dialog quote-dialog"
        onInteractOutside={(event) => {
          const target = event.detail.originalEvent.target;
          if (target instanceof Element && target.closest('[data-slot="combobox-content"]'))
            event.preventDefault();
        }}
      >
        <DialogHeader>
          <DialogTitle>{t('\uC624\uB298\uC758 \uBB38\uC7A5')}</DialogTitle>
          <DialogDescription>
            {t(
              '\uCC45 \uC18D\uC5D0\uC11C \uC624\uB798 \uB0A8\uACA8\uB450\uACE0 \uC2F6\uC740 \uBB38\uC7A5\uC744 \uAE30\uB85D\uD558\uC138\uC694.',
            )}
          </DialogDescription>
        </DialogHeader>
        <label className="field">
          {t('\uBB38\uC7A5 ')}
          <span className="counter">{translateContent(content.length, t)}/50</span>
          <textarea
            value={content}
            maxLength={50}
            onChange={(e) => {
              setContent(e.target.value);
              setError('');
            }}
            placeholder={t('\uC624\uB298 \uB9C8\uC74C\uC5D0 \uB2FF\uC740 \uBB38\uC7A5')}
          />
        </label>
        <div className="field quote-book-field">
          <p>{t('연결할 책')}</p>
          <BookPicker
            value={bookId}
            onChange={(value) => {
              setBookId(value);
              setError('');
            }}
            disabled={busy}
          />
        </div>
        {translateContent(
          error && (
            <p role="alert" className="error">
              {translateContent(error, t)}
            </p>
          ),
          t,
        )}
        <button
          className="primary"
          disabled={busy}
          onClick={async () => {
            if (!content.trim() || !bookId) {
              setError('문장과 연결할 책을 입력해주세요.');
              return;
            }
            if (busy) return;
            if (a.backend) {
              setBusy(true);
              try {
                await a.backend.saveSentence(content, bookId);
              } catch (e) {
                setError(errorMessage(e));
                return;
              } finally {
                setBusy(false);
              }
            } else
              a.setSentences((s) => [{ id: Date.now(), content: content.trim(), bookId }, ...s]);
            a.setQuoteOpen(false);
            setContent('');
            setBookId(0);
            setError('');
            a.notify('문장을 기록했어요.');
          }}
        >
          {t('\uBB38\uC7A5 \uAE30\uB85D')}
        </button>
      </DialogContent>
    </Dialog>
  );
}
export function Rating({
  value,
  onChange,
}: {
  value: number | null;
  onChange?: (v: number) => void;
}) {
  const { t } = useLanguage();
  const [hover, setHover] = useState(0),
    v = hover || value || 0;
  return (
    <div className="rating-picker" onMouseLeave={() => setHover(0)}>
      {translateContent(
        [1, 2, 3, 4, 5].map((n) => (
          <span className="rating-star" key={n}>
            <Star size={28} />
            <span
              className="star-fill"
              style={{ width: Math.min(100, Math.max(0, (v - (n - 1) * 2) * 50)) + '%' }}
            >
              <Star size={28} fill="currentColor" />
            </span>
            {translateContent(
              onChange && (
                <>
                  <button
                    aria-label={t(n * 2 - 1 + '점')}
                    onMouseEnter={() => setHover(n * 2 - 1)}
                    onClick={() => onChange(n * 2 - 1)}
                  />
                  <button
                    aria-label={t(n * 2 + '점')}
                    onMouseEnter={() => setHover(n * 2)}
                    onClick={() => onChange(n * 2)}
                  />
                </>
              ),
              t,
            )}
          </span>
        )),
        t,
      )}
      <strong>{translateContent(v ? `${v} / 10` : '별점을 선택하세요', t)}</strong>
    </div>
  );
}
