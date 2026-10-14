import { errorMessage } from '@/api/http';
import { validPassword } from '@/api/policies';
import { authApi,usersApi } from '@/api/services';
import { Avatar,ChipGroup,Heading,TabBar } from '@/components/shiori';
import { Switch } from '@/components/ui/switch';
import { translateContent,useLanguage } from '@/i18n/LanguageProvider';
import { useApp,useCatalog } from '@/state/AppContext';
import { Camera,Check } from 'lucide-react';
import { useEffect,useRef,useState } from 'react';
import { Auth } from './AuthPage';
export function Settings() {
  const { GENRES, MOODS } = useCatalog();

  const { t } = useLanguage();
  const a = useApp(),
    [form, setForm] = useState(a.profile),
    [section, setSection] = useState('profile'),
    [notice, setNotice] = useState([true, true, true, true, true]),
    [error, setError] = useState(''),
    [checked, setChecked] = useState(false),
    [busy, setBusy] = useState(false),
    [current, setCurrent] = useState(''),
    [password, setPassword] = useState(''),
    [repeat, setRepeat] = useState(''),
    file = useRef<HTMLInputElement>(null);
  useEffect(() => {
    if (a.route.endsWith('#goal')) document.getElementById('goal')?.scrollIntoView();
  }, [a.route]);
  useEffect(() => {
    const n = a.backend?.settings;
    if (n)
      setNotice([
        n.likeEnabled,
        n.commentEnabled,
        n.replyEnabled,
        n.followEnabled,
        n.newReviewEnabled,
      ]);
  }, [a.backend?.settings]);
  if (!a.auth) return <Auth mode="login" />;
  const save = async () => {
    if (busy) return;
    if (form.name.trim().length < 2 || form.name.length > 20) {
      setError('닉네임은 2–20자로 입력해주세요.');
      return;
    }
    if (!checked && form.name !== a.profile.name) {
      setError('닉네임 중복을 확인해주세요.');
      return;
    }
    if (
      !form.genres.length ||
      !form.emotions.length ||
      !Number.isInteger(form.goal) ||
      form.goal < 1 ||
      form.goal > 99
    ) {
      setError('장르·감정은 하나 이상, 목표는 1–99권으로 선택해주세요.');
      return;
    }
    if (a.backend) {
      setBusy(true);
      setError('');
      try {
        await a.backend.updateProfile({ ...form, name: form.name.trim() });
        a.notify('프로필과 취향을 저장했어요.');
      } catch (e) {
        setError(errorMessage(e));
      } finally {
        setBusy(false);
      }
      return;
    }
    a.setProfile({ ...form, name: form.name.trim() });
    a.setReviews((rs) => rs.map((r) => (r.mine ? { ...r, author: form.name.trim() } : r)));
    a.notify('프로필과 취향을 저장했어요.');
    setError('');
  };
  const choose = (key: 'genres' | 'emotions', s: string) =>
    setForm((v) => ({
      ...v,
      [key]: v[key].includes(s) ? v[key].filter((x) => x !== s) : [...v[key], s],
    }));
  return (
    <>
      <Heading
        eyebrow="MAKE SHIORI YOURS"
        title={t('\uB098\uC758 \uCDE8\uD5A5\uC744 \uAC00\uAFB8\uB294 \uACF3')}
        description={t(
          '\uC791\uC740 \uC124\uC815\uC73C\uB85C \uB354 \uD3B8\uC548\uD55C \uB3C5\uC11C \uAE30\uB85D\uC744 \uB9CC\uB4E4\uC5B4\uC694.',
        )}
      />
      <div className="settings-layout">
        <aside className="settings-nav">
          <TabBar
            value={section}
            onChange={(v) => {
              setSection(v);
              document.getElementById(v)?.scrollIntoView({ behavior: 'smooth', block: 'start' });
            }}
            items={[
              { value: 'profile', label: '프로필' },
              { value: 'taste', label: '독서 취향' },
              { value: 'goal', label: '독서 목표' },
              { value: 'notifications', label: '알림 설정' },
              { value: 'security', label: '계정 관리' },
            ]}
          />
        </aside>
        <div className="settings-content">
          <section id="profile" className="settings-section">
            <p className="eyebrow">PROFILE</p>
            <h2>{t('\uB098\uB97C \uC18C\uAC1C\uD574\uC694')}</h2>
            <div className="avatar-edit">
              <Avatar name={form.name} image={form.image} size="profile" />
              <div>
                <button disabled={busy} className="secondary" onClick={() => file.current?.click()}>
                  <Camera size={16} />
                  {t('\uC0AC\uC9C4 \uBCC0\uACBD')}
                </button>
                <button
                  disabled={busy}
                  className="text-button"
                  hidden={!!a.backend}
                  onClick={() => setForm((v) => ({ ...v, image: '' }))}
                >
                  {t('\uAE30\uBCF8 \uC774\uBBF8\uC9C0')}
                </button>
                <p className="field-help">{t('JPG \u00B7 PNG \u00B7 WebP, 5MB \uC774\uD558')}</p>
              </div>
            </div>
            <input
              disabled={busy}
              ref={file}
              className="sr-only"
              type="file"
              accept="image/jpeg,image/png,image/webp"
              onChange={async (e) => {
                const f = e.target.files?.[0];
                if (!f) return;
                if (
                  f.size > 5 * 1024 * 1024 ||
                  !['image/jpeg', 'image/png', 'image/webp'].includes(f.type)
                ) {
                  setError('5MB 이하의 JPG, PNG, WebP 이미지를 선택해주세요.');
                  return;
                }
                if (a.backend) {
                  setBusy(true);
                  setError('');
                  try {
                    const r = await usersApi.uploadImage(f);
                    setForm((v) => ({ ...v, image: r.profileImageUrl ?? '' }));
                    await a.backend.refreshProfile();
                    a.notify('프로필 사진을 저장했어요.');
                  } catch (e) {
                    setError(errorMessage(e));
                  } finally {
                    setBusy(false);
                  }
                  return;
                }
                setForm((v) => ({ ...v, image: URL.createObjectURL(f) }));
              }}
            />
            <label className="field">
              {t('\uB2C9\uB124\uC784')}
              <div className="inline-input">
                <input
                  disabled={busy}
                  value={form.name}
                  maxLength={20}
                  onChange={(e) => {
                    setForm((v) => ({ ...v, name: e.target.value }));
                    setChecked(false);
                  }}
                />
                <button
                  disabled={busy}
                  className="secondary"
                  onClick={async () => {
                    if (form.name.length < 2) {
                      setError('닉네임을 2자 이상 입력해주세요.');
                      return;
                    }
                    if (a.backend) {
                      setBusy(true);
                      setError('');
                      try {
                        const r = await authApi.checkNickname(form.name, true);
                        setChecked(r.available);
                        if (!r.available) setError(r.message);
                        else a.notify('사용할 수 있는 닉네임이에요.');
                      } catch (e) {
                        setError(errorMessage(e));
                      } finally {
                        setBusy(false);
                      }
                      return;
                    }
                    if (a.reviews.some((r) => !r.mine && r.author === form.name)) {
                      setError('이미 사용 중인 닉네임이에요.');
                      return;
                    }
                    setChecked(true);
                    setError('');
                    a.notify('사용할 수 있는 닉네임이에요.');
                  }}
                >
                  {translateContent(checked ? '확인 완료' : '중복 확인', t)}
                </button>
              </div>
            </label>
            <label className="field">
              {t('\uC18C\uAC1C ')}
              <span className="counter">{translateContent(form.bio.length, t)}/100</span>
              <textarea
                disabled={busy}
                maxLength={100}
                value={form.bio}
                onChange={(e) => setForm((v) => ({ ...v, bio: e.target.value }))}
              />
            </label>
            <label className="field">
              {t('\uC774\uBA54\uC77C')}
              <input value={a.backend ? (form.email ?? '') : 'shiori@example.com'} readOnly />
              <span className="field-help">
                {t(
                  a.backend
                    ? '이메일은 수정할 수 없어요.'
                    : '\uC0D8\uD50C \uACC4\uC815 \u00B7 \uC774\uBA54\uC77C\uC740 \uC218\uC815\uD560 \uC218 \uC5C6\uC5B4\uC694.',
                )}
              </span>
            </label>
          </section>
          <section id="taste" className="settings-section">
            <p className="eyebrow">READING PREFERENCES</p>
            <h2>
              {t('\uCDE8\uD5A5\uC774 \uB2FF\uB294 \uC774\uC57C\uAE30\uB97C \uCC3E\uC544\uC694')}
            </h2>
            <label className="field">{t('\uC88B\uC544\uD558\uB294 \uC7A5\uB974')}</label>
            <ChipGroup
              values={GENRES}
              selected={form.genres}
              onToggle={(s) => choose('genres', s)}
            />
            <label className="field">
              {t('\uCC45\uC5D0\uC11C \uB9CC\uB098\uACE0 \uC2F6\uC740 \uAC10\uC815')}
            </label>
            <ChipGroup
              values={MOODS}
              selected={form.emotions}
              onToggle={(s) => choose('emotions', s)}
            />
            <p className="field-help">
              {t(
                '\uAC01\uAC01 \uD558\uB098 \uC774\uC0C1 \uC120\uD0DD\uD574\uC8FC\uC138\uC694. \uC5EC\uB7EC \uAC1C\uB97C \uACE8\uB77C\uB3C4 \uC88B\uC544\uC694.',
              )}
            </p>
          </section>
          <section id="goal" className="settings-section">
            <p className="eyebrow">MONTHLY READING GOAL</p>
            <h2>{t('\uC774\uBC88 \uB2EC, \uB098\uC758 \uC791\uC740 \uC57D\uC18D')}</h2>
            <p className="muted">
              {t(
                '\uB0B4 \uC18D\uB3C4\uC5D0 \uB9DE\uAC8C \uB3C5\uC11C \uBAA9\uD45C\uB97C \uC815\uD574\uBCF4\uC138\uC694.',
              )}
            </p>
            <label className="field goal-input">
              {t('\uC6D4\uAC04 \uBAA9\uD45C ')}
              <span>
                <input
                  disabled={busy}
                  type="number"
                  min={1}
                  max={99}
                  value={form.goal}
                  onChange={(e) => setForm((v) => ({ ...v, goal: Number(e.target.value) }))}
                />
                {t('\uAD8C')}
              </span>
            </label>
            <p className="field-help">
              {t(
                '1\u201399\uAD8C \u00B7 \uC77D\uC740 \uCC45 \uAE30\uB85D\uC774 \uBAA9\uD45C \uB2EC\uC131\uC5D0 \uBC18\uC601\uB3FC\uC694.',
              )}
            </p>
          </section>
          <div className="settings-save">
            {translateContent(
              error && (
                <p className="error" role="alert">
                  {translateContent(error, t)}
                </p>
              ),
              t,
            )}
            <button disabled={busy} className="primary" onClick={save}>
              {t('\uBCC0\uACBD\uC0AC\uD56D \uC800\uC7A5')}
              <Check size={17} />
            </button>
          </div>
          <section id="notifications" className="settings-section">
            <p className="eyebrow">NOTIFICATIONS</p>
            <h2>{t('\uBC1B\uACE0 \uC2F6\uC740 \uC18C\uC2DD\uB9CC')}</h2>
            {translateContent(
              [
                '내 리뷰의 좋아요',
                '내 리뷰의 댓글',
                '내 댓글의 답글',
                '새로운 팔로워',
                '팔로잉한 독자의 새 리뷰',
              ].map((s, i) => (
                <div className="setting-toggle" key={s}>
                  <div>
                    <b>{translateContent(s, t)}</b>
                    <p>
                      {t(
                        '\uB0B4 \uAE30\uB85D\uACFC \uC774\uC5B4\uC9C0\uB294 \uC18C\uC2DD\uC744 \uC54C\uB824\uC918\uC694.',
                      )}
                    </p>
                  </div>
                  <Switch
                    aria-label={t(s)}
                    checked={notice[i]}
                    disabled={busy || (!!a.backend && !a.backend.settings)}
                    onCheckedChange={async (v) => {
                      if (a.backend) {
                        setBusy(true);
                        setError('');
                        try {
                          const key = [
                            'likeEnabled',
                            'commentEnabled',
                            'replyEnabled',
                            'followEnabled',
                            'newReviewEnabled',
                          ][i];
                          await a.backend.updateSettings({ [key]: v });
                          a.notify('알림 설정을 변경했어요.');
                        } catch (e) {
                          setError(errorMessage(e));
                        } finally {
                          setBusy(false);
                        }
                        return;
                      }
                      setNotice((ns) => ns.map((x, n) => (n === i ? v : x)));
                      a.notify('알림 설정을 변경했어요.');
                    }}
                  />
                </div>
              )),
              t,
            )}
          </section>
          <section id="security" className="settings-section">
            <p className="eyebrow">ACCOUNT</p>
            <h2>{t('\uACC4\uC815 \uAD00\uB9AC')}</h2>
            <p className="muted">
              {t(
                a.backend
                  ? '현재 비밀번호를 확인한 후 변경할 수 있어요.'
                  : '\uC0D8\uD50C \uACC4\uC815\uC73C\uB85C \uBE44\uBC00\uBC88\uD638 \uBCC0\uACBD \uD750\uB984\uC744 \uD655\uC778\uD574\uBCF4\uC138\uC694.',
              )}
            </p>
            <label className="field">
              {t('\uD604\uC7AC \uBE44\uBC00\uBC88\uD638')}
              <input
                disabled={busy}
                type="password"
                autoComplete="off"
                placeholder={t(a.backend ? '현재 비밀번호' : '\uC0D8\uD50C: Shiori123!')}
                value={current}
                onChange={(e) => setCurrent(e.target.value)}
              />
            </label>
            <label className="field">
              {t('\uC0C8 \uBE44\uBC00\uBC88\uD638')}
              <input
                disabled={busy}
                type="password"
                autoComplete="off"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
              />
            </label>
            <p className="field-help">
              {t(
                '8\u201320\uC790 \u00B7 \uC601\uBB38, \uC22B\uC790, \uD2B9\uC218\uBB38\uC790 \uD3EC\uD568',
              )}
            </p>
            <label className="field">
              {t('\uC0C8 \uBE44\uBC00\uBC88\uD638 \uD655\uC778')}
              <input
                disabled={busy}
                type="password"
                autoComplete="off"
                value={repeat}
                onChange={(e) => setRepeat(e.target.value)}
              />
            </label>
            <button
              disabled={busy}
              className="secondary"
              onClick={async () => {
                if (a.backend) {
                  if (!current || !validPassword(password) || password !== repeat) {
                    setError('비밀번호 형식과 확인 값이 맞는지 확인해주세요.');
                    return;
                  }
                  setBusy(true);
                  setError('');
                  try {
                    await usersApi.password({ currentPassword: current, newPassword: password });
                    setCurrent('');
                    setPassword('');
                    setRepeat('');
                    a.notify('비밀번호를 변경했어요.');
                  } catch (e) {
                    setError(errorMessage(e));
                  } finally {
                    setBusy(false);
                  }
                  return;
                }
                if (current !== 'Shiori123!') {
                  setError('샘플 현재 비밀번호는 Shiori123! 입니다.');
                  return;
                }
                if (
                  !/^(?=.*[A-Za-z])(?=.*\d)(?=.*[^A-Za-z0-9]).{8,20}$/.test(password) ||
                  repeat !== password
                ) {
                  setError('비밀번호 형식과 확인 값이 맞는지 확인해주세요.');
                  return;
                }
                setCurrent('');
                setPassword('');
                setRepeat('');
                setError('');
                a.notify('비밀번호 변경 화면을 확인했어요. 실제 계정은 변경되지 않아요.');
              }}
            >
              {t('\uBE44\uBC00\uBC88\uD638 \uBCC0\uACBD')}
            </button>
            <div className="withdraw">
              <p>{t('\uAE30\uB85D\uC744 \uC815\uB9AC\uD558\uACE0 \uC2F6\uB2E4\uBA74')}</p>
              <button
                disabled={busy}
                className="text-button danger"
                onClick={() =>
                  a.backend
                    ? a.confirm(
                        '회원 탈퇴할까요?',
                        '계정과 작성한 기록을 복구할 수 없어요.',
                        () => {
                          setBusy(true);
                          void usersApi
                            .remove()
                            .then(() => {
                              a.setAuth(false);
                              a.nav('/');
                              a.notify('회원 탈퇴를 완료했어요.');
                            })
                            .catch((e) => setError(errorMessage(e)))
                            .finally(() => setBusy(false));
                        },
                      )
                    : a.confirm(
                        '샘플 계정에서 탈퇴할까요?',
                        '이 화면 체험에서는 로그아웃하며, 실제 계정이나 원본 자료는 변경되지 않습니다.',
                        () => {
                          a.setAuth(false);
                          a.nav('/');
                          a.notify('샘플 탈퇴 흐름을 마쳤어요.');
                        },
                      )
                }
              >
                {t('\uD68C\uC6D0 \uD0C8\uD1F4')}
              </button>
            </div>
          </section>
        </div>
      </div>
    </>
  );
}
