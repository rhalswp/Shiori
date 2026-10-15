import { selectedIds } from '@/api/adapters';
import { errorMessage } from '@/api/http';
import { validBirthYear, validPassword } from '@/api/policies';
import { authApi } from '@/api/services';
import { BookCard, ChipGroup, Choice } from '@/components/shiori';
import { InputOTP, InputOTPGroup, InputOTPSlot } from '@/components/ui/input-otp';
import { Progress } from '@/components/ui/progress';
import { translateContent, useLanguage } from '@/i18n/LanguageProvider';
import { useApp, useCatalog } from '@/state/AppContext';
import { ArrowLeft, ArrowRight } from 'lucide-react';
import { useEffect, useState } from 'react';

export function Auth({ mode }: { mode: 'login' | 'signup' }) {
  const { BOOKS, GENRES, MOODS } = useCatalog();

  const { t } = useLanguage();
  const a = useApp(),
    [step, setStep] = useState(1),
    [email, setEmail] = useState(a.backend ? '' : 'shiori@example.com'),
    [password, setPassword] = useState(a.backend ? '' : 'Shiori123!'),
    [repeat, setRepeat] = useState(a.backend ? '' : 'Shiori123!'),
    [name, setName] = useState(a.backend ? '' : '새로운책갈피'),
    [gender, setGender] = useState('미공개'),
    [year, setYear] = useState('2000'),
    [code, setCode] = useState(''),
    [sent, setSent] = useState(false),
    [verified, setVerified] = useState(false),
    [time, setTime] = useState(0),
    [genres, setGenres] = useState<string[]>(a.backend ? [GENRES[0]].filter(Boolean) : ['소설']),
    [emotions, setEmotions] = useState<string[]>(
      a.backend ? [MOODS[0]].filter(Boolean) : ['감동적임'],
    ),
    [goal, setGoal] = useState('10'),
    [error, setError] = useState(''),
    [busy, setBusy] = useState(false),
    [cooldown, setCooldown] = useState(0),
    [verifiedAt, setVerifiedAt] = useState(0);
  useEffect(() => {
    if (!time) return;
    const t = setTimeout(() => setTime(time - 1), 1000);
    return () => clearTimeout(t);
  }, [time]);
  useEffect(() => {
    if (!cooldown) return;
    const timer = setTimeout(() => setCooldown((v) => v - 1), 1000);
    return () => clearTimeout(timer);
  }, [cooldown]);
  async function login() {
    if (busy) return;
    if (
      !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email) ||
      !(a.backend ? password.trim() : password.length >= 8)
    ) {
      setError('이메일과 비밀번호를 확인해주세요.');
      return;
    }
    setBusy(true);
    setError('');
    try {
      if (a.backend) await a.backend.login(email, password);
      else a.setAuth(true);
      a.nav(a.returnTo === '/login' ? '/' : a.returnTo);
      if (!a.backend) a.notify('샘플 계정으로 들어왔어요. 마음에 드는 기록을 남겨보세요.');
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setBusy(false);
    }
  }
  const toggle = (arr: string[], value: string, set: (v: string[]) => void) =>
    set(arr.includes(value) ? arr.filter((x) => x !== value) : [...arr, value]);
  async function sendEmail() {
    if (busy || cooldown) return;
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
      setError('이메일 형식을 확인해주세요.');
      return;
    }
    setBusy(true);
    setError('');
    try {
      const expires = a.backend ? (await authApi.sendEmail(email)).expiresIn : 300;
      setTime(expires);
      setCooldown(60);
      setSent(true);
      setVerified(false);
      setVerifiedAt(0);
      setCode('');
      a.notify(
        a.backend
          ? '인증번호를 보냈어요.'
          : '샘플 인증코드: 123456 · 실제 이메일은 발송되지 않아요.',
      );
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setBusy(false);
    }
  }
  async function verifyEmail() {
    if (busy) return;
    if (!/^\d{6}$/.test(code) || time <= 0) {
      setError('인증번호가 만료되었거나 형식이 맞지 않아요.');
      return;
    }
    setBusy(true);
    setError('');
    try {
      const ok = a.backend ? (await authApi.verifyEmail(email, code)).verified : code === '123456';
      if (!ok) throw Error('인증번호가 일치하지 않습니다.');
      setVerified(true);
      setVerifiedAt(Date.now());
      a.notify('이메일 인증을 완료했어요.');
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setBusy(false);
    }
  }
  async function next() {
    if (busy) return;
    setError('');
    if (step === 1) {
      if (!verified || (a.backend && Date.now() - verifiedAt > 600000)) {
        setVerified(false);
        setError('이메일 인증을 완료해주세요.');
        return;
      }
      if (!validPassword(password) || password !== repeat) {
        setError('비밀번호는 영문·숫자·특수문자 8–20자로, 확인 값과 같아야 해요.');
        return;
      }
    }
    if (step === 2) {
      if (name.length < 2 || name.length > 20 || !validBirthYear(Number(year))) {
        setError('닉네임과 출생 연도를 확인해주세요.');
        return;
      }
      if (a.backend) {
        setBusy(true);
        try {
          const check = await authApi.checkNickname(name);
          if (!check.available) {
            setError(check.message);
            return;
          }
        } catch (e) {
          setError(errorMessage(e));
          return;
        } finally {
          setBusy(false);
        }
      } else if (a.reviews.some((r) => r.author === name)) {
        setError('이미 사용 중인 닉네임이에요.');
        return;
      }
    }
    if (step === 3) {
      if (
        !genres.length ||
        !emotions.length ||
        !Number.isInteger(Number(goal)) ||
        Number(goal) < 1 ||
        Number(goal) > 99
      ) {
        setError('취향을 하나 이상 선택하고 목표를 1–99권으로 정해주세요.');
        return;
      }
      setBusy(true);
      try {
        if (a.backend)
          await a.backend.signup({
            email,
            password,
            nickname: name,
            birthYear: Number(year),
            gender: gender === '남성' ? 'MALE' : gender === '여성' ? 'FEMALE' : 'NONE',
            genreIds: selectedIds(genres, a.backend.genres),
            emotionIds: selectedIds(emotions, a.backend.emotions),
            monthlyGoal: Number(goal),
          });
        else {
          a.setProfile((v) => ({ ...v, name, genres, emotions, goal: Number(goal) }));
          a.setAuth(true);
        }
        a.nav('/mypage');
      } catch (e) {
        setError(errorMessage(e));
      } finally {
        setBusy(false);
      }
      return;
    }
    setStep(step + 1);
  }
  return (
    <div className="auth-layout" data-auth-mode={mode}>
      <section className="auth-story">
        <p className="eyebrow">A PLACE FOR YOUR STORIES</p>
        <h1>
          {t('\uCC45 \uC0AC\uC774\uC5D0')}
          <br />
          {t('\uB9C8\uC74C\uC744 \uAF42\uB2E4.')}
        </h1>
        <p>
          {t('\uD55C \uAD8C\uC758 \uCC45\uC774 \uB05D\uB098\uBA74,')}
          <br />
          {t('\uB2F9\uC2E0\uB9CC\uC758 \uC774\uC57C\uAE30\uAC00 \uC2DC\uC791\uB3FC\uC694.')}
        </p>
        <div className="auth-book">
          <div>{BOOKS[0] && <BookCard book={BOOKS[0]} />}</div>
        </div>
        <small>
          {t(
            '\uCC45, \uB9AC\uBDF0, \uBB38\uC7A5\uC73C\uB85C \uC774\uC5B4\uC9C0\uB294 \uB098\uC758 \uB3C5\uC11C \uAE30\uB85D.',
          )}
        </small>
      </section>
      <section className="auth-form">
        <button className="back-link" onClick={() => a.nav('/')}>
          <ArrowLeft size={15} />
          {t('\uD648\uC73C\uB85C')}
        </button>
        <p className="eyebrow">
          {translateContent(mode === 'login' ? 'WELCOME BACK' : 'START YOUR READING JOURNEY', t)}
        </p>
        <h2>
          {translateContent(
            mode === 'login'
              ? '다시 만나 반가워요'
              : step === 1
                ? '나의 책갈피를 시작해요'
                : step === 2
                  ? '어떤 이름으로 만날까요?'
                  : '당신의 취향을 알려주세요',
            t,
          )}
        </h2>
        <p className="muted">
          {translateContent(
            mode === 'login' ? '오늘은 어떤 이야기를 남겨볼까요?' : `가입 단계 ${step} / 3`,
            t,
          )}
        </p>
        {translateContent(
          mode === 'signup' && <Progress className="signup-progress" value={(step / 3) * 100} />,
          t,
        )}
        <p className="sample-note">
          {t(
            a.backend
              ? '이메일과 비밀번호로 로그인해주세요.'
              : '\uB514\uC790\uC778 \uBBF8\uB9AC\uBCF4\uAE30 \u00B7 \uC0D8\uD50C \uACC4\uC815\uC73C\uB85C \uD654\uBA74\uC744 \uCCB4\uD5D8\uD560 \uC218 \uC788\uC5B4\uC694.',
          )}
        </p>
        {translateContent(
          (mode === 'login' || step === 1) && (
            <>
              <label className="field">
                {t('\uC774\uBA54\uC77C')}
                <div className="inline-input">
                  <input
                    type="email"
                    autoComplete="off"
                    value={email}
                    onChange={(e) => {
                      setEmail(e.target.value);
                      setVerified(false);
                      setVerifiedAt(0);
                      setSent(false);
                      setTime(0);
                    }}
                  />
                  {translateContent(
                    mode === 'signup' && (
                      <button
                        className="secondary"
                        disabled={busy || cooldown > 0}
                        onClick={sendEmail}
                      >
                        {translateContent(sent ? '재전송' : '인증 요청', t)}
                      </button>
                    ),
                    t,
                  )}
                </div>
              </label>
              {translateContent(
                mode === 'signup' && sent && (
                  <div className="verification">
                    <div>
                      <InputOTP
                        maxLength={6}
                        value={code}
                        onChange={setCode}
                        aria-label={t('\uC774\uBA54\uC77C \uC778\uC99D\uCF54\uB4DC')}
                      >
                        <InputOTPGroup>
                          {translateContent(
                            [0, 1, 2, 3, 4, 5].map((i) => <InputOTPSlot key={i} index={i} />),
                            t,
                          )}
                        </InputOTPGroup>
                      </InputOTP>
                      <button
                        className="secondary"
                        disabled={verified || busy}
                        onClick={verifyEmail}
                      >
                        {translateContent(verified ? '인증 완료' : '확인', t)}
                      </button>
                    </div>
                    <p className="field-help">
                      {translateContent(
                        verified
                          ? '인증 완료 · 다음 단계로 진행하세요.'
                          : `${Math.floor(time / 60)}:${String(time % 60).padStart(2, '0')} ` +
                              (a.backend ? '남음' : '남음 · 샘플 코드 123456'),
                        t,
                      )}
                    </p>
                  </div>
                ),
                t,
              )}
              <label className="field">
                {t('\uBE44\uBC00\uBC88\uD638')}
                <input
                  type="password"
                  value={password}
                  autoComplete="off"
                  onChange={(e) => setPassword(e.target.value)}
                />
              </label>
              {translateContent(
                mode === 'signup' && (
                  <>
                    <p className="field-help">
                      {t(
                        '\uC601\uBB38 \u00B7 \uC22B\uC790 \u00B7 \uD2B9\uC218\uBB38\uC790 \uD3EC\uD568, 8\u201320\uC790',
                      )}
                    </p>
                    <label className="field">
                      {t('\uBE44\uBC00\uBC88\uD638 \uD655\uC778')}
                      <input
                        type="password"
                        value={repeat}
                        autoComplete="off"
                        onChange={(e) => setRepeat(e.target.value)}
                      />
                    </label>
                  </>
                ),
                t,
              )}
            </>
          ),
          t,
        )}
        {translateContent(
          mode === 'signup' && step === 2 && (
            <>
              <label className="field">
                {t('\uB2C9\uB124\uC784')}
                <input value={name} maxLength={20} onChange={(e) => setName(e.target.value)} />
              </label>
              <p className="field-help">
                {t(
                  '2\u201320\uC790 \u00B7 \uACF5\uAC1C \uB9AC\uBDF0\uC5D0 \uD45C\uC2DC\uB418\uB294 \uC774\uB984\uC774\uC5D0\uC694.',
                )}
              </p>
              <label className="field">
                {t('\uC131\uBCC4')}
                <Choice
                  value={gender}
                  onChange={setGender}
                  label={t('\uC131\uBCC4')}
                  options={['미공개', '여성', '남성']}
                />
              </label>
              <label className="field">
                {t('\uCD9C\uC0DD \uC5F0\uB3C4')}
                <Choice
                  label={t('\uCD9C\uC0DD \uC5F0\uB3C4')}
                  value={year}
                  onChange={setYear}
                  options={Array.from({ length: 85 }, (_, i) =>
                    String(new Date().getFullYear() - 15 - i),
                  )}
                />
              </label>
              <p className="field-help">
                {t(
                  '\uCD9C\uC0DD \uC5F0\uB3C4\uC640 \uC131\uBCC4\uC740 \uB2E4\uB978 \uC0AC\uC6A9\uC790\uC5D0\uAC8C \uACF5\uAC1C\uB418\uC9C0 \uC54A\uC544\uC694.',
                )}
              </p>
            </>
          ),
          t,
        )}
        {translateContent(
          mode === 'signup' && step === 3 && (
            <>
              <label className="field">{t('\uC88B\uC544\uD558\uB294 \uC7A5\uB974')}</label>
              <ChipGroup
                values={GENRES}
                selected={genres}
                onToggle={(s) => toggle(genres, s, setGenres)}
              />
              <label className="field">
                {t('\uCC45\uC5D0\uC11C \uB9CC\uB098\uACE0 \uC2F6\uC740 \uAC10\uC815')}
              </label>
              <ChipGroup
                values={MOODS}
                selected={emotions}
                onToggle={(s) => toggle(emotions, s, setEmotions)}
              />
              <label className="field">
                {t('\uD55C \uB2EC \uB3C5\uC11C \uBAA9\uD45C')}
                <input
                  type="number"
                  min={1}
                  max={99}
                  value={goal}
                  onChange={(e) => setGoal(e.target.value)}
                />
              </label>
            </>
          ),
          t,
        )}
        {translateContent(
          error && (
            <p className="error" role="alert">
              {translateContent(error, t)}
            </p>
          ),
          t,
        )}
        {translateContent(
          mode === 'login' ? (
            <>
              <button className="primary auth-submit" disabled={busy} onClick={login}>
                {t(a.backend ? '로그인' : '샘플 계정으로 로그인')}
                <ArrowRight size={17} />
              </button>
              <div className="auth-switch">
                {t('\uCC98\uC74C \uC624\uC168\uB098\uC694? ')}
                <button onClick={() => a.nav('/signup')}>{t('\uD68C\uC6D0\uAC00\uC785')}</button>
              </div>
            </>
          ) : (
            <>
              <div className="auth-step-buttons">
                {translateContent(
                  step > 1 && (
                    <button className="secondary" onClick={() => setStep(step - 1)}>
                      {t('\uC774\uC804')}
                    </button>
                  ),
                  t,
                )}
                <button className="primary" disabled={busy} onClick={next}>
                  {translateContent(step === 3 ? '가입 완료' : '다음', t)}
                  <ArrowRight size={17} />
                </button>
              </div>
              <div className="auth-switch">
                {t('\uC774\uBBF8 \uAE30\uB85D\uC744 \uB0A8\uAE30\uACE0 \uC788\uB098\uC694? ')}
                <button onClick={() => a.nav('/login')}>{t('\uB85C\uADF8\uC778')}</button>
              </div>
            </>
          ),
          t,
        )}
      </section>
    </div>
  );
}
