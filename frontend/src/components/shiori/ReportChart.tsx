import {
  Chart,
  BarController,
  BarElement,
  CategoryScale,
  LinearScale,
  DoughnutController,
  ArcElement,
  LineController,
  LineElement,
  PointElement,
  Tooltip,
  Legend,
  type ChartConfiguration,
} from 'chart.js';
import { useEffect, useRef } from 'react';
import { useLanguage } from '@/i18n/LanguageProvider';

Chart.register(
  BarController,
  BarElement,
  CategoryScale,
  LinearScale,
  DoughnutController,
  ArcElement,
  LineController,
  LineElement,
  PointElement,
  Tooltip,
  Legend,
);
Chart.defaults.font.family = "'Noto Sans KR', 'Noto Sans JP', sans-serif";
export const REPORT_COLORS = ['#1e3557', '#788ca1', '#b6c0c9', '#d5d7d2', '#d1ae79', '#8a9a85'];
export type ReportPoint = { name: string; value: number };
export function ReportChart({
  title,
  data,
  kind = 'bar',
  sample = false,
  valueLabel = '기록',
  expanded = false,
}: {
  title: string;
  data: ReportPoint[];
  kind?: 'bar' | 'line' | 'doughnut';
  sample?: boolean;
  valueLabel?: string;
  expanded?: boolean;
}) {
  const { t } = useLanguage();
  const canvas = useRef<HTMLCanvasElement>(null);
  const label = t(title);
  useEffect(() => {
    if (!canvas.current || !data.length) return;
    const colors = data.map((_, i) => REPORT_COLORS[i % REPORT_COLORS.length]);
    const config: ChartConfiguration<'bar' | 'line' | 'doughnut'> = {
      type: kind,
      data: {
        labels: data.map((point) => t(point.name)),
        datasets: [
          {
            label: t(valueLabel),
            data: data.map((point) => point.value),
            backgroundColor: kind === 'line' ? '#fffdf8' : colors,
            borderColor: kind === 'doughnut' ? '#fffdf8' : '#1e3557',
            borderWidth: kind === 'bar' ? 0 : 2,
            borderRadius: kind === 'bar' ? 4 : 0,
            maxBarThickness: expanded ? 96 : 32,
            pointRadius: 4,
            tension: 0.15,
          },
        ],
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        animation: window.matchMedia('(prefers-reduced-motion: reduce)').matches
          ? false
          : { duration: 350 },
        plugins: {
          legend: {
            display: kind === 'doughnut',
            position: 'bottom',
            labels: {
              usePointStyle: true,
              boxWidth: 6,
              padding: 14,
              color: '#788596',
              font: { size: 10 },
            },
          },
          tooltip: { enabled: true },
        },
        ...(kind === 'doughnut'
          ? { cutout: '64%' }
          : {
              scales: {
                x: {
                  grid: { display: false },
                  border: { display: false },
                  ticks: { color: '#7c8287', font: { size: expanded ? 12 : 10 }, maxRotation: 0 },
                },
                y: {
                  beginAtZero: true,
                  border: { display: false },
                  grid: { color: '#efeee9' },
                  ticks: { color: '#7c8287', font: { size: expanded ? 12 : 10 }, maxTicksLimit: 6 },
                },
              },
            }),
      },
    };
    const chart = new Chart(canvas.current, config);
    return () => chart.destroy();
  }, [data, kind, title, valueLabel, expanded, t]);
  return (
    <div className={'report-card chartjs-report-card' + (expanded ? ' report-chart-expanded' : '')}>
      <div className="report-title">
        <h3>{label}</h3>
        {sample && <span>{t('샘플 통계')}</span>}
      </div>
      {data.length ? (
        <div className="chartjs-canvas-wrap">
          <canvas ref={canvas} role="img" aria-label={label} />
        </div>
      ) : (
        <p className="report-no-data">{t('데이터 수집 중')}</p>
      )}
      <table className="sr-only">
        <caption>{label}</caption>
        <tbody>
          {data.map((point, i) => (
            <tr key={i}>
              <th scope="row">{t(point.name)}</th>
              <td>{point.value}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
