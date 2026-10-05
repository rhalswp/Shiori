package com.shiori.book.config;

import com.shiori.book.dto.BookImportBatchResult;
import com.shiori.book.service.BookImportBatchService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class BookImportRunnerTest {

    private BookImportBatchService batchService;
    private BookImportRunner runner;

    @BeforeEach
    void setUp() {
        batchService = mock(BookImportBatchService.class);

        runner = new BookImportRunner(
                batchService,
                new LibraryNaruProperties("test-key")
        );
    }

    @Test
    void importsSpecifiedFile() {
        Path path = Path.of("books.json");

        when(batchService.importFile(path))
                .thenReturn(new BookImportBatchResult(List.of()));

        runner.run(new DefaultApplicationArguments(
                "--book-import-file=books.json"
        ));

        verify(batchService).importFile(path);
        verifyNoMoreInteractions(batchService);
    }

    @Test
    void rejectsMissingFileArgument() {
        assertThrows(
                IllegalArgumentException.class,
                () -> runner.run(new DefaultApplicationArguments())
        );

        verifyNoInteractions(batchService);
    }

    @Test
    void rejectsBlankFileArgument() {
        assertThrows(
                IllegalArgumentException.class,
                () -> runner.run(new DefaultApplicationArguments(
                        "--book-import-file="
                ))
        );

        verifyNoInteractions(batchService);
    }

    @Test
    void rejectsMultipleFileArguments() {
        assertThrows(
                IllegalArgumentException.class,
                () -> runner.run(new DefaultApplicationArguments(
                        "--book-import-file=first.json",
                        "--book-import-file=second.json"
                ))
        );

        verifyNoInteractions(batchService);
    }

    @Test
    void rejectsMissingApiKey() {
        BookImportRunner emptyKeyRunner = new BookImportRunner(
                batchService,
                new LibraryNaruProperties("")
        );

        assertThrows(
                IllegalStateException.class,
                () -> emptyKeyRunner.run(new DefaultApplicationArguments(
                        "--book-import-file=books.json"
                ))
        );

        verifyNoInteractions(batchService);
    }
}