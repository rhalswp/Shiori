import { cleanup, render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, expect, it } from 'vitest';
import { FeaturedReportStats, KeywordReportStats } from '@/components/shiori/UserReportStats';
import { LanguageProvider, useLanguage } from '@/i18n/LanguageProvider';

afterEach(() => {
  cleanup();
  localStorage.clear();
});

it('shows the three highest counts as cards, keeps tied API order and includes every remaining emotion once', () => {
  const items = [
    { id: 1, name: '위로', count: 1 },
    { id: 2, name: '사색', count: 6 },
    { id: 3, name: '즐거움', count: 4 },
    { id: 4, name: '호기심', count: 4 },
    { id: 5, name: '감동', count: 3 },
  ];
  const before = JSON.stringify(items);
  render(<FeaturedReportStats label="책에 남은 감정" items={items} />);
  expect(
    [...document.querySelectorAll('.report-featured-card dt')].map((x) => x.textContent),
  ).toEqual(['사색', '즐거움', '호기심']);
  expect(screen.getAllByRole('listitem').map((x) => x.textContent)).toEqual(['감동3회', '위로1회']);
  expect(screen.getAllByText('위로')).toHaveLength(1);
  expect(JSON.stringify(items)).toBe(before);
});

it('uses API genre counts and ratios for both cards and remaining rows', () => {
  const items = [
    { id: 1, name: '철학', count: 2, ratio: 0.125 },
    { id: 2, name: '문학', count: 8, ratio: 0.5 },
    { id: 3, name: '사회과학', count: 3, ratio: 0.188 },
    { id: 4, name: '역사', count: 3, ratio: 0.187 },
  ];
  render(<FeaturedReportStats label="나의 장르 지도" unit="개" items={items} />);
  const cards = document.querySelector('.report-featured-cards')!;
  expect(cards.textContent).toContain('문학8개50%');
  expect(cards.textContent).toContain('사회과학3개18.8%');
  expect(cards.textContent).toContain('역사3개18.7%');
  expect(screen.getByRole('listitem').textContent).toBe('철학2개12.5%');
});

it('sorts keyword counts descending into pages of nine without changing raw names or API data', async () => {
  const user = userEvent.setup();
  const items = Array.from({ length: 19 }, (_, i) => ({
    id: i + 1,
    name: i === 18 ? '장르나 감정명이 아닌 자유 키워드' : '키워드' + (i + 1),
    count: i + 1,
  }));
  const before = JSON.stringify(items);
  render(<KeywordReportStats items={items} />);
  const region = screen.getByRole('region', { name: '자주 남긴 해시태그' });
  const list = () => within(region).getAllByRole('listitem');
  expect(list()).toHaveLength(9);
  expect(list()[0].textContent).toBe('#장르나 감정명이 아닌 자유 키워드19회');
  expect(list()[8].textContent).toBe('#키워드1111회');
  expect(screen.getByText('1–9 / 19개')).toBeTruthy();
  expect(screen.getByRole('button', { name: '이전 키워드 페이지' }).hasAttribute('disabled')).toBe(
    true,
  );
  await user.click(screen.getByRole('button', { name: '다음 키워드 페이지' }));
  expect(list()).toHaveLength(9);
  expect(list()[0].textContent).toBe('#키워드1010회');
  expect(screen.getByText('10–18 / 19개')).toBeTruthy();
  await user.click(screen.getByRole('button', { name: '다음 키워드 페이지' }));
  expect(list().map((x) => x.textContent)).toEqual(['#키워드11회']);
  expect(screen.getByText('19–19 / 19개')).toBeTruthy();
  expect(screen.getByRole('button', { name: '다음 키워드 페이지' }).hasAttribute('disabled')).toBe(
    true,
  );
  await user.click(screen.getByRole('button', { name: '이전 키워드 페이지' }));
  expect(list()).toHaveLength(9);
  expect(JSON.stringify(items)).toBe(before);
});

it('preserves API order for tied keywords, retains the page in Japanese and resets when refreshed', async () => {
  function JP() {
    const { setLanguage } = useLanguage();
    return <button onClick={() => setLanguage('ja')}>JP</button>;
  }
  const items = Array.from({ length: 10 }, (_, i) => ({ id: i, name: '자유태그' + i, count: 1 }));
  const view = render(
    <LanguageProvider>
      <JP />
      <KeywordReportStats items={items} />
    </LanguageProvider>,
  );
  expect(screen.getAllByRole('listitem').map((x) => x.textContent)).toEqual(
    items.slice(0, 9).map((x) => '#' + x.name + '1회'),
  );
  const user = userEvent.setup();
  await user.click(screen.getByRole('button', { name: '다음 키워드 페이지' }));
  await user.click(screen.getByRole('button', { name: 'JP' }));
  expect(screen.getByRole('listitem').textContent).toBe('#자유태그91回');
  expect(screen.getByText('キーワードのページ 2 / 2')).toBeTruthy();
  view.rerender(
    <LanguageProvider>
      <KeywordReportStats items={items.map((x) => ({ ...x, count: 2 }))} />
    </LanguageProvider>,
  );
  expect(screen.getAllByRole('listitem')).toHaveLength(9);
  expect(screen.getByText('キーワードのページ 1 / 2')).toBeTruthy();
});

it('omits keyword paging for nine or fewer items and handles an empty response', () => {
  const items = Array.from({ length: 9 }, (_, i) => ({ id: i, name: '태그' + i, count: 1 }));
  const view = render(<KeywordReportStats items={items} />);
  expect(screen.getAllByRole('listitem')).toHaveLength(9);
  expect(screen.queryByRole('navigation')).toBeNull();
  view.rerender(<KeywordReportStats items={[]} />);
  expect(screen.queryByRole('listitem')).toBeNull();
  expect(screen.getByText('표시할 기록이 없어요.')).toBeTruthy();
});

it('supports fewer than three categories without filler cards or made-up values', () => {
  const view = render(
    <FeaturedReportStats label="감정" items={[{ id: 1, name: '공감', count: 0 }]} />,
  );
  expect(document.querySelectorAll('.report-featured-card')).toHaveLength(1);
  expect(screen.getByRole('region', { name: '감정' }).textContent).toBe('공감0회');
  expect(screen.queryByRole('list')).toBeNull();
  view.rerender(<FeaturedReportStats label="감정" items={[]} />);
  expect(screen.getByText('표시할 기록이 없어요.')).toBeTruthy();
});
