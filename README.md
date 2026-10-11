# Shiori

책을 탐색하고, 읽은 감정과 리뷰를 기록하며, 다른 독자의 독서 경험을 공유하는 서비스입니다.
이 저장소는 Shiori의 **Spring Boot 백엔드 API**를 관리합니다.

## 주요 기능

| 영역 | 기능 |
| --- | --- |
| 회원·인증 | 이메일 인증, 회원가입, 로그인, JWT 재발급, 프로필 관리 |
| 도서·검색 | 도서 상세 조회, 도서·리뷰·사용자 통합 검색, 검색어 자동완성 |
| 리뷰 | 리뷰 작성·임시저장·발행·삭제, 이미지 첨부, 감정·해시태그 기록 |
| 소셜 | 리뷰 좋아요·북마크, 댓글·답글, 사용자 팔로우 |
| 내 서재 | 읽고 싶은 책·읽은 책 목록 조회, 독서 목표, 사용자 리뷰 조회 |
| 메인 | 도서 큐레이션, 인기 리뷰, 추천 도서, 오늘의 문장 |
| 알림 | 알림 목록·미읽음 개수 조회, 일괄 읽음 처리, 수신 설정 |
| 데이터·AI | 도서관 정보나루 API 기반 도서 적재, Gemini 기반 AI 리뷰 생성 배치 |
| 분석 리포트 | 도서별 독자·감정·반응 분석, 사용자 독서 패턴·감정·선호 장르·최근 키워드 분석, AI 해석 |

도서 적재와 AI 리뷰 생성 배치는 별도 실행 옵션으로 활성화합니다. AI 리뷰 생성 배치는 기본 설정에서 비활성화되어 있습니다.
리포트의 AI 해석은 조회 후 비동기로 생성되며, 모든 Gemini API 호출은 GEMINI_ENABLED로 제어합니다.
세부 요청·응답과 정책은 아래 프로젝트 문서를 참고하세요.

## 기술 구성

| 구분 | 사용 기술·역할 |
| --- | --- |
| 언어·프레임워크 | Java 25, Spring Boot 4.1.1 |
| 빌드 | Gradle Wrapper, Groovy DSL |
| API·인증 | Spring MVC, Spring Security, JWT |
| 데이터베이스 | PostgreSQL, Spring Data JPA |
| 스키마 관리 | Flyway migration, Hibernate `ddl-auto: validate` |
| 인증 상태·캐시·호출 제어 | Redis: 인증 상태, 도서 리포트 캐시, 생성 잠금, Gemini 호출량 관리 |
| 검색 | Elasticsearch 9.4.5, Nori 한국어 분석 플러그인 |
| 이미지 저장 | AWS S3 |
| 이메일 | Spring Mail, SMTP |
| 외부 연동 | 도서관 정보나루 API, Gemini API |
| 테스트 | JUnit Platform, Spring Boot 테스트, Mockito |

PostgreSQL이 서비스 데이터를 저장하고 Elasticsearch가 검색용 문서를 관리합니다.
검색 색인과 이미지 삭제에 실패한 작업은 각각 `search_index_tasks`, `image_cleanup_tasks`에 기록해 재시도합니다.

## 로컬 실행

아래 명령은 저장소 루트에서 **Windows PowerShell**로 실행하는 예시입니다.

### 1. 준비 사항

- JDK 25 (`java -version`으로 확인)
- Docker Desktop 및 Docker Compose
- 개발용 PostgreSQL 데이터베이스와 접속 정보
- 이메일 인증을 사용할 경우 SMTP 계정
- 이미지 업로드를 사용할 경우 S3 버킷과 접근 권한

Gradle은 저장소의 Wrapper를 사용하므로 별도 설치가 필요하지 않습니다.
현재 Compose의 PostgreSQL은 `test-db` 프로필에 속한 **테스트용 DB**입니다. 일반 개발용 DB는 별도로 준비하세요.

### 2. 환경변수 설정

```powershell
Copy-Item .env.example .env
```

`.env`에 개발 환경의 값을 입력합니다. 다음 항목부터 설정하세요.

