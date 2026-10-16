import { useState } from 'react';
import { ChevronLeft, ChevronRight } from 'lucide-react';
import { useLanguage } from '@/i18n/LanguageProvider';

type ReportCount = { id: number; name: string; count: number; ratio?: number };
type FeaturedStat = ReportCount & { displayValue?: string; unit?: string; detail?: string };

// Copy before sorting; ties keep the API's original order.
const byCount = (items: ReportCount[]) => [...items].sort((a, b) => b.count - a.count);

export function FeaturedReportStats({
  items,
  label,
  unit = '회',
  sortByCount = true,
}: {
  items: FeaturedStat[];
  label: string;
  unit?: string;
  sortByCount?: boolean;
}) {
  const { t, language } = useLanguage();
  const sorted = sortByCount ? [...items].sort((a, b) => b.count - a.count) : items;
  const ratio = (value: number) =>
    new Intl.NumberFormat(language === 'ja' ? 'ja-JP' : 'ko-KR', {
      style: 'percent',
      maximumFractionDigits: 1,
    }).format(value);
  if (!sorted.length) return <p className="report-sample-note">{t('표시할 기록이 없어요.')}</p>;
  return (
    <section className="report-featured-stats" aria-label={t(label)}>
      <dl className="report-featured-cards">
        {sorted.slice(0, 3).map((item) => (
          <div className="report-featured-card" key={item.id}>
            <dt>{t(item.name)}</dt>
            <dd>
              <span className="report-featured-count">
                {item.displayValue ?? item.count}
                {(item.unit ?? unit) && <small>{t(item.unit ?? unit)}</small>}
              </span>
              {item.ratio !== undefined && (
                <span className="report-featured-ratio">{ratio(item.ratio)}</span>
              )}
              {item.detail && <span className="report-featured-ratio">{t(item.detail)}</span>}
            </dd>
          </div>
        ))}
      </dl>
      {sorted.length > 3 && (
        <ul className="report-featured-list">
          {sorted.slice(3).map((item) => (
            <li key={item.id}>
              <span className="report-featured-name">{t(item.name)}</span>
              <span className="report-featured-detail">
                <span>
                  {item.displayValue ?? item.count}
                  {(item.unit ?? unit) && <small>{t(item.unit ?? unit)}</small>}
                </span>
                {item.ratio !== undefined && (
                  <span className="report-featured-ratio">{ratio(item.ratio)}</span>
                )}
                {item.detail && <span className="report-featured-ratio">{t(item.detail)}</span>}
              </span>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}

export function KeywordReportStats({ items }: { items: ReportCount[] }) {
  const sorted = byCount(items);
  // A refreshed report starts at page one; changing KR/JP preserves the page.
  return <KeywordPages key={JSON.stringify(sorted)} items={sorted} />;
}

function KeywordPages({ items }: { items: ReportCount[] }) {
  const { t } = useLanguage();
  const [page, setPage] = useState(0);
  const size = 9;
  const pages = Math.ceil(items.length / size);
  const start = page * size;
  if (!items.length) return <p className="report-sample-note">{t('표시할 기록이 없어요.')}</p>;
  return (
    <section className="report-keyword-stats" aria-label={t('자주 남긴 해시태그')}>
      <ul className="report-keyword-tags">
        {items.slice(start, start + size).map((item) => (
          <li key={item.id}>
            <span className="report-keyword-name">#{item.name}</span>
            <span className="report-keyword-count">
              {item.count}
              {t('회')}
            </span>
          </li>
        ))}
      </ul>
      {pages > 1 && (
        <nav className="report-keyword-pagination" aria-label={t('키워드 페이지')}>
          <span className="report-keyword-range">
            {start + 1}–{Math.min(start + size, items.length)} / {items.length}
            {t('개')}
          </span>
          <div className="report-keyword-page-controls">
            <button
              type="button"
              aria-label={t('이전 키워드 페이지')}
              disabled={page === 0}
              onClick={() => setPage((value) => Math.max(0, value - 1))}
            >
              <ChevronLeft size={16} />
            </button>
            <span aria-live="polite" aria-atomic="true">
              {t('키워드 페이지')} {page + 1} / {pages}
            </span>
            <button
              type="button"
              aria-label={t('다음 키워드 페이지')}
              disabled={page === pages - 1}
              onClick={() => setPage((value) => Math.min(pages - 1, value + 1))}
            >
              <ChevronRight size={16} />
            </button>
          </div>
        </nav>
      )}
    </section>
  );
}
