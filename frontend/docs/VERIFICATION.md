# 검증 결과 — 현재 v0.3.2 (이전 버전 기록 포함)

2026-10-12, Node v24.19.0 / Vite8.0.13 / Vitest5.0.3 기준입니다.

| 확인                      | 결과                                            |
| ------------------------- | ----------------------------------------------- |
| TypeScript                | 통과 (`npm run build`도 tsc 포함)               |
| Oxlint                    | 오류 없이 통과                                  |
| Vitest                    | 3개 파일, 16개 테스트 통과                      |
| Vite production build     | 성공                                            |
| Neon 콘솔 SQL             | 스키마25테이블·meta seed·Flyway V1–19 조회 성공 |
| 로컬 Vite → AWS 프록시    | 장르·감정·도서 조회200, 비로그인 재발급401 확인 |
| AWS 실제 API 응답         | 공개 도서·리뷰·검색·홈·리포트200 확인           |
| AWS 서버→지정 Neon DB     | 서버 설정·로그 미확인                           |
| 실사용 로그인·업로드·쓰기 | 실제 테스트 계정 통합 검증 미수행               |

## 자동 테스트 범위

- KR/JP 표시와 언어 복원, 고정 리뷰 쓰기 버튼 제거.
- 필터 선택·작성 내용·이탈 취소·본문 포커스 이동 유지.
- 공통 응답의 204와 200 data:null 구별, 서버 오류 fields 보존.
- 동시 토큰 재발급 공유와 실패 처리, signup Refresh 쿠키 가정 제외.
- Multipart repeated files 및 Content-Type boundary 처리.
- 실제 메타 ID 사용, opaque cursor 유지·중복 제거·필터 초기화.
- DRAFT/PUBLISHED 검증과 정수 평점·출생 연도 범위.
- API 모드 도서 필터 요청, 언어 변경 후 선택 유지.
- 리뷰 발행 DTO의 bookId/emotionIds/status, isbn 제외.
- 서버409 후 작성 내용 유지, 신규 임시저장 ID로 다음 PUT 수행.

API 테스트는 fetch를 대체한 계약·컴포넌트 테스트입니다.
Vitest는 실제 서버 대신 fetch를 대체합니다. 별도로 실제 AWS 공개 조회와 비로그인 재발급401을 확인했으며,
Neon에 테스트 데이터를 등록·삭제하지 않았습니다.
새 프론트의 실제 브라우저 픽셀 배치·모바일 렌더링은 이번 검증에 포함하지 않았습니다.
원본 디자인 유지와 별개로 실제 API의 긴 제목·누락 이미지·오류 문구는 운영 URL에서 확인해야 합니다.

초기 JS 번들565.94kB에 Vite의500kB 안내가 남아 있습니다.
페이지·차트 지연 로딩은 적용되어 있고 빌드 실패는 아닙니다.

## 목록·큐레이션 수정 확인

- 큐레이션의 등록 도서 표지 사용과 장르·감정 각각의 선택 유지 확인.
- 장르 더보기에서 genre 이름 전달 및 탐색 API genreIds ID 매핑 확인.
- JP 전환 후 감정 더보기에서도 mood 이름 전달·emotionIds ID 매핑·선택 칩 확인.
- 목록 CSS의 고정 크롭 비율 제거와 반응형 컬럼 배치 적용.
- 이 실행 환경의 브라우저는 개발 서버 localhost에 접근할 수 없어
  최종 픽셀 배치와 모바일 스와이프의 실제 브라우저 재확인은 완료하지 못했습니다.
  자동 검증은 컴포넌트 동작·필터 전달·타입·빌드에 해당합니다.

홈 인기 리뷰의3열 Grid 배치 수정은 타입 검사·빌드로 확인했습니다. 기존16개 동작 테스트 결과는 직전 버전 기준입니다.

