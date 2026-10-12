import { errorMessage } from '@/api/http';
import { useEffect,useState,type DependencyList } from 'react';
export function useRemoteData<T>(
  loader: (signal: AbortSignal) => Promise<T>,
  dependencies: DependencyList,
) {
  const [data, setData] = useState<T>(),
    [error, setError] = useState(''),
    [loading, setLoading] = useState(true),
    [attempt, setAttempt] = useState(0);
  useEffect(() => {
    const control = new AbortController();
    setLoading(true);
    setError('');
    setData(undefined);
    loader(control.signal)
      .then((value) => {
        if (!control.signal.aborted) setData(value);
      })
      .catch((e) => {
        if (!control.signal.aborted) setError(errorMessage(e));
      })
      .finally(() => {
        if (!control.signal.aborted) setLoading(false);
      });
    return () => control.abort();
  }, [...dependencies, attempt]);
  return { data, error, loading, retry: () => setAttempt((v) => v + 1) };
}
