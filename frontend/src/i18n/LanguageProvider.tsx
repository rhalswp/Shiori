import { JA } from '@/i18n/translations';
import { createContext, useContext, useEffect, useState, type ReactNode } from 'react';
export type Language = 'ko' | 'ja';
export type Translator = <T>(value: T) => T;
const LanguageContext = createContext<{
  language: Language;
  setLanguage: (v: Language) => void;
  t: Translator;
}>({ language: 'ko', setLanguage: () => {}, t: (v) => v });
export function translateString(value: string, language: Language): string {
  if (language === 'ko') return value;
  const trimmed = value.trim(),
    exact = JA[trimmed];
  if (exact) return value.replace(trimmed, exact);
  // Translate explicit UI formats while leaving usernames and user text intact.
  const countTab = trimmed.match(
    /^(도서|리뷰|문장|사용자|해시태그|저장한 리뷰|읽고 싶은 책|읽은 책) \((\d+)\)$/,
  );
  if (countTab) return `${JA[countTab[1]] || countTab[1]} (${countTab[2]})`;
  const search = trimmed.match(/^“(.*)” 검색 결과$/);
  if (search) return `「${search[1]}」の検索結果`;
  const summary = trimmed.match(/^도서 (\d+) · 리뷰 (\d+) · 사용자 (\d+) · 해시태그 (\d+)$/);
  if (summary)
    return `書籍 ${summary[1]} · レビュー ${summary[2]} · ユーザー ${summary[3]} · ハッシュタグ ${summary[4]}`;
  const reply = trimmed.match(/^@(.*) 님에게 답글$/);
  if (reply) return `@${reply[1]} に返信`;
  const step = trimmed.match(/^가입 단계 (\d+) \/ 3$/);
  if (step) return `登録ステップ ${step[1]} / 3`;
  const timer = trimmed.match(/^(\d+:\d{2}) 남음 · 샘플 코드 123456$/);
  if (timer) return `残り ${timer[1]} · サンプルコード 123456`;
  const formats: [RegExp, string][] = [
    [/^(\d+)번째 추천$/, 'おすすめ $1'],
    [/^(\d+)권$/, '$1冊'],
    [/^(\d+)위$/, '$1位'],
    [/^(\d+)점$/, '$1点'],
    [/^(\d+)쪽$/, '$1ページ'],
    [/^(\d+)월$/, '$1月'],
    [/^(\d+)대(\+?)$/, '$1代$2'],
    [/^(\d+)분 전$/, '$1分前'],
    [/^(\d+)시간 전$/, '$1時間前'],
    [/^(\d+)일 전$/, '$1日前'],
  ];
  for (const [pattern, replacement] of formats)
    if (pattern.test(trimmed)) return value.replace(trimmed, trimmed.replace(pattern, replacement));
  return value;
}
export function translateContent<T>(value: T, t: Translator): T {
  if (typeof value === 'string') return t(value);
  if (Array.isArray(value)) return value.map((v) => translateContent(v, t)) as T;
  return value;
}
export function LanguageProvider({ children }: { children: ReactNode }) {
  const [language, setLanguageState] = useState<Language>('ko');
  useEffect(() => {
    try {
      if (localStorage.getItem('shiori-language') === 'ja') setLanguageState('ja');
    } catch {}
  }, []);
  useEffect(() => {
    document.documentElement.lang = language;
  }, [language]);
  const setLanguage = (v: Language) => {
    setLanguageState(v);
    try {
      localStorage.setItem('shiori-language', v);
    } catch {}
  };
  const t: Translator = (value) =>
    (typeof value === 'string' ? translateString(value, language) : value) as typeof value;
  return (
    <LanguageContext.Provider value={{ language, setLanguage, t }}>
      {children}
    </LanguageContext.Provider>
  );
}
export const useLanguage = () => useContext(LanguageContext);
