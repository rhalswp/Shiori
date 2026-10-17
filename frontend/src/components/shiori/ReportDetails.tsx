import { useId, useState, type ReactNode } from 'react';
import { ChevronLeft, ChevronRight, LoaderCircle } from 'lucide-react';
import { useLanguage } from '@/i18n/LanguageProvider';
import './ReportTemplate.css';

export type ReportExplanation = {
  key: string;
  label: string;
  title: string;
  content: ReactNode;
  hideTitle?: boolean;
  loading?: boolean;
};

export function ReportSummary({
  text,
  sample = false,
  pendingMessage,
  loading = false,
  error = false,
  collecting = false,
  retry,
}: {
  text: string | null;
  sample?: boolean;
  pendingMessage?: string;
  loading?: boolean;
  error?: boolean;
  collecting?: boolean;
  retry?: () => void;
}) {
  const { t } = useLanguage();
  return (
    <section
      className="report-summary report-ai-summary"
      aria-label={t('AI 요약')}
      aria-busy={loading && !text?.trim()}
    >
      <p className="eyebrow">READING SUMMARY</p>
      <h3>{t('AI 요약')}</h3>
      {text?.trim() ? (
        <p className="report-summary-text">{text}</p>
      ) : (
        <div
          className="report-summary-pending"
          role={error ? 'alert' : loading ? 'status' : undefined}
        >
          {loading && (
            <LoaderCircle className="report-summary-spinner" size={22} aria-hidden="true" />
          )}
          <div className="report-summary-message">
            {collecting && <p className="report-summary-state">{t('데이터 수집 중')}</p>}
            <p className="report-summary-text">
              {t(pendingMessage ?? 'AI 요약을 생성하고 있어요. 완료되면 이곳에 자동으로 표시돼요.')}
            </p>
          </div>
          {error && retry && (
            <button type="button" className="secondary" onClick={retry}>
              {t('다시 불러오기')}
            </button>
          )}
        </div>
      )}
      <small>{t(sample ? '샘플 해석' : '통계 기반 AI 해석')}</small>
    </section>
  );
}

export function ReportDetails({
  pages,
  generatedAt,
  expiresAt,
  sampleCount,
  sample = false,
  navigation = 'explanation',
  title,
}: {
  pages: ReportExplanation[];
  generatedAt?: string;
  expiresAt?: string;
  sampleCount?: number;
  sample?: boolean;
  navigation?: 'explanation' | 'report';
  title?: string;
}) {
  const { t, language } = useLanguage();
  const [selected, setSelected] = useState(() => pages[0]?.key ?? '');
  const id = useId();
  const index = Math.max(
    0,
    pages.findIndex((page) => page.key === selected),
  );
  const active = pages[index];
  const date = (value: string) => {
    const parsed = new Date(value);
    return Number.isNaN(parsed.getTime())
      ? value
      : new Intl.DateTimeFormat(language === 'ja' ? 'ja-JP' : 'ko-KR', {
          year: 'numeric',
          month: '2-digit',
          day: '2-digit',
          hour: '2-digit',
          minute: '2-digit',
          timeZone: 'Asia/Seoul',
        }).format(parsed);
  };
  return (
    <section
      className="report-details report-template"
      aria-label={t(title ?? (navigation === 'report' ? '도서 리포트' : '리포트 해설'))}
    >
      {active && (
        <>
          <h3>{t(title ?? (navigation === 'report' ? '도서 리포트' : '리포트 해설'))}</h3>
          <div className="report-explanation-tabs" role="tablist" aria-label={t('리포트 항목')}>
            {pages.map((page, i) => (
              <button
                key={page.key}
                id={id + '-tab-' + i}
                role="tab"
                aria-selected={i === index}
                aria-busy={page.loading || undefined}
                tabIndex={i === index ? 0 : -1}
                onKeyDown={(event) => {
                  const next =
                    event.key === 'ArrowRight'
                      ? (i + 1) % pages.length
                      : event.key === 'ArrowLeft'
                        ? (i + pages.length - 1) % pages.length
                        : event.key === 'Home'
                          ? 0
                          : event.key === 'End'
                            ? pages.length - 1
                            : null;
                  if (next !== null) {
                    event.preventDefault();
                    setSelected(pages[next].key);
                    document.getElementById(id + '-tab-' + next)?.focus();
                  }
                }}
                aria-controls={id + '-panel'}
                onClick={() => setSelected(page.key)}
              >
                {t(page.label)}
                {page.loading && (
                  <LoaderCircle className="report-ai-tab-spinner" size={14} aria-hidden="true" />
                )}
              </button>
            ))}
          </div>
          <div
            className="report-explanation-panel"
            role="tabpanel"
            id={id + '-panel'}
            aria-labelledby={id + '-tab-' + index}
          >
            {!active.hideTitle && <h4>{t(active.title)}</h4>}
            {active.content}
          </div>
        </>
      )}
      <footer className="report-details-footer">
        <div className="report-source-note">
          <span>
            {t(sample ? '샘플 통계' : '통계 기반 설명')}
            {sampleCount !== undefined && (
              <>
                {' '}
                · {t('공개 리뷰')} {sampleCount}
                {t('개')}
              </>
            )}
          </span>
          {generatedAt && (
            <span>
              {t('생성')} <time dateTime={generatedAt}>{date(generatedAt)}</time>
            </span>
          )}
          {expiresAt && (
            <span>
              {t('통계 유효 시각')} <time dateTime={expiresAt}>{date(expiresAt)}</time>
            </span>
          )}
        </div>
        {active && (
          <div className="report-explanation-controls">
            <button
              className="icon-button"
              aria-label={t(navigation === 'report' ? '이전 독서 리포트' : '이전 해설')}
              disabled={index === 0}
              onClick={() => setSelected(pages[index - 1].key)}
            >
              <ChevronLeft size={17} />
            </button>
            <span>
              {index + 1} / {pages.length}
            </span>
            <button
              className="icon-button"
              aria-label={t(navigation === 'report' ? '다음 독서 리포트' : '다음 해설')}
              disabled={index === pages.length - 1}
              onClick={() => setSelected(pages[index + 1].key)}
            >
              <ChevronRight size={17} />
            </button>
          </div>
        )}
      </footer>
    </section>
  );
}
