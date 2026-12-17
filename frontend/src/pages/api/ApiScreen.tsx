import { useApp } from '@/state/AppContext';
import { decodeRouteSegment } from '@/lib/routes';
import { Auth } from '../AuthPage';
import { Editor } from '../ReviewEditorPage';
import { Settings } from '../SettingsPage';
import { ApiDiscovery } from './ApiDiscovery';
import { ApiBookDetail, ApiHome, ApiLibrary, ApiProfile, ApiReviewDetail } from './ApiPages';
import { ApiStatus } from './ApiStatus';
export default function ApiScreen() {
  const a = useApp(),
    parts = a.route.split(/[?#]/)[0].split('/').filter(Boolean),
    id = Number(parts[1]),
    term = decodeRouteSegment(parts[1]);
  if (!parts.length) return <ApiHome />;
  if (!a.backend!.ready)
    return (
      <ApiStatus loading={!a.backend!.error} error={a.backend!.error} retry={a.backend!.retry} />
    );
  if (parts[0] === 'books' && id) return <ApiBookDetail id={id} />;
  if (parts[0] === 'reviews' && id) return <ApiReviewDetail id={id} />;
  if (['books', 'reviews', 'hashtags', 'search'].includes(parts[0]))
    return (
      <ApiDiscovery
        kind={parts[0]}
        term={term}
        params={new URLSearchParams(a.route.split('?')[1])}
      />
    );
  if (parts[0] === 'write') return a.auth ? <Editor /> : <Auth mode="login" />;
  if (parts[0] === 'library') return <ApiLibrary />;
  if (parts[0] === 'settings') return <Settings />;
  if (parts[0] === 'mypage' || parts[0] === 'users')
    return <ApiProfile userId={parts[0] === 'users' ? id : undefined} />;
  return <Auth mode={parts[0] === 'signup' ? 'signup' : 'login'} />;
}