탐색 목록3열 Grid 수정은 타입 검사·빌드로 확인했습니다. 이미지 크롭 관련 설정은 변경하지 않았습니다.

## 0.2.5 배치 수정

- 탐색·서재·프로필은3열 측정식 Masonry와 좌우 여백을 적용. 카드 이미지·화면 폭 변경을 관찰합니다.
- 메인 배너4슬라이드 언어 변경 후 선택 유지·연결 버튼, 문장2개씩 넘기기·도서 연결·빈 목록 확인.
- 마이페이지 실제 데이터 기반 목표 진행률, 월별 선 차트와 오른쪽 설명 적용.
- 타입 검사·린트·전체18개 동작 테스트·프로덕션 빌드 확인.
- 이 환경에는 사용 가능한 로컬 브라우저 실행 파일이 없어 최종 픽셀 배치·이미지 로딩 후 Masonry 좌표는 실제 브라우저에서 재확인해야 합니다.

## 0.2.6 목록 여백·빈 공간 배치

- 상단 제목·필터·탭은 원래 폭, 카드 목록만 최대912px 가운데 정렬.
- 첫 행은 왼쪽부터, 이후 가장 짧은 열부터 채우며 같은 높이는 오른쪽 우선.
- 카드 높이가 바뀐 후 다음 카드의 열 이동, 같은 높이의 오른쪽 우선,2열로 변경 시 재배치의 좌표를 DOM 측정 대체 테스트로 확인.
- 타입 검사·린트·전체19개 테스트·빌드 통과. 실제 브라우저 픽셀 검증은 포함하지 않았습니다.

## 0.2.7 확인

- 타입 검사·린트·22개 테스트·프로덕션 빌드 통과. Chart.js 4.5.1 설치.
- 실제 AWS 인기 리뷰 조회200, 반환 순서 유지 및 좋아요 단순 내림차순과 다름을 확인. 산식 검증과 DB 쓰기는 하지 않았습니다.
- API 인기 리뷰 순서/순위 표시와 홈 섹션 교체 회귀 테스트 추가.
- 도서 리포트의 연령/성별/감정 데이터 분리, 공개 pages 항목 유지 및 개인 실제 count 사용·수집 중 상태 테스트 추가.
- 로컬 Chromium의 데모 화면1440×1000:사이트 zoom0.8, 컨텐츠984px, 탐색4열, 카드 겹침0개.
- 도서3개 및 마이페이지4개 Chart.js canvas 렌더링, 프로필 리뷰/서재 각4개 카드와 이미지 표시 확인.
- 문장 모달 중앙 정렬, 실제 포인터로 책 검색/선택, 입력 이중 테두리0px 확인.
- 댓글 입력창과 버튼의 영역이 겹치지 않음 확인.
- 모바일390×844:zoom1,2열,가로 넘침 없음. 페이지 JavaScript 오류0개.
- 화면 검증은 데모 모드입니다. 실제 계정으로 댓글/문장 등록, 개인 API 차트/서재 동작까지 검증한 것은 아닙니다.
- 테스트 브라우저의 한국어 폰트 환경이 제한되어 최종 한글 타이포그래피의 픽셀 일치는 검증 범위에 포함하지 않았습니다.
- Chart.js 코드는 공식 integration/doughnut 문서를 참고했습니다. https://www.chartjs.org/docs/latest/getting-started/integration.html , https://www.chartjs.org/docs/latest/charts/doughnut.html

## 0.2.8 확인

