import { errorMessage } from '@/api/http';
import { validateReview } from '@/api/policies';
import { reviewsApi } from '@/api/services';
import { BookPicker,ChipGroup,Cover,EmptyState,Rating } from '@/components/shiori';
import {
Dialog,
DialogContent,
DialogDescription,
DialogHeader,
DialogTitle,
} from '@/components/ui/dialog';
import { translateContent,useLanguage } from '@/i18n/LanguageProvider';
import { BLANK,useApp,useCatalog,type Draft } from '@/state/AppContext';
import { ArrowLeft,Check,FolderOpen,ImagePlus,Save,Trash2,X } from 'lucide-react';
import { useEffect,useRef,useState,type ChangeEvent } from 'react';
export function Editor() {
  const { BOOKS, MOODS } = useCatalog();

  const { t } = useLanguage();
  const a = useApp(),
    d = a.editor,
    [tag, setTag] = useState(''),
    [error, setError] = useState(''),
    [loadOpen, setLoadOpen] = useState(false),
    file = useRef<HTMLInputElement>(null),
    [busy, setBusy] = useState(false),
    [draftPage, setDraftPage] = useState(0),
    [draftHasNext, setDraftHasNext] = useState(false);
  const set = (change: Partial<Draft>) => {
    if (busy) return;
    a.setEditor((v) => ({ ...v, ...change }));
    a.setDirty(true);
    setError('');
  };
  const addTag = () => {
    const t = tag.trim().replace(/^#+/, '').replace(/\s+/g, '');
    if (!t) return;
    if (d.tags.length >= 10) {
      setError('해시태그는 10개까지 추가할 수 있어요.');
      return;
    }
    if (d.tags.includes(t)) {
      setTag('');
      return;
    }
    set({ tags: [...d.tags, t] });
    setTag('');
  };
  const save = async () => {
    if (busy) return;
    const invalid = validateReview(d, 'DRAFT');
    if (invalid) {
      setError(invalid);
      return;
    }
    if (a.backend) {
      setBusy(true);
      setError('');
      try {
        await a.backend.saveDraft(d);
        a.notify('임시저장했어요.');
      } catch (e) {
        setError(errorMessage(e));
      } finally {
        setBusy(false);
      }
      return;
    }

    const id = d.id || Date.now();
    a.setDrafts((ds) => [{ ...d, id }, ...ds.filter((v) => v.id !== id)]);
    a.setEditor((v) => ({ ...v, id }));
    a.setDirty(false);
    a.notify('임시저장했어요. 이 미리보기 안에서 다시 불러올 수 있어요.');
  };
  const publish = async () => {
    if (busy) return;
    const invalid = validateReview(d, 'PUBLISHED');
    if (invalid) {
      setError(invalid);
      return;
    }
    if (a.backend) {
      setBusy(true);
      setError('');
      try {
        await a.backend.publish(d);
        a.notify('리뷰를 저장했어요.');
      } catch (e) {
        setError(errorMessage(e));
      } finally {
        setBusy(false);
      }
      return;
    }

    if (!d.title.trim() || !d.content.trim() || !d.bookId || !d.rating || !d.emotions.length) {
      setError('제목, 본문, 도서, 별점, 감정을 모두 입력해주세요.');
      return;
    }
    if (a.reviews.some((r) => r.mine && r.bookId === d.bookId && r.id !== d.editingId)) {
      setError('이 책에는 이미 내 리뷰가 있어요. 기존 리뷰를 수정해주세요.');
      return;
    }
    const id = d.editingId || Date.now(),
      b = BOOKS.find((b) => b.id === d.bookId)!;
    const r = {
      id,
      title: d.title.trim(),
      bookId: d.bookId,
      author: a.profile.name,
      userId: 1,
      summary: d.content.slice(0, 120),
      content: d.content.trim(),
      rating: d.rating,
      emotions: d.emotions,
      tags: d.tags,
      image: d.images[d.thumbnail] || '/assets/cover.png',
      images: d.images.length ? d.images : [],
      likes: a.reviews.find((r) => r.id === id)?.likes || 0,
      views: 0,
      date: new Date().toISOString().slice(0, 10).replaceAll('-', '.'),
      mine: true,
    };
    a.setReviews((rs) => [r, ...rs.filter((x) => x.id !== id)]);
    a.setShelf(b.id, 'READ');
    a.setDrafts((ds) => ds.filter((x) => x.id !== d.id));
    a.setDirty(false);
    a.notify(d.editingId ? '리뷰를 수정했어요.' : '리뷰를 발행하고 읽은 책에 기록했어요.');
    setTimeout(() => a.nav('/reviews/' + id), 0);
  };

  async function loadDraftPage(page = 0) {
    if (!a.backend) return;
    setBusy(true);
    setError('');
    try {
      const r = await reviewsApi.drafts({ page, size: 20 });
      const items = r.content.map((item) => ({
        ...BLANK,
        id: item.id,
        title: item.title ?? '',
        bookTitle: item.bookTitle ?? '',
      }));
      a.setDrafts((old) => (page ? [...old, ...items] : items));
      setDraftPage(page);
      setDraftHasNext(!r.last);
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setBusy(false);
    }
  }
  useEffect(() => {
    if (loadOpen && a.backend) void loadDraftPage();
  }, [loadOpen]);
  async function chooseImages(e: ChangeEvent<HTMLInputElement>) {
    if (busy) return;
    const files = Array.from(e.target.files ?? []);
    e.target.value = '';
    if (!files.length) return;
    if (
      files.some(
        (f) =>
          f.size > 5 * 1024 * 1024 || !['image/jpeg', 'image/png', 'image/webp'].includes(f.type),
      )
    ) {
      setError('JPG, PNG, WebP 형식의 5MB 이하 사진만 사용할 수 있어요.');
      return;
    }
    if (d.images.length + files.length > 10) {
      setError('사진은 최대 10장까지 추가할 수 있어요.');
      return;
    }
    if (!a.backend) {
      set({ images: [...d.images, ...files.map((f) => URL.createObjectURL(f))] });
      return;
    }
    setBusy(true);
    setError('');
    try {
      const r = await a.backend.uploadImages(files);
      set({
        images: [...d.images, ...r.images.map((i) => i.imageUrl ?? '')],
        imageIds: [...(d.imageIds ?? []), ...r.images.map((i) => i.id)],
      });
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setBusy(false);
    }
  }
  return (
    <>
      <div className="editor-heading">
        <button className="back-link" onClick={() => a.nav('/mypage')} disabled={busy}>
          <ArrowLeft size={16} />
          {t('\uB0B4 \uB3C5\uC11C \uAE30\uB85D')}
        </button>
        <p className="eyebrow">WRITE YOUR CHAPTER</p>
        <h1>
          {translateContent(d.editingId ? '기록을 다시 다듬는 시간' : '한 권의 책, 나의 이야기', t)}
        </h1>
        <p className="muted">
          {t(
            '\uB9C8\uC74C\uC5D0 \uB0A8\uC740 \uC7A5\uBA74\uACFC \uC0DD\uAC01\uC744 \uC790\uC720\uB86D\uAC8C \uB0A8\uACA8\uBCF4\uC138\uC694.',
          )}
        </p>
      </div>
      <div className="editor-toolbar">
        <span>
          {translateContent(d.editingId ? '리뷰 수정' : a.dirty ? '작성 중' : '새로운 리뷰', t)}
        </span>
        <div>
          <button className="text-button" onClick={() => file.current?.click()} disabled={busy}>
            <ImagePlus size={17} />
            {t('\uC0AC\uC9C4')}
          </button>
          <button className="text-button" onClick={() => setLoadOpen(true)} disabled={busy}>
            <FolderOpen size={17} />
            {t('\uBD88\uB7EC\uC624\uAE30 ')}
            <small>{translateContent(a.drafts.length, t)}</small>
          </button>
          <button className="text-button" onClick={save} disabled={busy || !!d.editingId}>
            <Save size={17} />
            {t('\uC784\uC2DC\uC800\uC7A5')}
          </button>
          <button
            className="icon-button"
            aria-label={t('\uC791\uC131 \uB0B4\uC6A9 \uC0AD\uC81C')}
            onClick={() =>
              a.confirm(
                '작성 내용을 비울까요?',
                '현재 작성 중인 내용과 선택을 모두 지웁니다.',
                () => {
                  a.setEditor(BLANK);
                  a.setDirty(false);
                },
              )
            }
            disabled={busy}
          >
            <Trash2 size={17} />
          </button>
        </div>
      </div>
      <div className="editor-layout">
        <section className="writing-sheet">
          <input
            className="editor-title"
            maxLength={200}
            aria-label={t('\uB9AC\uBDF0 \uC81C\uBAA9')}
            placeholder={t(
              '\uC5B4\uB5A4 \uC774\uC57C\uAE30\uB85C \uAE30\uC5B5\uB418\uC5C8\uB098\uC694?',
            )}
            value={d.title}
            onChange={(e) => set({ title: e.target.value })}
            disabled={busy}
          />
          <span className="title-count">{translateContent(d.title.length, t)}/200</span>
          <textarea
            className="editor-body"
            aria-label={t('\uB9AC\uBDF0 \uBCF8\uBB38')}
            placeholder={t(
              '책을 읽고 난 뒤의 마음을 적어주세요.\n좋아하는 문장, 인상 깊은 장면, 나누고 싶은 생각까지.',
            )}
            value={d.content}
            onChange={(e) => set({ content: e.target.value })}
            disabled={busy}
          />
          <div className="editor-images">
            {translateContent(
              d.images.map((src, i) => (
                <div
                  className={'editor-image ' + (d.thumbnail === i ? 'representative' : '')}
                  key={src}
                >
                  <img src={src} alt={t('업로드 이미지 ' + (i + 1))} />
                  <button
                    className="image-remove"
                    aria-label={t('이미지 ' + (i + 1) + ' 삭제')}
                    onClick={() =>
                      set({
                        images: d.images.filter((_, n) => n !== i),
                        imageIds: d.imageIds?.filter((_, n) => n !== i),
                        thumbnail:
                          d.thumbnail === i ? 0 : d.thumbnail > i ? d.thumbnail - 1 : d.thumbnail,
                      })
                    }
                    disabled={busy}
                  >
                    <X size={15} />
                  </button>
                  <button
                    className="thumbnail-choice"
                    aria-pressed={d.thumbnail === i}
                    onClick={() => set({ thumbnail: i })}
                    disabled={busy}
                  >
                    {translateContent(
                      d.thumbnail === i ? (
                        <>
                          <Check size={13} />
                          {t('\uB300\uD45C \uC0AC\uC9C4')}
                        </>
                      ) : (
                        '대표로 선택'
                      ),
                      t,
                    )}
                  </button>
                </div>
              )),
              t,
            )}
            <button className="image-add" onClick={() => file.current?.click()} disabled={busy}>
              <ImagePlus size={24} />
              <span>{t('\uC0AC\uC9C4 \uCD94\uAC00')}</span>
              <small>{translateContent(d.images.length, t)}/10</small>
            </button>
          </div>
          <input
            type="file"
            accept="image/jpeg,image/png,image/webp"
            multiple
            ref={file}
            className="sr-only"
            onChange={chooseImages}
            disabled={busy}
          />
          <p className="field-help">
            {t(
              'JPG \u00B7 PNG \u00B7 WebP, \uC7A5\uB2F9 5MB \uC774\uD558. \uC0AC\uC9C4\uC774 \uC5C6\uC73C\uBA74 \uB3C4\uC11C \uD45C\uC9C0\uAC00 \uB300\uD45C \uC774\uBBF8\uC9C0\uAC00 \uB3FC\uC694.',
            )}
          </p>
        </section>
        <aside className="editor-sidebar">
          <div className="editor-card">
            <h3>{t('\uC5B4\uB5A4 \uCC45\uC744 \uC77D\uC5C8\uB098\uC694?')}</h3>
            <BookPicker
              value={d.bookId}
              onChange={(n) => set({ bookId: n })}
              disabled={busy || !!d.editingId}
            />
            {translateContent(
              d.bookId > 0 && BOOKS.some((b) => b.id === d.bookId) && (
                <div className="chosen-book">
                  <Cover book={BOOKS.find((b) => b.id === d.bookId)!} small />
                  <div>
                    <b>{translateContent(BOOKS.find((b) => b.id === d.bookId)?.title, t)}</b>
                    <small>
                      {translateContent(BOOKS.find((b) => b.id === d.bookId)?.author, t)}
                    </small>
                  </div>
                </div>
              ),
              t,
            )}
            {translateContent(
              d.editingId && (
                <p className="field-help">
                  {t(
                    '\uBC1C\uD589\uD55C \uB9AC\uBDF0\uC758 \uB3C4\uC11C\uB294 \uBCC0\uACBD\uD560 \uC218 \uC5C6\uC5B4\uC694.',
                  )}
                </p>
              ),
              t,
            )}
          </div>
          <div className="editor-card">
            <h3>{t('\uC774 \uCC45\uC5D0 \uC8FC\uB294 \uBCC4\uC810')}</h3>
            <Rating value={d.rating} onChange={(n) => set({ rating: n })} />
            <p className="field-help">
              {t(
                '\uBCC4 \uBC18 \uAC1C \uB2E8\uC704\uB85C 1\u201310\uC810\uC744 \uC120\uD0DD\uD574\uC694.',
              )}
            </p>
          </div>
          <div className="editor-card">
            <h3>{t('\uC5B4\uB5A4 \uAC10\uC815\uC774 \uB0A8\uC558\uB098\uC694?')}</h3>
            <ChipGroup
              values={MOODS}
              selected={d.emotions}
              onToggle={(s) =>
                set({
                  emotions: d.emotions.includes(s)
                    ? d.emotions.filter((x) => x !== s)
                    : [...d.emotions, s],
                })
              }
            />
            <p className="field-help">
              {t(
                '\uB9C8\uC74C\uC5D0 \uB2FF\uC740 \uAC10\uC815\uC744 \uD558\uB098 \uC774\uC0C1 \uC120\uD0DD\uD574\uC8FC\uC138\uC694.',
              )}
            </p>
          </div>
          <div className="editor-card">
            <h3>
              {t('\uC774\uC57C\uAE30\uB97C \uC787\uB294 \uD574\uC2DC\uD0DC\uADF8 ')}
              <small>{translateContent(d.tags.length, t)}/10</small>
            </h3>
            <div className="chips">
              {translateContent(
                d.tags.map((tagValue) => (
                  <button
                    className="chip selected"
                    key={tagValue}
                    onClick={() => set({ tags: d.tags.filter((x) => x !== tagValue) })}
                    disabled={busy}
                  >
                    #{translateContent(tagValue, t)} <X size={12} />
                  </button>
                )),
                t,
              )}
            </div>
            <form
              className="tag-input"
              onSubmit={(e) => {
                e.preventDefault();
                addTag();
              }}
            >
              <input
                aria-label={t('\uD574\uC2DC\uD0DC\uADF8 \uC785\uB825')}
                value={tag}
                maxLength={30}
                onChange={(e) => setTag(e.target.value)}
                placeholder={t('# \uB2E8\uC5B4\uB97C \uC785\uB825\uD558\uACE0 Enter')}
                disabled={busy}
              />
              <button
                type="submit"
                aria-label={t('\uD574\uC2DC\uD0DC\uADF8 \uCD94\uAC00')}
                disabled={busy}
              >
                +
              </button>
            </form>
          </div>
          {translateContent(
            error && (
              <p role="alert" className="error">
                {translateContent(error, t)}
              </p>
            ),
            t,
          )}
          <button className="primary publish-button" onClick={publish} disabled={busy}>
            {translateContent(d.editingId ? '수정 완료' : '리뷰 발행하기', t)}
          </button>
          <p className="field-help">
            {t('\uBC1C\uD589 \uC2DC \uC77D\uC740 \uCC45\uC73C\uB85C \uAE30\uB85D\uB3FC\uC694.')}
            <br />
            {t(
              a.backend
                ? '공개 리뷰로 다른 독자와 이야기를 나눠보세요.'
                : '\uD604\uC7AC\uB294 \uC0D8\uD50C \uACC4\uC815\uC758 \uD654\uBA74 \uB3D9\uC791\uC744 \uCCB4\uD5D8\uD558\uB294 \uBBF8\uB9AC\uBCF4\uAE30\uC608\uC694.',
            )}
          </p>
        </aside>
      </div>
      <Dialog open={loadOpen} onOpenChange={setLoadOpen}>
        <DialogContent className="shiori-dialog">
          <DialogHeader>
            <DialogTitle>{t('\uC774\uC5B4\uC11C \uC4F0\uB294 \uC774\uC57C\uAE30')}</DialogTitle>
            <DialogDescription>
              {t(
                a.backend
                  ? '임시저장한 글을 불러올 수 있어요.'
                  : '\uC774 \uBBF8\uB9AC\uBCF4\uAE30\uC5D0\uC11C \uC784\uC2DC\uC800\uC7A5\uD55C \uAE00\uC744 \uBD88\uB7EC\uC62C \uC218 \uC788\uC5B4\uC694.',
              )}
            </DialogDescription>
          </DialogHeader>
          {translateContent(
            a.drafts.length ? (
              a.drafts.map((ds) => (
                <div className="draft-row" key={ds.id}>
                  <button
                    onClick={() => {
                      const load = () => {
                        if (a.backend) {
                          setBusy(true);
                          void a.backend
                            .loadDraft(ds.id)
                            .then(() => setLoadOpen(false))
                            .catch((e) => setError(errorMessage(e)))
                            .finally(() => setBusy(false));
                          return;
                        }
                        a.setEditor(ds);
                        a.setDirty(false);
                        setLoadOpen(false);
                      };
                      if (a.dirty)
                        a.confirm(
                          '임시저장한 글을 불러올까요?',
                          '현재 저장하지 않은 내용은 교체됩니다.',
                          load,
                        );
                      else load();
                    }}
                    disabled={busy}
                  >
                    <b>{translateContent(ds.title || '제목 없는 리뷰', t)}</b>
                    <small>
                      {translateContent(
                        ds.bookTitle ||
                          BOOKS.find((b) => b.id === ds.bookId)?.title ||
                          '도서 미선택',
                        t,
                      )}
                    </small>
                  </button>
                  <button
                    className="icon-button"
                    aria-label={t('\uC784\uC2DC\uC800\uC7A5 \uAE00 \uC0AD\uC81C')}
                    onClick={() =>
                      a.confirm(
                        '임시저장 글을 삭제할까요?',
                        '삭제한 임시저장 글은 되돌릴 수 없어요.',
                        () => {
                          if (a.backend) {
                            setBusy(true);
                            void a.backend
                              .deleteDraft(ds.id)
                              .then(() => loadDraftPage())
                              .catch((e) => setError(errorMessage(e)))
                              .finally(() => setBusy(false));
                          } else a.setDrafts((v) => v.filter((x) => x.id !== ds.id));
                        },
                      )
                    }
                    disabled={busy}
                  >
                    <Trash2 size={17} />
                  </button>
                </div>
              ))
            ) : (
              <EmptyState
                title={t('\uC784\uC2DC\uC800\uC7A5\uD55C \uAE00\uC774 \uC5C6\uC5B4\uC694')}
                description={t(
                  '\uC791\uC131 \uC911\uC5D0 \uC784\uC2DC\uC800\uC7A5\uC744 \uB20C\uB7EC\uBCF4\uC138\uC694.',
                )}
              />
            ),
            t,
          )}
          {a.backend && draftHasNext && (
            <button
              className="secondary"
              disabled={busy}
              onClick={() => loadDraftPage(draftPage + 1)}
            >
              {t('더 보기')}
            </button>
          )}
          {error && (
            <p role="alert" className="error">
              {t(error)}
            </p>
          )}
        </DialogContent>
      </Dialog>
    </>
  );
}
