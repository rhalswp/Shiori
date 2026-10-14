import { DemoBestBooks } from '@/components/shiori/DemoBestBooks';
import { HomeHero } from '@/components/shiori/HomeHero';
import { QuoteStrip } from '@/components/shiori/QuoteStrip';
import { BookCard, SectionHead } from '@/components/shiori';
import { ReviewPreviewCard } from '@/components/shiori/ReviewPreviewCard';
import { CurationRow } from '@/components/shiori/CurationRow';
import { translateContent, useLanguage } from '@/i18n/LanguageProvider';
import { useApp, useCatalog } from '@/state/AppContext';
import { useState } from 'react';

export function Home() {
  const { BOOKS, GENRES, MOODS } = useCatalog();

  const { t } = useLanguage();
  const a = useApp(),
    [selectedGenre, setSelectedGenre] = useState(GENRES[0]),
    [selectedMood, setSelectedMood] = useState(MOODS[0]);
  const slides = [
    {
      label: '오늘의 책',
      title: '조용한 밤,\n책 한 권의 온기.',
      text: '서두르지 않아도 괜찮아요.\n오늘 당신의 마음에 남을 이야기를 만나보세요.',
      book: BOOKS[0],
      cta: '오늘의 책 만나기',
    },
    {
      label: '마음으로 고르는 책',
      title: '지금의 마음을\n문장으로 만나세요.',
      text: '즐거움도, 그리움도, 작은 용기도.\n내 마음과 닮은 책을 함께 찾아요.',
      book: BOOKS[1],
      cta: '감정으로 탐색하기',
    },
    {
      label: '새로운 세계',
      title: '한 장을 넘기면,\n다른 세계가 열려요.',
      text: '익숙한 하루에 낯선 상상 한 조각.\n다음에 펼칠 이야기를 골라보세요.',
      book: BOOKS[2],
      cta: '새로운 책 찾아보기',
    },
    {
      label: authLabel(a.auth),
      title: a.auth ? '당신의 취향이\n다음 책을 안내해요.' : '좋은 책은\n함께 읽을 때 더 좋아요.',
      text: a.auth
        ? '좋아하는 장르와 마음에 남은 감정으로\n새로운 이야기를 찾아보세요.'
        : '누군가의 감상에서 새로운 시선을 발견하고\n당신만의 독서 기록을 남겨보세요.',
      book: BOOKS[3],
      cta: a.auth ? '내 취향 둘러보기' : '리뷰 탐색하기',
    },
  ];
  const preview = (genre: boolean, selected: string) =>
    a.reviews
      .filter((r) =>
        genre
          ? BOOKS.find((b) => b.id === r.bookId)?.genre === selected
          : r.emotions.includes(selected),
      )
      .map((r) => ({
        id: r.id,
        title: r.title,
        book: BOOKS.find((b) => b.id === r.bookId) ?? null,
        author: r.author,
        userId: r.userId,
        rating: r.rating,
        likes: r.likes,
      }));
  return (
    <>
      <HomeHero
        slides={slides.map((s, i) => ({
          ...s,
          onAction: () =>
            a.nav(
              i === 0
                ? '/books/' + s.book.id
                : i === 1
                  ? '/reviews?mood=' + encodeURIComponent(MOODS[0])
                  : i === 2
                    ? '/books'
                    : a.auth && a.profile.genres[0]
                      ? '/reviews?genre=' + encodeURIComponent(a.profile.genres[0])
                      : '/reviews',
            ),
        }))}
      />
      <section className="home-section">
        <SectionHead
          eyebrow="A LITTLE RECOMMENDATION"
          title={t('\uB2E4\uC74C \uCC45\uC7A5\uC744 \uCC44\uC6B8 \uC774\uC57C\uAE30')}
          onMore={() => a.nav('/books')}
        />
        <p className="section-note">
          {t(
            '2026.10.07 \uCD94\uCC9C \u00B7 \uCC45 \uC18D\uC5D0\uC11C \uBC1C\uACAC\uD558\uB294 \uC0C8\uB85C\uC6B4 \uCDE8\uD5A5',
          )}
        </p>
        <div className="recommend-grid">
          {translateContent(
            BOOKS.slice(8, 12).map((b) => <BookCard book={b} key={b.id} />),
            t,
          )}
        </div>
      </section>
      <section className="home-section">
        <SectionHead
          eyebrow="READERS’ NOTES"
          title={t('\uC88B\uC740 \uCC45 \uACC1\uC5D0\uB294, \uC88B\uC740 \uB9AC\uBDF0')}
          onMore={() => a.nav('/reviews?sort=' + encodeURIComponent('인기순'))}
        />
        <div className="home-reviews home-review-row">
          {translateContent(
            [...a.reviews]
              .sort((x, y) => y.likes - x.likes)
              .slice(0, 4)
              .map((r) => (
                <ReviewPreviewCard
                  key={r.id}
                  review={{ ...r, book: BOOKS.find((b) => b.id === r.bookId) ?? null }}
                />
              )),
            t,
          )}
        </div>
      </section>
      <section className="home-section curation-section">
        <SectionHead eyebrow="YOUR NEXT CHAPTER" title={t('어떤 이야기를 읽고 싶나요?')} />
        <CurationRow
          kind="장르"
          choices={GENRES}
          selected={selectedGenre}
          onSelect={setSelectedGenre}
          onMore={() => a.nav('/reviews?genre=' + encodeURIComponent(selectedGenre))}
          reviews={preview(true, selectedGenre)}
        />
        <CurationRow
          kind="감정"
          choices={MOODS}
          selected={selectedMood}
          onSelect={setSelectedMood}
          onMore={() => a.nav('/reviews?mood=' + encodeURIComponent(selectedMood))}
          reviews={preview(false, selectedMood)}
        />
      </section>
      <DemoBestBooks />
      <QuoteStrip
        items={a.sentences.map((sentence) => {
          const book = BOOKS.find((b) => b.id === sentence.bookId);
          return {
            id: sentence.id,
            content: sentence.content,
            attribution: book ? `『${t(book.title)}』 · ${book.author}` : '',
            onOpen: () => a.nav('/books/' + sentence.bookId),
          };
        })}
      />
    </>
  );
}
function authLabel(auth: boolean) {
  return auth ? '당신을 위한 추천' : '함께 읽는 마음';
}
