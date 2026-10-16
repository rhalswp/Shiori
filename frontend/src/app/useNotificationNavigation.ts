import { useEffect, useRef, useState } from 'react';
import { reviewsApi } from '@/api/services';
import { errorMessage } from '@/api/http';
import { useLanguage } from '@/i18n/LanguageProvider';

type NoticeLink = { id: number; target: number; targetType?: 'REVIEW' | 'COMMENT' | 'USER' };
const validId = (id: number) => Number.isSafeInteger(id) && id > 0;

export function useNotificationNavigation({
  route,
  nav,
  notify,
  close,
}: {
  route: string;
  nav: (path: string) => void;
  notify: (message: string) => void;
  close: () => void;
}) {
  const { t } = useLanguage();
  const request = useRef<AbortController | null>(null);
  const [openingId, setOpeningId] = useState<number | null>(null);
  useEffect(() => {
    setOpeningId(null);
    return () => {
      request.current?.abort();
      request.current = null;
    };
  }, [route]);

  async function open(notice: NoticeLink) {
    request.current?.abort();
    request.current = null;
    setOpeningId(null);
    if (!validId(notice.target)) {
      notify(t('알림의 연결 정보를 찾을 수 없어요.'));
      return;
    }
    if (notice.targetType !== 'COMMENT') {
      close();
      nav((notice.targetType === 'USER' ? '/users/' : '/reviews/') + notice.target);
      return;
    }
    const control = new AbortController();
    request.current = control;
    setOpeningId(notice.id);
    try {
      const context = await reviewsApi.commentContext(notice.target, control.signal);
      if (control.signal.aborted || request.current !== control) return;
      if (!validId(context.reviewId) || !validId(context.commentId))
        throw new Error(t('알림의 연결 정보를 찾을 수 없어요.'));
      close();
      nav('/reviews/' + context.reviewId + '?commentId=' + context.commentId);
    } catch (error) {
      if (!control.signal.aborted) notify(errorMessage(error));
    } finally {
      if (request.current === control) {
        request.current = null;
        setOpeningId(null);
      }
    }
  }
  return { open, openingId };
}
