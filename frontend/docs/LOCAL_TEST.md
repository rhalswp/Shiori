# Shiori 0.3.21-local 프론트 오류 수정 확인

기존 서버를 Ctrl+C로 종료하고 바탕화면 Shiori-test-0321 폴더에 압축을 푸세요.

```powershell
cd "C:\Users\dongi\Desktop\Shiori-test-0321\frontend"
(Get-Content .\package.json -Raw | ConvertFrom-Json).version
npm ci
npm run dev -- --port 5174 --strictPort
```

버전0.3.21-local과 http://localhost:5174/ 를 확인하세요. Chrome 확대100%, 앱90%·로그인105% 유지.

## 최종 검토 수정 확인

- 문장 기록 팝업에 내용을 입력하고 닫은 뒤 다른 계정으로 로그인해 열면 이전 내용이 없어야 합니다.
- 댓글 수정 후 답글 전환/취소 시 입력값이 초기화되고, 등록 중에는 입력이나 모드를 바꿀 수 없습니다.
- 임시저장/발행/불러오기 도중 화면을 떠나 새 글을 시작해도 이전 응답이 새 글의 ID·미저장 상태·화면을 변경하지 않습니다.
- `/#/search/100%`, `/#/search/%E0%A4%A`처럼 잘못된 인코딩의 URL에서도 상단 탐색이 동작합니다.
- 로그인 복원 API가 503/네트워크 오류여도 비회원 책 탐색과 로그인 화면을 사용할 수 있습니다.
- 큐레이션에 리뷰가 있을 때 320/390/601/800/1024/1440px에서 화살표 때문에 가로 스크롤이 생기지 않습니다.

## 이전 수정 확인

- 로그아웃 또는 계정 전환 후 `/#/write`로 직접 이동해도 이전 계정의 제목·본문·임시저장·좋아요·서재가 남지 않아야 합니다.
- 토큰 갱신 중 로그아웃/계정 전환 시 이전 응답이 새 인증 정보를 덮어쓰지 않습니다. 실제 계정 간 데이터 혼선 방지는 모의 응답 회귀 테스트로 검증합니다.
- 홈의 추천/리뷰/문장 중 한 API에 오류나 지연이 있어도 나머지 영역은 표시되고, 실패한 영역만 다시 불러올 수 있습니다.
- `/#/books?genre=없는장르&mood=없는감정`과 `/#/reviews?genre=없는장르`를 열어도 탐색 화면이 정상 표시됩니다. 유효한 필터는 유지합니다.
- 임시저장 불러오기/리뷰 수정에서 책 제목·저자·표지가 유지되는지 확인하세요. 이 동작으로 GET /api/v1/books/{id}를 추가 호출하지 않습니다.
- 도서 상세에서 찜 등록·취소와 읽음 등록을 확인하세요. 찜은 204 성공 후 버튼을 바꾸고 실패하면 기존 상태를 유지합니다. 읽음 등록은 서버 응답의 두 상태를 적용합니다.
- 개발자 도구 Network에서 실제 도서 상세 진입용 GET /books/{id} 외에 위 버튼 처리로 같은 상세 GET이 추가되지 않는지 확인하세요.

## 리포트 확인

- 도서 리포트 독자/감정/반응의 통계는 마이페이지와 같은 상위3개 아이보리 카드와 나머지3열 목록입니다. 평점 분포만 Chart.js 막대그래프를 사용합니다. AI 요약은 문장 형태를 유지합니다.
- 연령·성별·교차 인원은 API 인원/비율, 감정은 API 독립 점수×100의 퍼센트(소수1자리까지), 평균 평점은1~10(소수2자리)을 사용합니다. 독자 반응 안에서 반응 요약/평점 분포/해시태그를 상단 버튼으로 전환합니다. 중복된 내부 페이지 넘김은 삭제했고 전체 리포트 이동은 유지합니다. 반응 요약은 평균평점·리뷰·찜3개 카드와 나머지지표 목록이고 해시태그는 같은 카드/목록을 사용하고 평점 분포는 1~10점 순서의 Chart.js 막대그래프입니다.
- 감정별 리뷰0개라도 AI 점수는 표시합니다. 점수0도 유효합니다. 실제로 자료가 없는 항목만 데이터 수집 중 안내입니다.
- 도서4개/사용자5개 탭, 독자5명 가드, AI 출처 안내, 요약 준비/자동 갱신/선택 페이지 유지, 마이페이지 기존 통계와9개 키워드 페이지/독서 흐름은 유지합니다.

## 히어로 확인

- MainHeroCommonResponse의 recentlyRead/emotion/genre 각각이 null일 수 있는 계약을 타입에 반영했습니다. 테마 내부book도 기존대로nullable입니다.
- 현재 화면 동작은 유지합니다. 후보가 없으면 오늘추천이나 다른 후보를 대체 사용하고, 모두 없으면 추천 도서를 준비하고 있어요 안내와 기본 탐색 경로를 제공합니다. 빈 값에 도서명이나ID를 생성하지 않습니다.
- 감정/장르 후보 대신 대체한 도서가 같은 테마와 일치한다는 보장은 없습니다. 이번 수정은 기존 대체 선정 정책을 변경하지 않습니다.

이전 0.3.18 검증: 81개 테스트·타입 검사·빌드·린트 통과, 브라우저320~1440px 및 KR/JP 히어로null 조합 확인. 이번 버전의 검증 결과는 VERIFICATION.md 상단에 기록합니다. 실제 운영 로그인/쓰기는 하지 않았습니다.
README 추가와 GitHub 커밋·푸시·머지는 하지 않았습니다.

