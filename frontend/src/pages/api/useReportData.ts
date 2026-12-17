import { reportSlot } from '@/api/reportCache';
import { useCallback, useEffect, useRef, useState } from 'react';
import { ApiError, errorMessage } from '@/api/http';

type ReportState<T> = {
  id: number;
  data: T | undefined;
  error: string;
  loading: boolean;
  refreshing: boolean;
};

// AI summaries are generated after the first statistics response. Keep existing
// content while revalidating; only reports awaiting a summary are polled.
export function useReportData<T>(
  id: number,
  loader: (id: number, signal: AbortSignal) => Promise<T | undefined>,
  isPending: (report: T) => boolean,
  kind?: 'book' | 'user',
) {
  const initialState = (): ReportState<T> => {
    const data = kind ? reportSlot<T>(kind, id).read() : undefined;
    return { id, data, error: '', loading: data === undefined, refreshing: data !== undefined };
  };
  const [state, setState] = useState(initialState);
  const refresh = useRef<() => void>(() => {});
  const retry = useCallback(() => refresh.current(), []);

  useEffect(() => {
    let active = true;
    let request: AbortController | undefined;
    let timer: ReturnType<typeof setTimeout> | undefined;
    const slot = kind && reportSlot<T>(kind, id);
    let latest = slot?.read();
    let polls = 0;
    let authFailed = false;
    const clearTimer = () => {
      clearTimeout(timer);
      timer = undefined;
    };
    const schedule = () => {
      clearTimer();
      if (
        !active ||
        authFailed ||
        document.visibilityState === 'hidden' ||
        latest === undefined ||
        !isPending(latest)
      )
        return;
      // Back off after one minute if generation takes longer or is unavailable.
      timer = setTimeout(
        () => {
          polls++;
          void load(false);
        },
        polls < 12 ? 5_000 : 30_000,
      );
    };
    async function load(initial: boolean) {
      if (!active || request) return;
      clearTimer();
      const control = new AbortController();
      request = control;
      setState(
        initial
          ? { id, data: undefined, error: '', loading: true, refreshing: false }
          : { id, data: latest, loading: false, error: '', refreshing: true },
      );
      try {
        const value = await loader(id, control.signal);
        if (!active || control.signal.aborted) return;
        slot?.store(value);
        latest = value;
        authFailed = false;
        setState({ id, data: value, error: '', loading: false, refreshing: false });
      } catch (error) {
        if (!active || control.signal.aborted) return;
        authFailed = error instanceof ApiError && [401, 403].includes(error.status);
        if (authFailed || (error instanceof ApiError && [404, 410].includes(error.status))) {
          latest = undefined;
          slot?.store(undefined);
        }
        setState((old) => ({
          ...old,
          data: latest,
          error: errorMessage(error),
          loading: false,
          refreshing: false,
        }));
      } finally {
        if (request === control) request = undefined;
        schedule();
      }
    }
    const revalidate = () => {
      if (document.visibilityState !== 'hidden') {
        polls = 0;
        void load(false);
      } else clearTimer();
    };
    refresh.current = () => {
      polls = 0;
      void load(latest === undefined);
    };
    void load(latest === undefined);
    window.addEventListener('focus', revalidate);
    document.addEventListener('visibilitychange', revalidate);
    return () => {
      active = false;
      clearTimer();
      request?.abort();
      refresh.current = () => {};
      window.removeEventListener('focus', revalidate);
      document.removeEventListener('visibilitychange', revalidate);
    };
  }, [id, loader, isPending, kind]);

  const current = state.id === id ? state : initialState();
  return { ...current, retry, pending: current.data !== undefined && isPending(current.data) };
}
