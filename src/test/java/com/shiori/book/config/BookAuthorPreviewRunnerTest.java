package com.shiori.book.config;

import com.shiori.book.service.BookCleanupBatchService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class BookAuthorPreviewRunnerTest {

    private final BookCleanupBatchService service = mock(BookCleanupBatchService.class);
    private final BookAuthorPreviewRunner runner = new BookAuthorPreviewRunner(service);

    @Test
    void delegatesPreviewWithoutRunningCleanup() {
        runner.run(new DefaultApplicationArguments());

        verify(service).previewAuthors();
        verifyNoMoreInteractions(service);
    }

    @Test
    void rejectsImportFileBeforeCallingService() {
        assertThrows(IllegalArgumentException.class,
                () -> runner.run(new DefaultApplicationArguments(
                        "--book-import-file=books.json"
                )));

        verifyNoInteractions(service);
    }
}