## 추가 수정

- 홈 큐레이션 표지 보충용 도서 상세 호출을 제거했습니다. 응답의 book.thumbnailUrl→이미 캐시된 표지→동일ID 도서 검색 표지→기본 표지 순서이며 실제 도서 상세 방문의 조회수 집계는 유지합니다.
- 답글 알림은 GET /api/v1/comments/{commentId}/context로 reviewId/commentId를 받아 /reviews/{reviewId}?commentId={commentId}로 이동합니다. 댓글을 스크롤·포커스·강조하고 실패는 안내합니다.
- 이번 압축은 frontend만 포함합니다. 기존 서버에서도 도서 검색으로 표지를 보충하므로 표지용 백엔드변경은 필수가 아닙니다. 원래책과다른ID의검색이미지는쓰지않습니다. 댓글 context API는 서버 반영이 별도로 필요합니다. 답글 알림은 context API가 없으면 조회 오류를 안내합니다.

## 이번 버전 확인

- AI 초기 분석만 있는 책도 감정 점수 0.8→80%, 0→0%로 표시됩니다. 실제 리뷰 0개를 점수 없음으로 취급하지 않습니다.
- 감정별 독립 점수이므로 합계는 100%를 넘을 수 있습니다. 프론트에서 재계산하거나 합계를 정규화하지 않습니다. AI 점수 자체가 아직 없고 감정 결과도 비어 있으면 데이터 수집 중을 유지합니다.
- 독자 반응 하단의 중복 설명은 하나만 표시됩니다. 서버 설명이 없으면 집계 안내가 표시됩니다.

- 메인 하단 문장을 바꿔도 외부 높이와 세로선 위치가 동일합니다. 긴 문장은 안쪽 스크롤로 볼 수 있고, 문장에 포커스 후 방향키/Page Up·Down/Home·End로도 이동할 수 있습니다. 문장 글씨는16px 유지입니다.

## 감정 점수 출처 확인

- includesAiScore=true, reviewSample=0, 유효 점수 있음: AI 예상 감정 점수. 도서 정보에 근거한 AI 추정이라는 설명과 점수 표시.
- includesAiScore=true, reviewSample>0: AI·독자 반응 종합 점수. API가 계산한 혼합 점수를 그대로 표시.
- includesAiScore=false, reviewSample>0: 독자 감정 선택 비율. 복수 선택이므로 합계100% 초과 가능.
- includesAiScore=false, reviewSample=0이면 초기화된 감정 행이 있어도 데이터 수집 중. AI 포함 여부만 있고 유효 점수 행이 없는 경우도 수집 중.
- AI 출처와 점수는 서버 응답이 근거입니다. 서버가 AI 미포함으로 응답하면 프론트에서 AI 점수를 만들거나 출처를 추측하지 않습니다. 실제 저장된 AI 값/포함 플래그를 서버가 제공해야 표시할 수 있습니다.

## 이번 버전: AI 점수 표시와 설명 중복 제거

- AI 점수가 있는 책은 실제 독자 리뷰0개라도 감정 점수를 표시합니다. 출처에 AI만 반영을 명시합니다. 혼합/독자-only 상태도 각각 명시합니다.
- 본문 안내는 API insights.EMOTION_ANALYSIS 우선, 없거나 공백일 때만 프론트 안내를 표시합니다. 두 안내를 함께 붙이지 않습니다.
- AI 초기 리뷰의 평점과 감정별 AI 점수는 다른 데이터입니다. AI 리뷰만 있다는 이유로 감정 점수를 만들지 않습니다. API가 includesAiScore=false, reviewSample=0, 점수 없음으로 응답하면 감정 분석은 수집 중입니다. 사진 속 특정 책을 확인하려면 도서 URL의 ID와 해당 report 응답을 대조해야 합니다.


## 저장소 통합 검증 참고

# Frontend verification

Run commands from the repository's `frontend` directory, not the repository root.

```sh
npm ci
npm test
npm run build
npm run lint
npm run dev -- --port 5174 --strictPort
```

Open http://localhost:5174/ with Chrome zoom at 100%. The existing app scale remains 90%, with 105% on login.
The default development proxy uses the existing AWS API. Set `VITE_DATA_MODE=demo` for sample data.

## Report checks

- User profile: separate AI summary, up to four compact charts in one desktop row, and statistical explanations.
- Book detail: available pages follow the API `pages` order; tabs and previous/next switch charts and explanation together.
- Emotion and reaction charts fill the report width. Reader age/gender charts stay side by side.
- Single-page reports disable navigation; collecting data and pending summaries retain their own states.
- KR/JP switching preserves the selected report page.

## Book-review checks

- Display four cards per page on desktop using the same fixed-size component as home reviews.
- Keep cover aspect ratios and equal card/cover frames; use two columns on smaller screens and one below 361px.
- Replace cards when navigating; do not append reviews or use masonry.
- Use server cursors with `size=4`, without inventing a total page count.
- Verify previous, next, partial final pages, retry and KR/JP page selection.

## Integration

PR #83 contains the existing frontend/report baseline and current develop fixes.
Merge #83 first, then create the report branch from updated develop. After the report PR is merged, create the review branch from updated develop. Each PR targets develop and is verified before merging.
Keep main/develop protected, use English commit/PR text and preserve the existing API contract.
Authentication and private report browser checks use test responses rather than production writes.
