import { Avatar, EmptyState, Pages, ReviewCard, SectionHead } from '@/components/shiori';
import { Report, DemoReportSummary, DemoReportDetails } from '@/components/shiori/ReadingReport';
import { Progress } from '@/components/ui/progress';
import { translateContent, useLanguage } from '@/i18n/LanguageProvider';
import { useApp, useCatalog } from '@/state/AppContext';
import {
  ArrowRight,
  PenLine,
  Plus,
  Quote,
  Settings as SettingsIcon,
  Target,
  Trash2,
} from 'lucide-react';
import { useState } from 'react';
import { Auth } from './AuthPage';
import { Library } from './LibraryPage';
export function MyPage({ userId }: { userId: number }) {
  const { BOOKS } = useCatalog();

  const { t } = useLanguage();
  const a = useApp(),
    [page, setPage] = useState(1),
    own = userId === 1,
    rs = a.reviews.filter((r) => r.userId === userId),
    name = own ? a.profile.name : rs[0]?.author || '책갈피수집가',
    readCount = Object.values(a.shelves).filter((s) => s === 'READ').length;
  if (own && !a.auth) return <Auth mode="login" />;
  return (
    <div className="profile-page">
      <section className="profile-banner">
        <div className="profile-person">
          <Avatar name={name} image={own ? a.profile.image : undefined} size="profile" />
          <div>
            <p className="eyebrow">MY READING JOURNEY</p>
            <h1>{translateContent(name, t)}</h1>
            <p>
              {translateContent(own ? a.profile.bio : '읽고, 생각하고, 나의 속도로 기록합니다.', t)}
            </p>
            <div className="profile-counts">
              <span>
                {t('\uB9AC\uBDF0 ')}
                <b>{translateContent(rs.length, t)}</b>
              </span>
              <span>
                {t('\uD314\uB85C\uC6CC ')}
                <b>{translateContent(own ? 128 : 45 + (a.followed.includes(userId) ? 1 : 0), t)}</b>
              </span>
              <span>
                {t('\uD314\uB85C\uC789 ')}
                <b>{translateContent(own ? a.followed.length : 23, t)}</b>
              </span>
            </div>
          </div>
        </div>
        {translateContent(
          own ? (
            <div className="profile-tools">
              <button className="secondary" onClick={() => a.nav('/settings')}>
                <SettingsIcon size={17} />
                {t('\uD504\uB85C\uD544 \uC218\uC815')}
              </button>
              <button className="primary" onClick={() => a.openEditor()}>
                <PenLine size={17} />
                {t('\uB9AC\uBDF0 \uC4F0\uAE30')}
              </button>
            </div>
          ) : (
            <button
              className={a.followed.includes(userId) ? 'secondary' : 'primary'}
              onClick={() => a.toggleFollow(userId)}
            >
              {translateContent(a.followed.includes(userId) ? '팔로잉' : '팔로우', t)}
            </button>
          ),
          t,
        )}
      </section>
      {translateContent(
        own && (
          <section className="goal-panel">
            <Target size={27} />
            <div>
              <h3>{t('\uC774\uBC88 \uB2EC, \uCC45\uACFC \uD568\uAED8\uD55C \uC2DC\uAC04')}</h3>
              <p>
                {t(
                  '\uC791\uC740 \uD55C \uAD8C\uC774 \uBAA8\uC5EC \uB098\uC758 \uD55C \uB2EC\uC774 \uB3FC\uC694.',
                )}
              </p>
            </div>
            <div className="goal-progress">
              <p>
                <strong>{translateContent(readCount, t)}</strong> /{' '}
                {translateContent(a.profile.goal, t)}
                {t('\uAD8C')}
                <span>
                  {translateContent(
                    Math.min(100, Math.round((readCount / a.profile.goal) * 100)),
                    t,
                  )}
                  %
                </span>
              </p>
              <Progress value={Math.min(100, (readCount / a.profile.goal) * 100)} />
            </div>
            <button className="text-button" onClick={() => a.nav('/settings#goal')}>
              {t('\uBAA9\uD45C \uBCC0\uACBD')}
              <ArrowRight size={14} />
            </button>
          </section>
        ),
        t,
      )}
      <section className="home-section profile-report">
        <SectionHead
          eyebrow="MY READING REPORT"
          title={t(own ? '책으로 그려보는 나의 취향' : name + ' 님의 독서 취향')}
        />
        {translateContent(
          rs.length >= 5 && (own || a.auth) ? (
            <>
              <DemoReportSummary />
              <div className="report-grid chartjs-report-grid personal-chart-grid report-row">
                {[0, 1, 2, 3].map((index) => (
                  <Report personal index={index} key={index} />
                ))}
              </div>
              <DemoReportDetails personal />
            </>
          ) : (
            <EmptyState
              title={t(
                !a.auth ? '로그인하면 독서 취향을 볼 수 있어요' : '조금 더 기록하면 취향이 보여요',
              )}
              description={t(
                '\uACF5\uAC1C \uB9AC\uBDF0\uAC00 5\uAC1C \uC774\uC0C1 \uC313\uC774\uBA74 \uB3C5\uC11C \uB9AC\uD3EC\uD2B8\uAC00 \uC5F4\uB824\uC694.',
              )}
              action={
                !a.auth ? (
                  <button
                    className="primary"
                    onClick={() => {
                      a.setReturnTo(a.route);
                      a.nav('/login');
                    }}
                  >
                    {t('\uB85C\uADF8\uC778')}
                  </button>
                ) : undefined
              }
            />
          ),
          t,
        )}
      </section>
      <section className="home-section">
        <SectionHead eyebrow="READING NOTES" title={t(own ? '나의 리뷰' : name + ' 님의 리뷰')} />
        {translateContent(
          rs.length ? (
            <>
              <div className="profile-shelf-grid">
                {translateContent(
                  rs
                    .slice((page - 1) * 4, page * 4)
                    .map((r) => <ReviewCard compact key={r.id} review={r} />),
                  t,
                )}
              </div>
              <Pages page={page} total={Math.ceil(rs.length / 4)} onChange={setPage} />
            </>
          ) : (
            <EmptyState
              title={t('\uC544\uC9C1 \uB0A8\uAE34 \uB9AC\uBDF0\uAC00 \uC5C6\uC5B4\uC694')}
              description={t(
                '\uD55C \uAD8C\uC758 \uCC45\uC5D0\uC11C \uC2DC\uC791\uD574\uBCF4\uC138\uC694.',
              )}
            />
          ),
          t,
        )}
      </section>
      {translateContent(
        own && (
          <>
            <section className="home-section">
              <SectionHead
                eyebrow="MY BOOKSHELF"
                title={t('\uB098\uC758 \uC791\uC740 \uC11C\uC7AC')}
                onMore={() => a.nav('/library')}
              />
              <Library embedded />
            </section>
            <section className="home-section">
              <SectionHead
                eyebrow="WORDS I KEEP"
                title={t('\uCC45 \uC18D\uC5D0\uC11C \uAC04\uC9C1\uD55C \uBB38\uC7A5')}
              />
              <div className="sentence-heading">
                <p className="muted">
                  {t(
                    '\uC9E7\uC740 \uBB38\uC7A5 \uD558\uB098\uB85C \uC624\uB798 \uAE30\uC5B5\uD558\uAE30.',
                  )}
                </p>
                <button className="secondary" onClick={() => a.setQuoteOpen(true)}>
                  <Plus size={16} />
                  {t('\uBB38\uC7A5 \uAE30\uB85D')}
                </button>
              </div>
              {translateContent(
                a.sentences.length ? (
                  <div className="sentences-list">
                    {translateContent(
                      a.sentences.map((s) => (
                        <div className="sentence-row" key={s.id}>
                          <Quote size={20} />
                          <button onClick={() => a.nav('/books/' + s.bookId)}>
                            <p>{translateContent(s.content, t)}</p>
                            <small>
                              『{translateContent(BOOKS.find((b) => b.id === s.bookId)?.title, t)}』
                            </small>
                          </button>
                          <button
                            className="icon-button"
                            aria-label={t('\uBB38\uC7A5 \uC0AD\uC81C')}
                            onClick={() =>
                              a.confirm(
                                '문장을 삭제할까요?',
                                '삭제한 문장은 되돌릴 수 없어요.',
                                () => a.setSentences((ss) => ss.filter((x) => x.id !== s.id)),
                              )
                            }
                          >
                            <Trash2 size={17} />
                          </button>
                        </div>
                      )),
                      t,
                    )}
                  </div>
                ) : (
                  <EmptyState
                    title={t(
                      '\uB9C8\uC74C\uC5D0 \uB0A8\uC740 \uCCAB \uBB38\uC7A5\uC744 \uAE30\uB85D\uD574\uBCF4\uC138\uC694',
                    )}
                  />
                ),
                t,
              )}
            </section>
          </>
        ),
        t,
      )}
    </div>
  );
}
