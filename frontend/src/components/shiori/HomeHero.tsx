import { Cover } from '@/components/shiori';
import { useLanguage } from '@/i18n/LanguageProvider';
import type { Book } from '@/types/domain';
import { ArrowRight, ChevronLeft, ChevronRight } from 'lucide-react';
import { useState } from 'react';

export type HeroSlide = {
  label: string;
  title: string;
  text: string;
  cta: string;
  book: Book | null;
  onAction: () => void;
};

export function HomeHero({ slides }: { slides: HeroSlide[] }) {
  const { t } = useLanguage();
  const [index, setIndex] = useState(0);
  const active = index % slides.length;
  const slide = slides[active];
  return (
    <section className="hero-banner" aria-label={t('오늘의 책')}>
      <div className="hero-copy">
        <p className="hero-eyebrow">{t(slide.label)}</p>
        <h1>
          {slide.title.split('\n').map((line, i) => (
            <span key={i}>{t(line)}</span>
          ))}
        </h1>
        <p>
          {slide.text.split('\n').map((line, i) => (
            <span key={i}>{t(line)}</span>
          ))}
        </p>
        <button className="hero-cta" onClick={slide.onAction}>
          {t(slide.cta)}
          <ArrowRight size={17} />
        </button>
        <div className="hero-controls">
          <button
            className="hero-arrow"
            aria-label={t('이전 추천')}
            onClick={() => setIndex((active + slides.length - 1) % slides.length)}
          >
            <ChevronLeft size={18} />
          </button>
          {slides.map((_, i) => (
            <button
              key={i}
              className={'hero-dot ' + (i === active ? 'active' : '')}
              aria-label={t(i + 1 + '번째 추천')}
              aria-pressed={i === active}
              onClick={() => setIndex(i)}
            />
          ))}
          <button
            className="hero-arrow"
            aria-label={t('다음 추천')}
            onClick={() => setIndex((active + 1) % slides.length)}
          >
            <ChevronRight size={18} />
          </button>
          <small>
            {String(active + 1).padStart(2, '0')} / {String(slides.length).padStart(2, '0')}
          </small>
        </div>
      </div>
      <div className="hero-book">
        {slide.book ? (
          <>
            <Cover book={slide.book} />
            <p>{[slide.book.author, t(slide.book.genre)].filter(Boolean).join(' · ')}</p>
          </>
        ) : (
          <p>{t('추천 도서를 준비하고 있어요')}</p>
        )}
      </div>
    </section>
  );
}
