import { act, cleanup, renderHook } from '@testing-library/react';
import { afterEach, expect, it, vi } from 'vitest';
import { reviewsApi } from '@/api/services';
import { useNotificationNavigation } from '@/app/useNotificationNavigation';

afterEach(() => {
  cleanup();
  vi.restoreAllMocks();
});
const reply = (id: number) => ({ id, target: id, targetType: 'COMMENT' as const });

it('resolves a comment target before routing and keeps user/review targets direct', async () => {
  const lookup = vi
    .spyOn(reviewsApi, 'commentContext')
    .mockResolvedValue({ reviewId: 501, commentId: 901 });
  const nav = vi.fn(),
    notify = vi.fn(),
    close = vi.fn();
  const hook = renderHook(() => useNotificationNavigation({ route: '/', nav, notify, close }));
  await act(async () => {
    await hook.result.current.open(reply(901));
  });
  expect(nav).toHaveBeenLastCalledWith('/reviews/501?commentId=901');
  expect(close).toHaveBeenCalledTimes(1);
  await act(async () => {
    await hook.result.current.open({ id: 2, target: 77, targetType: 'USER' });
  });
  expect(nav).toHaveBeenLastCalledWith('/users/77');
  expect(lookup).toHaveBeenCalledTimes(1);
  expect(notify).not.toHaveBeenCalled();
});

it('ignores late lookups after another notification or manual navigation', async () => {
  let finish!: (value: { reviewId: number; commentId: number }) => void;
  let signal: AbortSignal | undefined;
  vi.spyOn(reviewsApi, 'commentContext').mockImplementation((_, s) => {
    signal = s;
    return new Promise((resolve) => {
      finish = resolve;
    });
  });
  const nav = vi.fn(),
    notify = vi.fn(),
    close = vi.fn();
  const hook = renderHook(({ route }) => useNotificationNavigation({ route, nav, notify, close }), {
    initialProps: { route: '/' },
  });
  let opening!: Promise<void>;
  act(() => {
    opening = hook.result.current.open(reply(901));
  });
  expect(hook.result.current.openingId).toBe(901);
  hook.rerender({ route: '/books' });
  expect(signal?.aborted).toBe(true);
  await act(async () => {
    finish({ reviewId: 501, commentId: 901 });
    await opening;
  });
  expect(nav).not.toHaveBeenCalled();
  act(() => {
    opening = hook.result.current.open(reply(902));
  });
  await act(async () => {
    await hook.result.current.open({ id: 3, target: 88, targetType: 'USER' });
  });
  expect(signal?.aborted).toBe(true);
  await act(async () => {
    finish({ reviewId: 502, commentId: 902 });
    await opening;
  });
  expect(nav).toHaveBeenCalledTimes(1);
  expect(nav).toHaveBeenCalledWith('/users/88');
});

it('shows lookup failures and rejects invalid context IDs without routing to a wrong review', async () => {
  const lookup = vi
    .spyOn(reviewsApi, 'commentContext')
    .mockRejectedValueOnce(new Error('삭제된 리뷰입니다.'))
    .mockResolvedValue({ reviewId: 0, commentId: 901 });
  const nav = vi.fn(),
    notify = vi.fn(),
    close = vi.fn();
  const hook = renderHook(() => useNotificationNavigation({ route: '/', nav, notify, close }));
  await act(async () => {
    await hook.result.current.open(reply(901));
  });
  expect(notify).toHaveBeenLastCalledWith('삭제된 리뷰입니다.');
  await act(async () => {
    await hook.result.current.open(reply(902));
  });
  expect(notify).toHaveBeenLastCalledWith('알림의 연결 정보를 찾을 수 없어요.');
  expect(lookup).toHaveBeenCalledTimes(2);
  expect(nav).not.toHaveBeenCalled();
  expect(hook.result.current.openingId).toBeNull();
});
