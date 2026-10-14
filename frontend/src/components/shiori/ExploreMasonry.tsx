import { Children, useLayoutEffect, useRef, type ReactNode } from 'react';

export function ExploreMasonry({
  children,
  fullWidth = false,
}: {
  children: ReactNode;
  fullWidth?: boolean;
}) {
  const container = useRef<HTMLDivElement>(null);
  useLayoutEffect(() => {
    const root = container.current;
    if (!root) return;
    const items = Array.from(root.children) as HTMLDivElement[];
    let frame = 0;
    const layout = () => {
      const css = getComputedStyle(root);
      const columns = Math.max(1, Number(css.getPropertyValue('--masonry-columns')) || 3);
      const gap = parseFloat(css.getPropertyValue('--masonry-column-gap')) || 24;
      const width = (root.clientWidth - (columns - 1) * gap) / columns;
      if (width <= 0) return;
      const heights = Array<number>(columns).fill(0);
      const scale = root.getBoundingClientRect().width / root.clientWidth || 1;
      items.forEach((item, index) => {
        // Start in reading order; then fill the shortest column, right first on ties.
        let column = Math.min(index, columns - 1);
        if (index >= columns) {
          for (let i = columns - 2; i >= 0; i--) if (heights[i] < heights[column]) column = i;
        }
        item.style.width = `${width}px`;
        item.style.left = `${column * (width + gap)}px`;
        item.style.top = `${heights[column]}px`;
        heights[column] += item.getBoundingClientRect().height / scale + 28;
      });
      root.style.height = `${Math.max(0, ...heights) - (items.length ? 28 : 0)}px`;
    };
    const schedule = () => {
      cancelAnimationFrame(frame);
      frame = requestAnimationFrame(layout);
    };
    layout();
    const observer = new ResizeObserver(schedule);
    observer.observe(root);
    items.forEach((item) => observer.observe(item));
    return () => {
      cancelAnimationFrame(frame);
      observer.disconnect();
    };
  });
  return (
    <div
      className={'explore-masonry' + (fullWidth ? ' explore-masonry-full' : '')}
      ref={container}
      data-layout="masonry"
    >
      {Children.map(
        children,
        (child) => child && <div className="explore-masonry-item">{child}</div>,
      )}
    </div>
  );
}
