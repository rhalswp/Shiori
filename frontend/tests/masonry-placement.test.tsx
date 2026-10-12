import { cleanup, render } from '@testing-library/react';
import { afterEach, expect, it, vi } from 'vitest';
import { ExploreMasonry } from '@/components/shiori/ExploreMasonry';

afterEach(() => {
  cleanup();
  vi.restoreAllMocks();
  vi.unstubAllGlobals();
});
it('fills the shortest gap, prefers the right on ties and reflows after image heights change', () => {
  let width = 912;
  let resize: () => void = () => {};
  vi.spyOn(HTMLElement.prototype, 'clientWidth', 'get').mockImplementation(() => width);
  vi.spyOn(HTMLElement.prototype, 'getBoundingClientRect').mockImplementation(function (
    this: HTMLElement,
  ) {
    const scaledWidth = this.classList.contains('explore-masonry')
      ? width * 0.8
      : parseFloat(this.style.width || '0') * 0.8;
    const height = Number(this.firstElementChild?.getAttribute('data-height') ?? 0) * 0.8;
    return {
      width: scaledWidth,
      height,
      x: 0,
      y: 0,
      top: 0,
      left: 0,
      bottom: height,
      right: scaledWidth,
      toJSON: () => ({}),
    };
  });
  vi.stubGlobal(
    'ResizeObserver',
    class {
      constructor(callback: () => void) {
        resize = callback;
      }
      observe() {}
      disconnect() {}
    },
  );
  vi.stubGlobal('requestAnimationFrame', (callback: FrameRequestCallback) => {
    callback(0);
    return 1;
  });
  vi.stubGlobal('cancelAnimationFrame', vi.fn());
  const cards = (heights: number[]) =>
    heights.map((height, i) => (
      <article key={i} data-height={height}>
        Book {i}
      </article>
    ));
  const view = render(<ExploreMasonry>{cards([500, 300, 200, 120, 70])}</ExploreMasonry>);
  const root = view.container.firstElementChild as HTMLDivElement;
  const items = Array.from(root.children) as HTMLDivElement[];
  expect(items.slice(0, 3).map((item) => item.style.left)).toEqual(['0px', '312px', '624px']);
  expect([items[3].style.left, items[3].style.top]).toEqual(['624px', '228px']);
  expect([items[4].style.left, items[4].style.top]).toEqual(['312px', '328px']);
  // The third image loads taller; the next book must move to the new shortest column.
  items[2].firstElementChild!.setAttribute('data-height', '600');
  resize();
  expect([items[3].style.left, items[3].style.top]).toEqual(['312px', '328px']);
  expect([items[4].style.left, items[4].style.top]).toEqual(['312px', '476px']);
  view.rerender(<ExploreMasonry>{cards([100, 100, 100, 20])}</ExploreMasonry>);
  expect([
    (root.children[3] as HTMLElement).style.left,
    (root.children[3] as HTMLElement).style.top,
  ]).toEqual(['624px', '128px']);
  root.style.setProperty('--masonry-columns', '2');
  width = 600;
  resize();
  expect((root.children[2] as HTMLElement).style.left).toBe('312px');
  expect((root.children[3] as HTMLElement).style.left).toBe('0px');
});
