package com.shiori.book.service;

import com.shiori.book.client.LibraryNaruException;
import com.shiori.book.dto.BookImportBatchResult;
import com.shiori.book.dto.BookImportEntry;
import com.shiori.book.dto.BookImportItemResult;
import com.shiori.book.dto.BookImportManifest;
import com.shiori.book.dto.BookImportResult;
import com.shiori.book.dto.BookImportStatus;
import com.shiori.book.support.BookImportManifestReader;
import com.shiori.book.support.IsbnNormalizer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.dao.DataAccessException;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class BookImportBatchService {

    private static final Logger log =
            LoggerFactory.getLogger(BookImportBatchService.class);

    private final BookImportManifestReader manifestReader;

    private final BookImportService importService;

    public BookImportBatchService(
            BookImportManifestReader manifestReader,
            BookImportService importService
    ) {
        this.manifestReader = manifestReader;
        this.importService = importService;
    }

    public BookImportBatchResult importFile(Path path) {
        BookImportManifest manifest = manifestReader.read(path);

        List<BookImportItemResult> results = new ArrayList<>();
        Set<String> processedIsbns = new HashSet<>();

        for (BookImportEntry entry : manifest.books()) {
            String isbn;

            try {
                isbn = IsbnNormalizer.normalize(entry.isbn());
            } catch (IllegalArgumentException exception) {
                recordResult(results, failed(
                        entry.isbn(),
                        entry.title(),
                        exception.getMessage()
                ));
                continue;
            }

            if (!processedIsbns.add(isbn)) {
                recordResult(results, new BookImportItemResult(
                        isbn,
                        entry.title(),
                        BookImportStatus.DUPLICATE,
                        null,
                        "입력 목록에 같은 ISBN이 중복되어 생략했습니다."
                ));
                continue;
            }

            try {
                BookImportResult result = importService.importBook(isbn);

                recordResult(results, new BookImportItemResult(
                        isbn,
                        entry.title(),
                        result.created()
                                ? BookImportStatus.CREATED
                                : BookImportStatus.EXISTING,
                        result.bookId(),
                        null
                ));
            } catch (IllegalArgumentException exception) {
                recordResult(results, failed(
                        isbn,
                        entry.title(),
                        exception.getMessage()
                ));
            } catch (LibraryNaruException exception) {
                recordResult(results, failed(
                        isbn,
                        entry.title(),
                        exception.getMessage()
                ));
            } catch (DataAccessException exception) {
                recordResult(results, failed(
                        isbn,
                        entry.title(),
                        "도서 DB 저장 중 오류가 발생했습니다."
                ));
            } catch (RuntimeException exception) {
                recordResult(results, failed(
                        isbn,
                        entry.title(),
                        "도서 조회 또는 저장 중 오류가 발생했습니다."
                ));
            }
        }

        return new BookImportBatchResult(results);
    }

    private void recordResult(
            List<BookImportItemResult> results,
            BookImportItemResult item
    ) {
        results.add(item);
        log.info(
                "도서 적재 결과: title={}, isbn={}, status={}, bookId={}, message={}",
                item.title(),
                item.isbn(),
                item.status(),
                item.bookId(),
                item.message()
        );
    }

    private BookImportItemResult failed(
            String isbn,
            String title,
            String message
    ) {
        return new BookImportItemResult(
                isbn,
                title,
                BookImportStatus.FAILED,
                null,
                message
        );
    }
}