| 변수 | 설명 |
| --- | --- |
| `DB_URL` | JDBC 접속 주소. 예: `jdbc:postgresql://localhost:5432/shiori_local` |
| `DB_USERNAME`, `DB_PASSWORD` | 개발용 DB 계정·비밀번호 |
| `JWT_SECRET_BASE64` | 32바이트 이상의 키를 Base64로 인코딩한 값 |
| `REDIS_HOST`, `REDIS_PORT`, `REDIS_PASSWORD` | Redis 접속 설정 |
| `ELASTICSEARCH_URIS` | 기본값 `http://localhost:9200` |
| `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM` | SMTP 인증·발신 주소. Gmail은 앱 비밀번호 사용 |
| `AWS_REGION`, `AWS_S3_BUCKET` | 이미지 저장용 S3 리전·버킷 |
| `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY` | 환경변수 방식으로 AWS 인증 시 사용. 기본 자격증명 공급자도 지원 |
| `LIBRARY_NARU_API_KEY` | 도서 적재 시 필요한 도서관 정보나루 API 키 |
| `GEMINI_API_KEY`, `AI_REVIEW_ACCOUNT_ID` | AI 리뷰 생성 시 필요한 API 키·DB에 준비한 AI 계정 ID |
| `GEMINI_ENABLED` | 모든 Gemini 호출 활성화 여부. 기본 true; AI 없이 개발·테스트하려면 false |
| `GEMINI_MODEL` | 리뷰 배치와 리포트 해석이 공유하는 Gemini 모델 ID |
| `TEST_DB_PASSWORD` | Compose 테스트 DB 비밀번호 |

**현재 `.env.example`에는 `DB_URL`이 없으므로 직접 추가해야 합니다.**
`application.yaml`은 `DB_URL`을 사용하며, `DB_HOST`, `DB_PORT`, `DB_NAME`만 입력해도 JDBC 주소가 자동으로 만들어지지는 않습니다.

Spring Boot는 현재 구성에서 `.env`를 자동으로 읽지 않습니다.
IDE 실행 설정에 환경변수를 등록하거나, 아래 명령으로 `.env`의 `KEY=value` 항목을 현재 PowerShell 세션에 적용하세요.
이 예시는 여러 줄 값이나 셸 표현식 없이 단순한 `KEY=value` 형식으로 작성한 파일을 대상으로 합니다.

```powershell
Get-Content .env | ForEach-Object {
    $entry = $_.Trim()
    if ($entry -and -not $entry.StartsWith('#')) {
        $pair = $entry -split '=', 2
        if ($pair.Count -eq 2) {
            [Environment]::SetEnvironmentVariable(
                $pair[0].Trim(), $pair[1].Trim(), 'Process'
            )
        }
    }
}
```

개발용 JWT 키는 다음과 같이 생성해 `.env`의 `JWT_SECRET_BASE64`에 입력할 수 있습니다.

```powershell
$jwtKeyBytes = New-Object byte[] 32
$jwtKeyGenerator = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$jwtKeyGenerator.GetBytes($jwtKeyBytes)
[Convert]::ToBase64String($jwtKeyBytes)
$jwtKeyGenerator.Dispose()
```

`.env`와 실제 비밀번호·API 키는 Git에 커밋하지 않습니다.
리포트 AI 해석에도 `GEMINI_API_KEY`가 필요합니다. `AI_REVIEW_ACCOUNT_ID`는 리뷰 생성 배치에만 필요합니다.
공통 Gemini 호출 제한은 현재 분당 10회·일일 400회입니다. 프로젝트 내부 제한이며 제공자의 실제 할당량과는 별개입니다.
`shiori.ai-review.enabled=false`는 리뷰 생성 배치만 끕니다. 리포트 조회 중에도 외부 AI 호출을 막으려면 `GEMINI_ENABLED=false`로 설정하세요.
현재 S3 설정은 버킷 값이 비어 있으면 설정 검증에 실패하므로, 앱 실행 시에도 `AWS_S3_BUCKET`을 입력해야 합니다.

### 3. Redis와 Elasticsearch 실행

```powershell
docker compose --env-file .env up -d --build redis elasticsearch
docker compose ps
```

Elasticsearch 이미지는 Nori 플러그인을 포함하도록 빌드됩니다.
현재 Compose 설정은 로컬 개발용이며 Elasticsearch 인증이 비활성화되어 있습니다.
현재 `9200:9200` 포트 매핑은 로컬 접속으로 제한되어 있지 않습니다.
개인 PC에서 개발할 때는 Compose의 Elasticsearch 포트 매핑을 `127.0.0.1:9200:9200`으로 제한하는 것을 권장합니다.
서버 배포 시에는 인증·권한·TLS와 네트워크 접근 제한을 별도로 구성하세요.

### 4. 애플리케이션 실행

환경변수를 적용한 동일한 PowerShell 창에서 실행합니다.

```powershell
.\gradlew.bat bootRun
```

