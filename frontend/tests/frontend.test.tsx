import { cleanup, render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import App from '@/app/App';
import { LanguageProvider } from '@/i18n/LanguageProvider';

const start = () =>
  render(
    <LanguageProvider>
      <App />
    </LanguageProvider>,
  );

beforeEach(() => {
  localStorage.clear();
  window.history.replaceState(null, '', '/');
  document.documentElement.lang = 'ko';
});
afterEach(cleanup);

describe('Shiori frontend migration', () => {
  it('moves keyboard focus to the content without changing the hash route', async () => {
    const user = userEvent.setup();
    start();
    await user.click(screen.getByRole('link', { name: '본문으로 이동' }));
    expect(document.activeElement?.id).toBe('main');
    expect(window.location.hash).toBe('');
    expect(screen.getByRole('button', { name: '리뷰 탐색' })).toBeTruthy();
  });
  it('switches the UI and restores the language preference without a floating review button', async () => {
    const user = userEvent.setup();
    const view = start();
    expect(screen.getByRole('button', { name: '리뷰 탐색' })).toBeTruthy();
    expect(document.querySelector('.floating-write')).toBeNull();
    await user.click(screen.getByRole('button', { name: '日本語' }));
    expect(screen.getByRole('button', { name: 'レビューを探す' })).toBeTruthy();
    expect(document.documentElement.lang).toBe('ja');
    expect(localStorage.getItem('shiori-language')).toBe('ja');
    view.unmount();
    start();
    await waitFor(() =>
      expect(screen.getByRole('button', { name: '日本語' }).getAttribute('aria-pressed')).toBe(
        'true',
      ),
    );
  });

  it('keeps the selected genre while switching between KR and JP', async () => {
    const user = userEvent.setup();
    start();
    await user.click(screen.getByRole('button', { name: '리뷰 탐색' }));
    const genre = await screen.findByRole('button', { name: '소설' });
    await user.click(genre);
    expect(genre.getAttribute('aria-pressed')).toBe('true');
    await user.click(screen.getByRole('button', { name: '日本語' }));
    expect(screen.getByRole('button', { name: '小説' }).getAttribute('aria-pressed')).toBe('true');
    expect(window.location.hash).toBe('#/reviews');
    await user.click(screen.getByRole('button', { name: '한국어' }));
    expect(screen.getByRole('button', { name: '소설' }).getAttribute('aria-pressed')).toBe('true');
  });

  it('preserves editor input across language changes and protects a cancelled navigation', async () => {
    const user = userEvent.setup();
    start();
    await user.click(screen.getByRole('button', { name: '리뷰 탐색' }));
    await user.click(await screen.findByRole('button', { name: '리뷰 쓰기' }));
    // This is an in-memory demo action, with no authentication request to a server.
    await user.click(await screen.findByRole('button', { name: '샘플 계정으로 로그인' }));
    await user.click(await screen.findByRole('button', { name: '리뷰 쓰기' }));
    const title = await screen.findByRole('textbox', { name: '리뷰 제목' });
    const body = screen.getByRole('textbox', { name: '리뷰 본문' });
    await user.type(title, '나만의 새로운 리뷰');
    await user.type(body, '원문과 작성 중인 내용은 그대로 남아야 합니다.');
    await user.click(screen.getByRole('button', { name: '日本語' }));
    expect((title as HTMLInputElement).value).toBe('나만의 새로운 리뷰');
    expect((body as HTMLTextAreaElement).value).toBe(
      '원문과 작성 중인 내용은 그대로 남아야 합니다.',
    );
    await user.click(screen.getByRole('button', { name: '한국어' }));
    await user.click(screen.getByRole('button', { name: '책 탐색' }));
    expect(await screen.findByRole('alertdialog')).toBeTruthy();
    await user.click(screen.getByRole('button', { name: '취소' }));
    expect(window.location.hash).toBe('#/write');
    expect((screen.getByRole('textbox', { name: '리뷰 제목' }) as HTMLInputElement).value).toBe(
      '나만의 새로운 리뷰',
    );
  });
});
