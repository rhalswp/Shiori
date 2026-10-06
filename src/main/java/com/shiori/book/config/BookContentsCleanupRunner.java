package com.shiori.book.config;

import com.shiori.book.service.BookCleanupBatchService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(
        prefix = "shiori.book-contents-cleanup",
        name = "enabled",
        havingValue = "true"
)
@RequiredArgsConstructor
public class BookContentsCleanupRunner implements ApplicationRunner {

    private final BookCleanupBatchService service;
    private final Environment environment;

    @Override
    public void run(ApplicationArguments args) {
        if (environment.getProperty("shiori.book-import.enabled", Boolean.class, false)) {
            throw new IllegalArgumentException("책소개 정제는 도서 적재와 별도로 실행해 주세요.");
        }

        service.cleanContents();
    }
}