- 타입·린트·빌드·전체22개 테스트 통과.
- 감정/반응만 있는 실제 API 형태에서도 두 차트가 같은 리포트 행에 속하는 회귀 검증 추가.
- Chromium 데스크톱1440px/zoom0.8에서 홈 인기 리뷰3개의 top/bottom 동일, 큐레이션도 동일 높이 확인.
- 탐색4열에서 임시로 서로 다른 카드 높이를 주어 다음 카드가 짧은 열로 이동하는 것을 확인. 겹침0개. 운영 카드의 비율/높이를 강제 변형하지 않음.
- 개인 리포트4개 카드의 top/bottom 동일, 가로 한 행.
- 프로필 트리거와 팝업 right 좌표1212px로 동일. 팝업 top은 트리거 bottom보다8px 아래.
- 서재/나의 리뷰 각4개 카드와 이미지 표시 유지, 최대920px 크기 확대.
- 데모 브라우저의 페이지 JS 오류0개, 모바일390px 가로 넘침 없음, 문장/댓글 UI 확인 유지.
- 실제 인증 API 등록·개인 리포트 서버 응답의 운영 검증 및 한국어 폰트 픽셀 일치는 검증 범위에 포함하지 않았습니다.

## 0.2.9 확인

- 타입·린트·빌드 및22개 테스트 통과.
- Chromium 홈에서 표지 이미지 폭과 부모 폭이 동일함 확인. 예:227.39px/227.39px. 고정 높이/안쪽 이미지 padding 없음.
- 홈 리뷰/큐레이션은 같은 행 top/bottom을 유지하고 독립 열 쌓기 없음.
- 공통 API 결과 카드 fixture: 글 영역18px/20px 패딩, 제목 bottom590.78px → 요약 top598.78px → 작성자 top644.81px, 겹침 없음.
- 서재/리뷰 검색/도서 정보가 없는 리뷰에서 동일 결과 카드 사용. 이미지와 제목의 이동 대상 및 서재 읽음 처리 유지.
- 탐색4열에서 서로 다른 카드 높이에 따른 재배치·겹침0, 프로필 메뉴 위치, 모바일390px 넘침 없음도 유지 확인.
- DOM/Canvas 배치는 로컬 Chromium에서 확인했습니다. 카드 fixture는 실제 서버 데이터 조회 결과가 아닌 표시 구조의 검증입니다. 한국어 폰트 픽셀 일치·실제 인증 API 쓰기는 포함하지 않았습니다.

## 0.3.0 베스트 책 확인

- 타입·린트·프로덕션 빌드와7개 파일27개 테스트 통과.
- 장르 리뷰 수 우선·평균 평점·찜 수·ID 동점 기준, 감정 점수 우선·0.3 임계값·후속 동점 기준을 데모 정렬의 순수 함수로 확인. 입력 배열을 변경하지 않고 최대10권 반환.
- API 모드는 익명 조회, 장르/감정 중 하나의 실제 ID 전달, 서버 순서 유지, 최대10권,0.00 평점 표시, 빈 목록, 더보기 필터 전달, 일본어 전환 후 선택 유지 테스트. 둘 다/둘 다 없음/비양수/비정수 입력은 요청 전에 거절하고 알 수 없는 양수 ID는 서버로 전달.
- 실제 공개 AWS `/meta/genres`, `/meta/emotions`, `/main/best-books?genreId=8`, `/main/best-books?emotionId=2` 모두200. 언어 장르는 빈 목록, 공감 감정은7권과 카드 통계 필드 확인. 서버 선정 알고리즘의 내부 코드·merged_score는 직접 검증하지 않았으며 사용자 제공 기준과 서버 반환 순서를 사용.
- Chromium fixture 화면1440×1000:10개 카드가5열×2행, 첫5개 top202.59px/다음5개 top599.27px. 감정 전환 시 서버 순서3,1,2 유지. JP 선택 유지, 다른 장르 빈 상태0개 확인.
- 모바일390px:2열,문서 폭390px로 가로 넘침 없음. 브라우저 JavaScript 오류0개. 모든 best-books 요청에 Authorization 없음.
- 브라우저 확인은 API 형태의 대체 응답이며 실제 인증 계정 쓰기·한국어 폰트 픽셀 일치는 포함하지 않음. 추가 의존성 없음.

## 0.3.1 숫자 배지·표지 크기 확인

