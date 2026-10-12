import { cleanup, render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, beforeEach, expect, it, vi } from 'vitest';
import { HomeHero, type HeroSlide } from '@/components/shiori/HomeHero';
import { QuoteStrip } from '@/components/shiori/QuoteStrip';
import { LanguageProvider, useLanguage } from '@/i18n/LanguageProvider';

beforeEach(() => localStorage.clear());
afterEach(cleanup);
function LanguageSwitch() {
  const { setLanguage } = useLanguage();
  return <button onClick={() => setLanguage('ja')}>JP</button>;
}
it('keeps the selected hero and its action when switching languages', async () => {
  const actions = Array.from({ length: 4 }, () => vi.fn());
  const slides: HeroSlide[] = actions.map((onAction, i) => ({
    label: '오늘의 책',
    title: '지금의 마음을\n문장으로 만나세요.',
    text: '즐거움도, 그리움도, 작은 용기도.',
    cta: i === 1 ? '감정으로 탐색하기' : '오늘의 책 만나기',
    book: null,
    onAction,
  }));
  render(
    <LanguageProvider>
      <LanguageSwitch />
      <HomeHero slides={slides} />
    </LanguageProvider>,
  );
  const user = userEvent.setup();
  await user.click(screen.getByRole('button', { name: '2번째 추천' }));
  await user.click(screen.getByRole('button', { name: 'JP' }));
  expect(screen.getByRole('button', { name: 'おすすめ 2' }).getAttribute('aria-pressed')).toBe(
    'true',
  );
  await user.click(screen.getByRole('button', { name: '気持ちで探す' }));
  expect(actions[1]).toHaveBeenCalledOnce();
  expect(actions[0]).not.toHaveBeenCalled();
});
it('rotates sentence pairs and keeps each sentence linked to its own book', async () => {
  const actions = Array.from({ length: 4 }, () => vi.fn());
  const items = actions.map((onOpen, i) => ({
    id: i,
    content: `문장 ${i + 1}`,
    attribution: `도서 ${i + 1}`,
    onOpen,
  }));
  const view = render(
    <LanguageProvider>
      <QuoteStrip items={items} />
    </LanguageProvider>,
  );
  const user = userEvent.setup();
  await user.click(screen.getByRole('button', { name: '다음 문장' }));
  expect(screen.queryByText('문장 1')).toBeNull();
  await user.click(screen.getByRole('button', { name: /문장 3/ }));
  expect(actions[2]).toHaveBeenCalledOnce();
  await user.click(screen.getByRole('button', { name: '이전 문장' }));
  expect(screen.getByText('문장 1')).toBeTruthy();
  view.rerender(
    <LanguageProvider>
      <QuoteStrip items={[]} />
    </LanguageProvider>,
  );
  expect(screen.getByRole('button', { name: '다음 문장' }).hasAttribute('disabled')).toBe(true);
});