- 기본 API 주소: `http://localhost:8080/api/v1`
- 시작 시 Flyway가 DB migration을 적용하고 Hibernate가 Entity와 스키마의 일치 여부를 확인합니다.
- DB 계정에는 migration에 필요한 권한이 있어야 합니다. migration에는 `pg_trgm` 확장 생성이 포함됩니다.
- 시작 시 검색 인덱스를 확인하고, 새 인덱스가 생성되면 DB 데이터를 색인합니다.
- 초기 DB에는 장르·감정 메타 데이터가 준비되지만, 실제 도서·리뷰 데이터는 별도로 적재해야 합니다.

비로그인으로 접근 가능한 메타 API를 호출해 응답을 확인할 수 있습니다.

```powershell
Invoke-RestMethod http://localhost:8080/api/v1/meta/genres
Invoke-RestMethod http://localhost:8080/api/v1/meta/emotions
```

로그인이 필요한 API에는 `Authorization: Bearer <accessToken>` 헤더를 사용합니다.

## 분석 리포트

| API | 내용 |
| --- | --- |
| `GET /api/v1/books/{bookId}/report` | 도서별 독자 분석·감정 분포·독자 반응과 AI 요약 |
| `GET /api/v1/users/{userId}/report` | 사용자 독서 패턴·감정별 기록량·선호 장르·최근 키워드와 AI 코멘트 |

통계는 DB 데이터로 계산하고 AI는 집계 결과의 해석을 생성합니다.
첫 응답에서는 `aiSummary` 또는 `aiComment`가 `null`일 수 있습니다. 생성 완료 후 다시 조회하면 AI 해석이 포함됩니다.
AI 비활성화·호출 실패·호출량 제한 시에는 AI 필드가 항상 채워지는 것으로 가정하지 않습니다.

- 도서 리포트는 Redis에 24시간 유효한 결과를 캐시합니다. 분석 데이터가 없으면 `pages`에 `DATA_COLLECTING`을 반환합니다.
- 사용자 리포트는 PostgreSQL에 저장하며 발행 리뷰가 5개 미만이면 `204 No Content`를 반환합니다.
- 사용자 리포트는 저장 결과가 만료되거나 마지막 집계 이후 신규 발행 리뷰가 3개 이상이면 갱신합니다.
- AI 해석 생성에는 중복 실행 방지와 실패 후 재시도 제어가 적용됩니다.

## 테스트·빌드

전체 테스트에는 실제 DB를 사용하는 통합·동시성 테스트가 포함됩니다.
**개발·운영 데이터베이스와 분리된 테스트 DB**를 사용하고, 필요한 Redis·Elasticsearch도 준비하세요.
현재 저장소에는 별도 테스트용 `application.yaml`이 없으므로 테스트 프로세스에 접속 환경변수를 전달해야 합니다.

```powershell
# TEST_DB_PASSWORD를 설정한 후 실행
docker compose --env-file .env --profile test-db up -d postgres redis elasticsearch

# 테스트 중 외부 AI 호출 비활성화
$env:GEMINI_ENABLED = 'false'

# 현재 세션의 접속 대상을 테스트 DB로 변경
$env:DB_URL = 'jdbc:postgresql://localhost:5433/shiori_test'
$env:DB_USERNAME = 'shiori_test'
$env:DB_PASSWORD = $env:TEST_DB_PASSWORD

.\gradlew.bat test
```

테스트 이후 앱을 다시 실행할 때는 개발용 DB 환경변수를 다시 적용하세요.
AI 해석을 사용하는 개발 환경으로 돌아갈 때는 GEMINI_ENABLED도 다시 설정하세요.
테스트 결과 보고서는 `build/reports/tests/test/index.html`에서 확인할 수 있습니다.

```powershell
# 특정 테스트만 실행하는 예시
.\gradlew.bat test --tests "com.shiori.book.entity.BookMappingTest"

# 테스트를 포함한 전체 빌드
.\gradlew.bat build
```

## 프로젝트 구조

```text
src/main/java/com/shiori/
├── auth/           # 회원가입·로그인·이메일 인증
├── user/           # 프로필·팔로우·내 서재·독서 목표
├── book/           # 도서·감정 집계·분석 리포트·외부 도서 적재
├── review/         # 리뷰·이미지·댓글·좋아요·북마크
├── search/         # 검색 문서·조회·색인·재시도
├── main/           # 메인 화면 데이터 조회
├── notification/   # 알림·수신 설정
├── ai/             # AI 리뷰·리포트 해석·공통 Gemini 클라이언트·호출량 제어
├── sentence/       # 문장 데이터
├── genre/          # 장르 데이터
├── emotion/        # 감정 데이터
├── meta/           # 장르·감정 메타 API
└── global/         # 보안·공통 응답·예외·스토리지

src/main/resources/
├── application.yaml
└── db/migration/   # Flyway 스키마 변경 이력

src/test/           # 단위·통합·동시성 테스트
docker/             # Elasticsearch 이미지 구성
```