- 타입·린트·프로덕션 빌드와27개 테스트 통과. 기존 인기 리뷰 회귀 검증을 숫자 배지 없음/서버 순서 유지로 갱신.
- 베스트 표지 전용2:3 프레임과 contain 적용. 다른 홈 목록이나 탐색의 이미지 규칙은 변경하지 않음.
- Chromium API fixture: 세로200×300/180×360·정사각300×300·가로400×220·이미지404 대체 표지를 포함한10개 프레임을 확인. 프레임151.36×227.03px(반올림 오차0.04px 이내), 모든 이미지 contain, 같은 행의 아래 순위 시작 높이 동일.
- 인기 리뷰 카드3개/숫자 배지0개, 모바일390px2열/가로 넘침 없음, JP 선택 유지, 페이지 JS 오류0개. 대체 응답과 제한된 폰트 환경에서의 배치 확인이며 운영 계정 쓰기는 포함하지 않음.

## 0.3.2 배율·카드 폭·리포트 확인

-8개 파일29개 테스트·타입·린트·프로덕션 빌드 통과. Recharts 검색 결과는 src/tests/package/package-lock에서0건.

- 서버 AI 요약을 별도 표시하고 null이면 대기 안내. pages가 허용하지 않는 요약·insights·차트는 숨김. 도서 DATA_COLLECTING 유지.
- 사용자 월별 합계31권과 공개 리뷰 표본20개를 독립적으로 표시하는 대체 응답 검증. 실제 AI 요약/통계 설명을 분리하고 pages 순서/키워드 시작일/생성·유효 시각을 확인.
- 해설 탭·이전/다음·Home 키·일본어 전환 후 선택 유지와 도서 서버 insights·상위 감정·해시태그 표시 확인.
- 제공된 마크다운은 위젯 HTML의 중간에서 잘려 API 예시 본문이 없었습니다. 현재 DTO와2026-10-12 API 명세로 구현하고 직접 구성한 계약 형태의 대체 응답으로 검증했습니다.
- Chart.js 반응형 컨테이너 구성 참고: https://www.chartjs.org/docs/latest/configuration/responsive.html
- Chromium1440px: body zoom0.9, 로그인1.05, 회원가입0.9. 로그인 문서 폭1440px로 가로 넘침 없음. 홈 추천/인기 리뷰255.83px, 장르/감정255.81px로 동일한 카드 폭(소수점 반올림 차이).
- 사용자 리포트4개 Chart.js 카드의 top256.67px·height290.11px 동일, canvas4개 모두 렌더링. 별도 AI 요약/항목별 탭/도서 insights/상위 감정/키워드/메타 시각과 JP 선택 유지 확인.
- 모바일390px: 일반/로그인/리포트 zoom1, 문서 폭390px,가로 넘침 없음. 브라우저 JS 오류0개. 브라우저 리포트는 직접 구성한 API DTO 대체 응답이며 실제 인증 사용자 요청·한국어 폰트 픽셀 일치는 확인 범위 밖.

## 0.3.7 verification — 2026-10-15

- 36 interaction tests pass, with TypeScript, production build and Oxlint checks.
- Book-report tabs, previous/next, server page order, pending summary, duplicate/excluded pages and KR/JP selection pass.
- Emotion/reaction chart cards occupy the report width (1107px at a 1440px viewport), with a 380px canvas before app zoom; mobile canvas height is 300px.
- User summary and four compact charts remain intact. Manager goal-route and sentence-refresh fixes are preserved.
- Cursor reviews advance 4 -> 4 -> 1 -> previous 4 without appending; retry uses the failed cursor.
- Browser viewport checks at 1440/1024/800/600/390/320px confirm equal card/cover frames, uncropped covers and no document overflow after responsive chart resizing.
- Browser API checks use contract-shaped test responses. No production account login or API writes are part of validation.
- Existing bundle-size advisory remains; build succeeds. Frontend README and local dependencies/build output are excluded.
