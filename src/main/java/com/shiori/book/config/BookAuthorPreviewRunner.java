package com.shiori.book.config;

import com.shiori.book.service.BookCleanupBatchService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(
        prefix = "shiori.book-author-preview",
        name = "enabled",
        havingValue = "true"
)
@RequiredArgsConstructor
public class BookAuthorPreviewRunner implements ApplicationRunner {

    private final BookCleanupBatchService service;

    @Override
    public void run(ApplicationArguments args) {
        if (args.containsOption("book-import-file")) {
            throw new IllegalArgumentException("저자 미리보기는 도서 적재와 별도로 실행해 주세요.");
        }

        service.previewAuthors();
    }
}