도메인 안에서 `controller`, `service`, `repository`, `entity`, `dto` 등의 역할로 구분합니다.
각 도메인에 필요한 역할만 두며, DTO는 요청과 응답을 분리합니다.

## 프로젝트 문서

| 문서 | 내용 |
| --- | --- |
| [기능명세서](https://drive.google.com/file/d/1_ZkZs0wiGsg1unDfNi7SORNaK7zoInmA/view) | 화면·기능별 요구사항 |
| [REST API 명세](https://drive.google.com/file/d/1l-iBeaVypRSr0n1hWjVlk6M9q6LBv8U0/view) | 엔드포인트·인증·요청·응답·오류 규약 |
| [테이블 명세서](https://drive.google.com/file/d/12AwTCaexe5Wy2qMhzlEGJ0fy3-ogZvI6/view) | 데이터 모델·관계·제약조건 |
| [코딩 규칙](https://drive.google.com/file/d/1UV6dUnd_E6Fy3bsNbVzzQxZyuIiZzgar/view) | 명명·계층별 책임·Flyway 작성 규칙 |
| [협업 규칙](https://drive.google.com/file/d/1P-K8lVoPBh9NUmPHFnN_aapZ-whA63Aa/view) | 브랜치·커밋·PR·명세 변경 절차 |
| [기능 항목 템플릿](https://drive.google.com/file/d/1K_xOucIz_z94isXlXefd-VGGAb8VC-Z_/view) | 개발·테스트 메모, 결정 사항과 후속 작업 |

Drive 문서는 접근 권한이 필요할 수 있습니다. 기능명세서는 로컬 작업본도 함께 관리합니다.
API·DB 변경 시 해당 명세를 함께 검토하고, 코드와 문서에 차이가 발견되면 팀과 확인해 반영합니다.

## 협업

- 최신 `develop`에서 `feature/*`, `fix/*`, `refactor/*`, `chore/*`, `docs/*` 브랜치를 만듭니다.
- 작업 브랜치는 PR을 통해 `develop`에 병합하고, 통합 확인 후 `main`에 반영합니다.
- `main`, `develop`에 직접 Push하지 않습니다.
- 하나의 PR에는 하나의 명확한 작업 목적을 담고 관련 테스트 결과를 기록합니다.
- 이미 공유·실행된 Flyway migration은 수정하지 않고 새 버전으로 변경합니다.
- 엔드포인트·응답·오류 코드·인증 정책 변경은 팀 확인과 명세 수정 후 반영합니다.

## 실행 중 문제 확인

| 증상 | 확인할 내용 |
| --- | --- |
| `DB_URL` 설정 오류·DB 연결 실패 | `.env`에 JDBC 주소가 있는지, 실행 프로세스에 환경변수가 적용됐는지 확인 |
| JWT 키 오류 | Base64 형식과 디코딩 후 32바이트 이상인지 확인 |
| Flyway 실행 실패 | DB 권한·기존 migration 이력·버전 중복·`pg_trgm` 설치 권한 확인 |
| 검색 초기화 실패 | Elasticsearch 실행 여부·9200 포트·Nori 플러그인 포함 이미지 사용 여부 확인 |
| 기존 데이터가 검색되지 않음 | 필요 시 `SEARCH_REINDEX_ON_STARTUP=true`로 재시작해 전체 색인 후 값을 다시 해제 |
| 이메일 발송 실패 | SMTP 설정·앱 비밀번호·발신 주소 확인 |
| 이미지 업로드 실패 | S3 버킷·리전·AWS 자격증명·버킷 접근 권한 확인 |
| 리포트 AI 해석이 없음 | 비동기 생성 여부·GEMINI_ENABLED·API 키·모델·호출량 제한·로그 확인 후 재조회 |
| 사용자 리포트가 204 반환 | 해당 사용자의 발행 리뷰가 5개 이상인지 확인 |

전체 재색인은 데이터량에 따라 시간이 걸릴 수 있습니다. 요청 실패 원인은 애플리케이션 로그에서도 확인하세요.
