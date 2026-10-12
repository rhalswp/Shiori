# Neon 실제 DB 확인 결과

2026-10-12 Neon 콘솔의 SQL Editor에서 읽기 전용 SELECT로 확인했습니다.
계정 접근과 콘솔 SQL 연결은 성공했습니다. 이후 제공된 AWS API에서 동일한 장르·감정 ID와 이름도 확인했습니다.
동일 seed만으로 AWS datasource가 이 브랜치를 사용한다고 확정할 수는 없으며 서버 설정은 미확인입니다.

| 항목          | 실제 값                                                  |
| ------------- | -------------------------------------------------------- |
| 프로젝트      | Shiori / holy-tooth-39742084                             |
| 브랜치        | production / br-frosty-rain-b3mrwy3c                     |
| 데이터베이스  | neondb                                                   |
| PostgreSQL    | 18.6 (c021049)                                           |
| public 테이블 | 25개                                                     |
| Flyway        | V1–V19 모두 success=true                                 |
| 선택 장르     | KDC 0–9, ID1–10                                          |
| fallback 장르 | code=-1 / ID11 / 미분류. 메타 API에서 선택 대상으로 제외 |
| 감정          | 12개 seed                                                |

문서의 PostgreSQL16.14와 실제18.6이 다릅니다. DB 버전·구조는 변경하지 않았습니다.
리뷰 DRAFT의 book_id/title/content/rating nullable 구조와 books.toc/author_intro 컬럼을 확인했습니다.
개인 사용자 행, 비밀번호, 접속 비밀값은 조회하지 않았습니다.

## 테이블

ai_reports, book_emotions, books, comments, emotions, flyway_schema_history,
follows, genres, hashtags, image_cleanup_tasks, notification_settings,
notifications, review_bookmarks, review_emotions, review_hashtags, review_images,
review_likes, reviews, search_index_tasks, sentences, user_books, user_emotions,
user_genres, user_recommendations, users.

## 조회된 메타 seed

이 값은 확인 기록입니다. 프론트가 이 표를 상수로 요청에 사용하지 않고 매번 메타 API를 사용합니다.

| 장르 ID | code | 이름     |
| ------- | ---- | -------- |
| 1       | 0    | 총류     |
| 2       | 1    | 철학     |
| 3       | 2    | 종교     |
| 4       | 3    | 사회과학 |
| 5       | 4    | 자연과학 |
| 6       | 5    | 기술과학 |
| 7       | 6    | 예술     |
| 8       | 7    | 언어     |
| 9       | 8    | 문학     |
| 10      | 9    | 역사     |
| 11      | -1   | 미분류   |

| 감정 ID | 이름     |
| ------- | -------- |
| 1       | 위로     |
| 2       | 공감     |
| 3       | 감동     |
| 4       | 즐거움   |
| 5       | 설렘     |
| 6       | 긴장     |
| 7       | 슬픔     |
| 8       | 두려움   |
| 9       | 호기심   |
| 10      | 영감     |
| 11      | 동기부여 |
| 12      | 사색     |

## 수행한 SELECT

```sql
SELECT table_name,
       string_agg(column_name || ':' || data_type || ':' || is_nullable,
                  ', ' ORDER BY ordinal_position) AS columns
FROM information_schema.columns
WHERE table_schema = 'public'
GROUP BY table_name ORDER BY table_name;

SELECT 'server' AS kind, current_database() AS name,
       current_setting('server_version') AS detail
UNION ALL SELECT 'genre', id::text, code::text || ':' || name FROM genres
UNION ALL SELECT 'emotion', id::text, name FROM emotions
UNION ALL SELECT 'migration', version, description || ':' || success::text
FROM flyway_schema_history
ORDER BY kind, name;
```

INSERT, UPDATE, DELETE, DDL, 마이그레이션 실행은 수행하지 않았습니다.
