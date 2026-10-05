package com.shiori.book.config;

import com.shiori.book.service.BookAuthorCleanupService;
import com.shiori.book.support.LibraryNaruBookMapper;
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
@ConditionalOnProperty(prefix = "shiori.book-author-cleanup", name = "enabled", havingValue = "true")
public class BookAuthorCleanupRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(BookAuthorCleanupRunner.class);

    private final JdbcTemplate jdbcTemplate;
    private final BookAuthorCleanupService service;
    private final LibraryNaruBookMapper mapper;
    private final Environment environment;

    public BookAuthorCleanupRunner(
            JdbcTemplate jdbcTemplate, BookAuthorCleanupService service,
            LibraryNaruBookMapper mapper, Environment environment
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.service = service;
        this.mapper = mapper;
        this.environment = environment;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (environment.getProperty("shiori.book-import.enabled", Boolean.class, false)) {
            throw new IllegalArgumentException("저자 정제는 도서 적재와 별도로 실행해 주세요.");
        }

        int updated = 0;
        int skipped = 0;
        for (Map<String, Object> row : jdbcTemplate.queryForList(
                "SELECT id, isbn, title, author FROM books ORDER BY id")) {
            Long bookId = ((Number) row.get("id")).longValue();
            String before = (String) row.get("author");
            if (service.clean(bookId, before)) {
                updated++;
                log.info("저자 정제 반영: bookId={}, isbn={}, title={}, 기존={}, 정제={}",
                        bookId, row.get("isbn"), row.get("title"), before, mapper.normalizeAuthor(before));
            } else {
                skipped++;
            }
        }
        log.info("저자 정제 완료: 반영={}, 제외·변경 없음={}", updated, skipped);
    }
}
