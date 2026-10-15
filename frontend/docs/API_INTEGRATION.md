# API 구현 및 AWS 연동

## 기준 문서

| 자료                   | 확인한 버전                      | 반영                                         |
| ---------------------- | -------------------------------- | -------------------------------------------- |
| REST*API*명세.md       | 2026-10-12 갱신, develop b71abeb | `/api/v1`, DTO, 인증·페이지·오류 계약        |
| 테이블\_명세서.md      | Drive 수정 2026-10-10            | 테이블 구조·nullable·스키마 제약             |
| 기능명세서.xlsm        | Drive 수정 2026-10-04            | 이전 자료와 파일 SHA256 동일, 기능 변경 없음 |
| Neon production/neondb | 2026-10-12 직접 조회             | 25개 테이블, 메타 seed, V1–V19 성공          |

조회한 REST·테이블 문서는 `docs/reference/`에 원문으로 포함했습니다.
AWS API URL은 `https://myshiori.duckdns.org/api/v1`이며 공개 API 실제 응답을 확인했습니다.
배포 커밋·datasource 환경설정은 서버 소스나 운영 로그를 통해 별도 확인해야 합니다.

## 연결 구조

프론트의 요청 대상은 AWS 팀 API입니다. DB 접근은 해당 백엔드의 기존 업무 로직을 사용합니다.
새로운 임시 백엔드나 DB 직결 코드를 추가하지 않았습니다.

개발 기본값은 실제 API 모드, `/api/v1`, `https://myshiori.duckdns.org`입니다.
프론트만 localhost:5173에서 실행하고 AWS API에 개발 프록시로 연결합니다.
배포: 동일 origin의 `/api/v1` 프록시 또는 실제 HTTPS API 기본 주소를 빌드 시 설정합니다.
Vite의 `VITE_` 환경변수는 클라이언트에 공개되므로 DB 자격증명은 포함하지 않습니다.

## 반영한 계약

| 기능     | 구현 내용                                                                          |
| -------- | ---------------------------------------------------------------------------------- |
| 응답     | success/data/error/timestamp 래퍼. 204와 200 data:null 분리                        |
| 인증     | 메모리 Bearer 토큰, HttpOnly Refresh 쿠키, 동시 401 재발급 1회, 실패 시 만료 처리  |
| 회원가입 | accessToken 수신, signup에 없는 Refresh 쿠키를 있다고 가정하지 않음                |
| 메타     | `/meta/genres`, `/meta/emotions` 응답 ID 사용. KDC 장르와 실제 감정 문구의 JP 번역 |
| 검색     | BOOK / REVIEW / USER만 통합 검색. 해시태그는 별도 탐색                             |
| 페이지   | 서버 page=0부터. 탐색 리뷰는 opaque cursor와 hasNext, 중복 ID 병합                 |
| 리뷰     | DRAFT / PUBLISHED, bookId 사용, isbn 전송 제외, 별점 1–10 정수                     |
| 이미지   | repeated multipart `files`, 업로드 응답 imageIds 및 thumbnailImageId 전송          |
| 찜·읽음  | 찜 204 처리. 읽음은 서버 isRead/isWished 확인 후 표시                              |
| 댓글     | 1000자 제한, 실제 replyToCommentId, 서버 삭제 표시 유지                            |
| 문장     | 요청 원문 최대 50자, 연결할 등록 도서 ID 사용                                      |
| 설정     | 실제 PATCH·업로드·비밀번호·탈퇴. 요청에 DB version 필드를 추가하지 않음            |
| 알림     | notifications/page/size/hasNext, unread 별도, 모두 읽음 API와 더 보기              |
| 리포트   | 서버 pages 순서, 실제 값으로 차트, AI null·수집 중·사용자 204 처리                 |

HTTP 응답 래퍼 형태는 실행 시 검사하지만 모든 DTO의 개별 필드를 런타임 스키마로 검증하는 것은 아닙니다.
네트워크 요청은 사용자 입력·서버 상태에 따라 실패할 수 있으며 오류 시 작성 내용은 보존합니다.

## 명세에 없는 동작

개별 알림 읽음 API가 없어 모두 읽음만 서버에 반영합니다.
COMMENT 알림의 targetId는 댓글 ID입니다. 댓글 ID로 부모 리뷰를 찾는 API가 없어
리뷰 ID로 잘못 이동하지 않고 해당 알림 메시지를 보여줍니다.
프로필 기본 이미지 복원 endpoint가 없어 API 모드에서 해당 버튼은 표시하지 않습니다.
AI 생성 상태 polling endpoint는 임의로 추가하지 않았습니다.

