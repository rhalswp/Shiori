import { Component,type ErrorInfo,type ReactNode } from 'react';

/** Stops a failed screen from leaving the entire application blank. */
export class ErrorBoundary extends Component<{ children: ReactNode }, { failed: boolean }> {
  state = { failed: false };

  static getDerivedStateFromError() {
    return { failed: true };
  }

  componentDidCatch(error: Error, info: ErrorInfo) {
    console.error('Shiori screen error', error, info.componentStack);
  }

  render() {
    if (!this.state.failed) return this.props.children;
    const japanese = document.documentElement.lang === 'ja';
    return (
      <main className="main-container" role="alert">
        <section className="empty-state">
          <h1>{japanese ? '画面を表示できませんでした' : '화면을 불러오지 못했어요'}</h1>
          <p>{japanese ? 'もう一度読み込んでください。' : '다시 불러온 후 이용해주세요.'}</p>
          <button className="primary" onClick={() => window.location.reload()}>
            {japanese ? '再読み込み' : '다시 불러오기'}
          </button>
        </section>
      </main>
    );
  }
}
