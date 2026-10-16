import { useLanguage } from '@/i18n/LanguageProvider';
import { ChevronLeft, ChevronRight, Quote } from 'lucide-react';
import { useState, type KeyboardEvent } from 'react';

export type QuoteItem = { id: number; content: string; attribution: string; onOpen?: () => void };
export function QuoteStrip({ items }: { items: QuoteItem[] }) {
  const { t } = useLanguage();
  const [index, setIndex] = useState(0);
  const start = items.length ? index % items.length : 0;
  const visible = items.length ? [items[start]] : [];
  const scrollContent = (event: KeyboardEvent<HTMLElement>) => {
    const text = event.currentTarget.querySelector('p');
    if (!text || text.scrollHeight <= text.clientHeight) return;
    const delta = {
      ArrowDown: 32,
      ArrowUp: -32,
      PageDown: text.clientHeight,
      PageUp: -text.clientHeight,
    }[event.key];
    if (delta !== undefined || event.key === 'Home' || event.key === 'End') {
      event.preventDefault();
      text.scrollTop =
        event.key === 'Home'
          ? 0
          : event.key === 'End'
            ? text.scrollHeight
            : text.scrollTop + (delta ?? 0);
    }
  };
  return (
    <section className="quote-strip">
      <div>
        <p className="eyebrow">WORDS TO KEEP</p>
        <h2>{t('문장 하나, 마음에 꽂아두기')}</h2>
        <p className="muted">{t('책을 덮어도 남아 있는 말이 있어요.')}</p>
        <div className="quote-navigation">
          <button
            className="icon-button"
            aria-label={t('이전 문장')}
            disabled={items.length <= 1}
            onClick={() => setIndex((start + items.length - 1) % items.length)}
          >
            <ChevronLeft />
          </button>
          <button
            className="icon-button"
            aria-label={t('다음 문장')}
            disabled={items.length <= 1}
            onClick={() => setIndex((start + 1) % items.length)}
          >
            <ChevronRight />
          </button>
        </div>
      </div>
      <div className="quote-pair">
        {visible.length ? (
          visible.map((item) => {
            const body = (
              <>
                <Quote size={22} />
                <p>{t(item.content)}</p>
                <span title={t(item.attribution)}>{t(item.attribution)}</span>
              </>
            );
            return item.onOpen ? (
              <button
                key={item.id}
                className="quote-card"
                onClick={item.onOpen}
                onKeyDown={scrollContent}
              >
                {body}
              </button>
            ) : (
              <div key={item.id} className="quote-card" tabIndex={0} onKeyDown={scrollContent}>
                {body}
              </div>
            );
          })
        ) : (
          <p className="muted">{t('마음에 남은 첫 문장을 기록해보세요')}</p>
        )}
      </div>
    </section>
  );
}