## AWS 서버에서 확인할 사항

1. API URL 확인 완료. 배포 커밋과 Swagger/OpenAPI는 별도 확인.
2. `/api/v1/meta/genres`, `/meta/emotions`, `/books`로 공개 조회를 확인.
3. AWS 서버의 datasource가 지정된 Neon production/neondb를 가리키는지 확인.
4. 실제 프론트 origin을 CORS에 지정하고 Authorization·Content-Type, 필요한 메서드,
   credentials 요청을 허용. credentials를 사용할 때 origin `*`는 사용하지 않음.
5. 명세의 Refresh 쿠키 Path=/api/v1/auth, SameSite=Lax, HttpOnly와 배포 HTTPS 조건 확인.
   서로 다른 site의 fetch에서는 SameSite=Lax 쿠키가 전달되지 않을 수 있으므로
   프록시로 동일 origin 제공을 먼저 검토. 현재 클라이언트가 인증 보호를 바꾸지 않음.
6. 로그인 → 재발급 → 로그아웃, 이미지 저장, 사용자별 쓰기 권한은 실제 테스트 계정으로 확인.

Neon DB는 PG18.6이며 문서에는16.14로 기재되어 있습니다.
AWS에서 사용하는 드라이버·Flyway 버전과 지원 범위는 백엔드 소스를 확인한 후 검토해야 합니다.
DB 비밀번호를 채팅이나 프론트 파일에 전달할 필요는 없습니다.
DB 설정이 이미 배포 서버에 있다면 새로 만들거나 재설정하지 않습니다.

## 공식 참고

- [Vite 환경변수](https://vite.dev/guide/env-and-mode)
- [Spring CORS](https://docs.spring.io/spring-framework/reference/web/webmvc-cors.html)
- [Spring datasource](https://docs.spring.io/spring-boot/how-to/data-access.html)

## 실제 서버 확인 — 2026-10-12

- 장르 10개, 감정 12개, 도서219개 목록 응답의 ID·스키마 확인.
- 도서 상세·리포트·문장, 리뷰 탐색·상세·댓글, 공통 홈·인기·큐레이션·추천 조회200.
- 통합 BOOK/REVIEW/USER 검색·검색 제안·관련 태그 조회200.
- 비로그인 본인 조회와 Refresh 재발급은401 UNAUTHORIZED로 확인.
- OPTIONS /auth/login에 localhost:5173 및 기존 Sites origin을 지정하면401,
  Access-Control-Allow-Origin 없이 응답. 현재 브라우저 직접 API 호출은 CORS가 해결되지 않은 상태.
- 사용자가 프론트만 로컬 실행을 선택했으므로 서버의 인증·CORS 설정은 변경하지 않고
  같은 origin 개발 프록시로 요청을 전달함.
- mainTag가 없을 때 실제 related-tags 응답은 null이어서 DTO nullable 반영.
- 홈 인기 도서는 첫 번째 메타 ID를 고정하는 대신 실제 hero의 장르 ID를 사용.

Vite 개발 프록시를 실제로 실행해 장르·감정·도서 응답200과 비로그인 재발급401도 확인했습니다.

## v0.3.2 리포트 표시

도서 `aiSummary`와 사용자 `aiComment`는 별도 AI 요약 섹션에 표시합니다. null이면 생성 대기 안내를 표시하며 차트는 계속 볼 수 있습니다. book `pages`가 DATA_COLLECTING이면 데이터 수집 안내를 유지합니다. 사용자204는 기존 데이터 부족 안내를 사용합니다.

도서는 `insights`의 해당 활성 페이지 설명과 `sampleSize`, `primaryGroups`, `reviewSample`, `includesAiScore`, `topEmotions`, `topHashtags`를 해설에 연결합니다. 사용자는 존재하지 않는 `insights` 필드를 추가하지 않고 실제 monthly/count·공개 리뷰 표본·장르별 count·감정 선택 count·최근 키워드의 집계 기준을 설명합니다. 서버 AI 문구와 프론트 통계 설명은 구분됩니다.

해설 탭은 실제 `pages`의 순서와 활성 항목만 사용하며 페이지 이동 때 재조회/추가 AI 호출을 하지 않습니다. `generatedAt`, `expiresAt`, `recentKeywordFrom`을 사용하고 없는 시각을 임의 생성하지 않습니다. 서버가 AI를 보충한 응답은 기존 재조회에 반영되며 별도의 자동 AI 폴링은 추가하지 않았습니다.
