import { errorMessage } from '@/api/http';
import { usersApi } from '@/api/services';
import { Avatar,EmptyState,Pages } from '@/components/shiori';
import {
Dialog,
DialogContent,
DialogDescription,
DialogHeader,
DialogTitle,
} from '@/components/ui/dialog';
import { useLanguage } from '@/i18n/LanguageProvider';
import { useApp } from '@/state/AppContext';
import { useState } from 'react';
import { ApiStatus } from './ApiStatus';
import { useRemoteData } from './useRemoteData';
export function ApiFollowDialog({
  id,
  kind,
  close,
}: {
  id: number;
  kind: 'followers' | 'followings';
  close: () => void;
}) {
  const a = useApp(),
    { t } = useLanguage(),
    [page, setPage] = useState(1),
    [busy, setBusy] = useState<number | null>(null),
    [error, setError] = useState('');
  const q = useRemoteData(() => usersApi[kind](id, { page: page - 1, size: 20 }), [id, kind, page]);
  return (
    <Dialog open onOpenChange={(open) => !open && close()}>
      <DialogContent className="shiori-dialog">
        <DialogHeader>
          <DialogTitle>{t(kind === 'followers' ? '팔로워' : '팔로잉')}</DialogTitle>
          <DialogDescription>{t('독자의 기록을 만나보세요.')}</DialogDescription>
        </DialogHeader>
        {q.loading || q.error ? (
          <ApiStatus {...q} />
        ) : (
          <>
            <div className="follow-list">
              {q.data?.content.map((u) => (
                <div className="follow-row" key={u.id}>
                  <button
                    className="author-line"
                    onClick={() => {
                      close();
                      a.nav('/users/' + u.id);
                    }}
                  >
                    <Avatar name={u.nickname} image={u.profileImageUrl ?? undefined} />
                    {u.nickname}
                  </button>
                  {u.id !== a.profile.id && (
                    <button
                      className="secondary"
                      disabled={busy !== null}
                      onClick={async () => {
                        if (!a.needAuth()) return;
                        setBusy(u.id);
                        setError('');
                        try {
                          await usersApi.follow(u.id, !u.isFollowing);
                          q.retry();
                        } catch (e) {
                          setError(errorMessage(e));
                        } finally {
                          setBusy(null);
                        }
                      }}
                    >
                      {t(u.isFollowing ? '팔로잉' : '팔로우')}
                    </button>
                  )}
                </div>
              ))}
            </div>
            {!q.data?.content.length && <EmptyState title={t('아직 기록이 없어요')} />}
            <Pages page={page} total={q.data?.totalPages ?? 0} onChange={setPage} />
          </>
        )}
        {error && (
          <p className="error" role="alert">
            {t(error)}
          </p>
        )}
      </DialogContent>
    </Dialog>
  );
}
