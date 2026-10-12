import { EmptyState } from '@/components/shiori';
import { useLanguage } from '@/i18n/LanguageProvider';
export function ApiStatus({
  loading,
  error,
  retry,
}: {
  loading: boolean;
  error: string;
  retry?: () => void;
}) {
  const { t } = useLanguage();
  if (loading)
    return (
      <div className="route-loading" role="status">
        {t('화면을 불러오는 중이에요.')}
      </div>
    );
  return (
    <EmptyState
      title={t('데이터를 불러오지 못했어요')}
      description={t(error)}
      action={
        retry && (
          <button className="secondary" onClick={retry}>
            {t('다시 불러오기')}
          </button>
        )
      }
    />
  );
}
