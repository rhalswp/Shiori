package com.shiori.book.config;

import com.shiori.book.service.BookImportBatchService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.util.List;

@Component
@ConditionalOnProperty(
        prefix = "shiori.book-import",
        name = "enabled",
        havingValue = "true"
)
public class BookImportRunner implements ApplicationRunner {

    private final BookImportBatchService batchService;

    private final LibraryNaruProperties properties;

    public BookImportRunner(
            BookImportBatchService batchService,
            LibraryNaruProperties properties
    ) {
        this.batchService = batchService;
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) {
        List<String> paths = args.getOptionValues("book-import-file");

        if (paths == null
                || paths.size() != 1
                || paths.getFirst().isBlank()) {
            throw new IllegalArgumentException(
                    "book-import-file에 목록 파일 경로 하나를 지정해 주세요."
            );
        }

        if (properties.apiKey() == null
                || properties.apiKey().isBlank()) {
            throw new IllegalStateException(
                    "도서관 정보나루 API 인증키가 설정되지 않았습니다."
            );
        }

        batchService.importFile(
                Path.of(paths.getFirst())
        );
    }
}
