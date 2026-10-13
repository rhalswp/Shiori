import { useLanguage } from '@/i18n/LanguageProvider';
import { ChevronLeft, ChevronRight, Quote } from 'lucide-react';
import { useState } from 'react';

export type QuoteItem = { id: number; content: string; attribution: string; onOpen?: () => void };
export function QuoteStrip({ items }: { items: QuoteItem[] }) {
  const { t } = useLanguage();
  const [index, setIndex] = useState(0);
  const start = items.length ? index % items.length : 0;
  const visible = Array.from(
    { length: Math.min(2, items.length) },
    (_, i) => items[(start + i) % items.length],
  );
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
            disabled={items.length <= 2}
            onClick={() => setIndex((start + items.length - 2) % items.length)}
          >
            <ChevronLeft />
          </button>
          <button
            className="icon-button"
            aria-label={t('다음 문장')}
            disabled={items.length <= 2}
            onClick={() => setIndex((start + 2) % items.length)}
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
                <span>{t(item.attribution)}</span>
              </>
            );
            return item.onOpen ? (
              <button key={item.id} className="quote-card" onClick={item.onOpen}>
                {body}
              </button>
            ) : (
              <div key={item.id} className="quote-card">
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
