package com.shiori.book.config;

import com.shiori.book.service.BookContentsCleanupService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@ConditionalOnProperty(prefix = "shiori.book-contents-cleanup", name = "enabled", havingValue = "true")
public class BookContentsCleanupRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(BookContentsCleanupRunner.class);

    private final JdbcTemplate jdbcTemplate;
    private final BookContentsCleanupService service;
    private final Environment environment;

    public BookContentsCleanupRunner(
            JdbcTemplate jdbcTemplate, BookContentsCleanupService service, Environment environment
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.service = service;
        this.environment = environment;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (environment.getProperty("shiori.book-import.enabled", Boolean.class, false)) {
            throw new IllegalArgumentException("책소개 정제는 도서 적재와 별도로 실행해 주세요.");
        }

        int updated = 0;
        int skipped = 0;
        for (Map<String, Object> row : jdbcTemplate.queryForList(
                "SELECT id, title, contents FROM books ORDER BY id")) {
            Long bookId = ((Number) row.get("id")).longValue();
            if (service.clean(bookId, (String) row.get("contents"))) {
                updated++;
                log.info("책소개 정제 반영: bookId={}, title={}", bookId, row.get("title"));
            } else {
                skipped++;
            }
        }
        log.info("책소개 정제 완료: 반영={}, 제외·변경 없음={}", updated, skipped);
    }
}
