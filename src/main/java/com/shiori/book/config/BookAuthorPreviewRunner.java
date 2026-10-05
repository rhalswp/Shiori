package com.shiori.book.config;

import com.shiori.book.support.LibraryNaruBookMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Component
@ConditionalOnProperty(
        prefix = "shiori.book-author-preview",
        name = "enabled",
        havingValue = "true"
)
public class BookAuthorPreviewRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(BookAuthorPreviewRunner.class);

    private final JdbcTemplate jdbcTemplate;

    private final LibraryNaruBookMapper mapper;

    public BookAuthorPreviewRunner(JdbcTemplate jdbcTemplate, LibraryNaruBookMapper mapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.mapper = mapper;
    }

    @Override
    @Transactional(readOnly = true)
    public void run(ApplicationArguments args) {
        if (args.containsOption("book-import-file")) {
            throw new IllegalArgumentException("저자 미리보기는 도서 적재와 별도로 실행해 주세요.");
        }

        int[] counts = new int[2];
        // 엔티티를 수정하지 않고, 저자 비교에 필요한 컬럼만 조회한다.
        jdbcTemplate.query("SELECT id, isbn, title, author FROM books ORDER BY id",
                (RowCallbackHandler) row -> {
                    counts[0]++;
                    String before = row.getString("author");
                    String after = mapper.normalizeAuthor(before);
                    if (!Objects.equals(before, after)) {
                        counts[1]++;
                        log.info("저자 정제 미리보기: bookId={}, isbn={}, title={}, 기존={}, 정제={}",
                                row.getLong("id"), row.getString("isbn"),
                                row.getString("title"), before, after);
                    }
                });

        log.info("저자 정제 미리보기 완료: 전체={}, 변경 대상={}, DB 변경 없음",
                counts[0], counts[1]);
    }
}
