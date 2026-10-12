import {
Avatar,
Cover,
EmptyState,
Pages,
Rating,
ReviewCard,
SectionHead,
} from '@/components/shiori';
import {
DropdownMenu,
DropdownMenuContent,
DropdownMenuItem,
DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu';
import { type Comment } from '@/data';
import { translateContent,useLanguage } from '@/i18n/LanguageProvider';
import { useApp,useCatalog } from '@/state/AppContext';
import {
ArrowLeft,
ArrowRight,
Bookmark,
ChevronLeft,
ChevronRight,
Heart,
MoreHorizontal,
PenLine,
Share2,
} from 'lucide-react';
import { useState } from 'react';

export function ReviewDetail({ id }: { id: number }) {
  const { BOOKS } = useCatalog();

  const { t } = useLanguage();
  const a = useApp(),
    review = a.reviews.find((r) => r.id === id),
    [reply, setReply] = useState<{
      parent: number;
      name: string;
    } | null>(null),
    [text, setText] = useState(''),
    [editId, setEditId] = useState<number | null>(null),
    [imageIndex, setImageIndex] = useState(0),
    [page, setPage] = useState(1);
  if (!review)
    return (
      <EmptyState
        title={t('\uB9AC\uBDF0\uB97C \uCC3E\uC744 \uC218 \uC5C6\uC5B4\uC694')}
        action={
          <button className="primary" onClick={() => a.nav('/reviews')}>
            {t('\uB9AC\uBDF0 \uD0D0\uC0C9')}
          </button>
        }
      />
    );
  const book = BOOKS.find((b) => b.id === review.bookId)!,
    images = review.images || [review.image],
    cs = a.comments.filter((c) => c.reviewId === id),
    others = a.reviews.filter((r) => r.userId === review.userId && r.id !== id);
  const submit = () => {
    if (!a.needAuth() || !text.trim()) return;
    if (editId)
      a.setComments((c) => c.map((x) => (x.id === editId ? { ...x, content: text.trim() } : x)));
    else
      a.setComments((c) => [
        ...c,
        {
          id: Date.now(),
          reviewId: id,
          author: a.profile.name,
          mine: true,
          content: text.trim(),
          parent: reply?.parent || null,
          replyTo: reply?.name,
          time: '방금 전',
        },
      ]);
    setText('');
    setReply(null);
    setEditId(null);
    a.notify(editId ? '댓글을 수정했어요.' : '댓글을 남겼어요.');
  };
  const row = (c: Comment, isReply = false) => (
    <div key={c.id} className={'comment-row ' + (isReply ? 'reply-row' : '')}>
      <Avatar name={c.author} />
      <div className="comment-body">
        <div>
          <b>{c.author}</b>
          <small>{translateContent(c.time, t)}</small>
          {translateContent(
            c.mine && a.auth && !c.deleted && (
              <DropdownMenu>
                <DropdownMenuTrigger
                  className="icon-button tiny"
                  aria-label={t('\uB313\uAE00 \uBA54\uB274')}
                >
                  <MoreHorizontal size={17} />
                </DropdownMenuTrigger>
                <DropdownMenuContent>
                  <DropdownMenuItem
                    onClick={() => {
                      setEditId(c.id);
                      setText(c.content);
                      setReply(null);
                      document.getElementById('comment-input')?.focus();
                    }}
                  >
                    {t('\uC218\uC815')}
                  </DropdownMenuItem>
                  <DropdownMenuItem
                    onClick={() =>
                      a.confirm(
                        '댓글을 삭제할까요?',
                        '답글이 있는 댓글은 삭제 표시를 남깁니다.',
                        () =>
                          a.setComments((cs) =>
                            cs.some((x) => x.parent === c.id)
                              ? cs.map((x) =>
                                  x.id === c.id
                                    ? { ...x, deleted: true, content: '삭제된 댓글입니다.' }
                                    : x,
                                )
                              : cs.filter((x) => x.id !== c.id),
                          ),
                      )
                    }
                  >
                    {t('\uC0AD\uC81C')}
                  </DropdownMenuItem>
                </DropdownMenuContent>
              </DropdownMenu>
            ),
            t,
          )}
        </div>
        <p className={c.deleted ? 'muted' : ''}>
          {translateContent(
            c.replyTo && !c.deleted && <span className="mention">@{c.replyTo} </span>,
            t,
          )}
          {translateContent(c.content, t)}
        </p>
        {translateContent(
          !c.deleted && (
            <button
              className="text-button"
              onClick={() => {
                if (a.needAuth()) {
                  setReply({ parent: c.parent || c.id, name: c.author });
                  setEditId(null);
                  document.getElementById('comment-input')?.focus();
                }
              }}
            >
              {t('\uB2F5\uAE00 \uB2EC\uAE30')}
            </button>
          ),
          t,
        )}
      </div>
    </div>
  );
  return (
    <>
      <button className="back-link" onClick={() => a.nav('/reviews')}>
        <ArrowLeft size={16} />
        {t('\uB9AC\uBDF0 \uD0D0\uC0C9')}
      </button>
      <article className="review-detail">
        <div className="review-detail-heading">
          <p className="eyebrow">A READER’S NOTE</p>
          <h1>{translateContent(review.title, t)}</h1>
          <div className="detail-author-row">
            <button className="author-line" onClick={() => a.nav('/users/' + review.userId)}>
              <Avatar name={review.author} />
              <span>
                {review.author}
                <small>{translateContent(review.date, t)}</small>
              </span>
            </button>
            {translateContent(
              review.mine && a.auth ? (
                <button className="secondary" onClick={() => a.openEditor(review)}>
                  <PenLine size={15} />
                  {t('\uC218\uC815')}
                </button>
              ) : (
                review.userId !== 1 && (
                  <button className="secondary" onClick={() => a.toggleFollow(review.userId)}>
                    {translateContent(a.followed.includes(review.userId) ? '팔로잉' : '팔로우', t)}
                  </button>
                )
              ),
              t,
            )}
          </div>
          <Rating value={review.rating} />
        </div>
        {translateContent(
          images.length > 0 && (
            <div className="review-detail-image">
              <img src={images[imageIndex] || images[0]} alt={t(review.title)} />
              {translateContent(
                images.length > 1 && (
                  <div className="image-controls">
                    <button
                      className="icon-button"
                      aria-label={t('\uC774\uC804 \uC774\uBBF8\uC9C0')}
                      onClick={() =>
                        setImageIndex((imageIndex + images.length - 1) % images.length)
                      }
                    >
                      <ChevronLeft />
                    </button>
                    <span>
                      {translateContent(imageIndex + 1, t)} / {translateContent(images.length, t)}
                    </span>
                    <button
                      className="icon-button"
                      aria-label={t('\uB2E4\uC74C \uC774\uBBF8\uC9C0')}
                      onClick={() => setImageIndex((imageIndex + 1) % images.length)}
                    >
                      <ChevronRight />
                    </button>
                  </div>
                ),
                t,
              )}
            </div>
          ),
          t,
        )}
        <div className="review-prose">
          {translateContent(
            review.content
              .split('\n')
              .filter(Boolean)
              .map((p, i) => <p key={i}>{translateContent(p, t)}</p>),
            t,
          )}
        </div>
        <div className="chips review-tags">
          {translateContent(
            review.tags.map((tagValue) => (
              <button
                key={tagValue}
                className="chip"
                onClick={() => a.nav('/hashtags/' + encodeURIComponent(tagValue))}
              >
                #{translateContent(tagValue, t)}
              </button>
            )),
            t,
          )}
        </div>
        <div className="review-detail-actions">
          <button
            className={'secondary ' + (a.liked.includes(id) ? 'selected' : '')}
            onClick={() => a.toggleLike(id)}
          >
            <Heart size={18} fill={a.liked.includes(id) ? 'currentColor' : 'none'} />
            {t('\uC88B\uC544\uC694 ')}
            {translateContent(review.likes + (a.liked.includes(id) ? 1 : 0), t)}
          </button>
          <button
            className={'secondary ' + (a.saved.includes(id) ? 'selected' : '')}
            onClick={() => a.toggleSave(id)}
          >
            <Bookmark size={18} fill={a.saved.includes(id) ? 'currentColor' : 'none'} />
            {translateContent(a.saved.includes(id) ? '저장됨' : '리뷰 저장', t)}
          </button>
          <button
            className="icon-button"
            aria-label={t('\uB9AC\uBDF0 \uB9C1\uD06C \uBCF5\uC0AC')}
            onClick={async () => {
              try {
                await navigator.clipboard.writeText(window.location.href);
                a.notify('리뷰 링크를 복사했어요.');
              } catch {
                a.notify('주소창에서 리뷰 링크를 복사해주세요.');
              }
            }}
          >
            <Share2 size={18} />
          </button>
          {translateContent(
            review.mine && a.auth && (
              <button
                className="text-button danger"
                onClick={() =>
                  a.confirm('리뷰를 삭제할까요?', '읽은 책 기록은 유지돼요.', () => {
                    a.setReviews((rs) => rs.filter((r) => r.id !== id));
                    a.nav('/mypage');
                    a.notify('리뷰를 삭제했어요.');
                  })
                }
              >
                {t('\uC0AD\uC81C')}
              </button>
            ),
            t,
          )}
        </div>
        <button className="review-book-link" onClick={() => a.nav('/books/' + book.id)}>
          <Cover book={book} small />
          <div>
            <span className="eyebrow">{t('\uC774 \uB9AC\uBDF0\uC758 \uCC45')}</span>
            <h3>{translateContent(book.title, t)}</h3>
            <p>
              {book.author} · {translateContent(book.genre, t)}
            </p>
            <span>
              {t('\uCC45 \uC790\uC138\uD788 \uBCF4\uAE30 ')}
              <ArrowRight size={15} />
            </span>
          </div>
        </button>
        <section className="comments-section">
          <h2>
            {t('\uD568\uAED8 \uB098\uB204\uB294 \uC774\uC57C\uAE30 ')}
            <span>{translateContent(cs.filter((c) => !c.deleted).length, t)}</span>
          </h2>
          {translateContent(
            cs
              .filter((c) => !c.parent)
              .map((c) => (
                <div key={c.id}>
                  {translateContent(row(c), t)}
                  {translateContent(
                    cs.filter((r) => r.parent === c.id).map((r) => row(r, true)),
                    t,
                  )}
                </div>
              )),
            t,
          )}
          {translateContent(
            !cs.length && (
              <p className="no-comments">
                {t('\uCCAB \uBC88\uC9F8 \uC774\uC57C\uAE30\uB97C \uB0A8\uACA8\uC8FC\uC138\uC694.')}
              </p>
            ),
            t,
          )}
          <div className="comment-compose">
            {translateContent(
              (reply || editId) && (
                <div className="reply-notice">
                  {translateContent(editId ? '댓글 수정 중' : `@${reply?.name} 님에게 답글`, t)}
                  <button
                    onClick={() => {
                      setReply(null);
                      setEditId(null);
                      setText('');
                    }}
                  >
                    {t('\uCDE8\uC18C')}
                  </button>
                </div>
              ),
              t,
            )}
            <textarea
              id="comment-input"
              value={text}
              onChange={(e) => setText(e.target.value)}
              maxLength={1000}
              placeholder={t(
                a.auth
                  ? '책에 대한 마음을 함께 나눠보세요.'
                  : '샘플 계정으로 로그인하고 이야기를 나눠보세요.',
              )}
            />
            <div>
              <span>{translateContent(text.length, t)}/1000</span>
              <button className="primary" onClick={submit}>
                {translateContent(editId ? '수정 완료' : '댓글 등록', t)}
              </button>
            </div>
          </div>
        </section>
      </article>
      {translateContent(
        others.length > 0 && (
          <section className="home-section">
            <SectionHead
              eyebrow="MORE FROM THIS READER"
              title={t(review.author + ' 님의 다른 기록')}
              onMore={() => a.nav('/users/' + review.userId)}
            />
            <div className="detail-review-grid">
              {translateContent(
                others
                  .slice((page - 1) * 4, page * 4)
                  .map((r) => <ReviewCard key={r.id} review={r} compact />),
                t,
              )}
            </div>
            <Pages page={page} total={Math.ceil(others.length / 4)} onChange={setPage} />
          </section>
        ),
        t,
      )}
    </>
  );
}
