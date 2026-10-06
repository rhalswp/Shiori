package com.shiori.book.config;

import com.shiori.book.service.BookCleanupBatchService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.core.env.Environment;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class BookAuthorCleanupRunnerTest {

    private final BookCleanupBatchService service = mock(BookCleanupBatchService.class);
    private final Environment environment = mock(Environment.class);
    private final BookAuthorCleanupRunner runner =
            new BookAuthorCleanupRunner(service, environment);

    @Test
    void delegatesAuthorCleanup() {
        when(environment.getProperty("shiori.book-import.enabled", Boolean.class, false))
                .thenReturn(false);

        runner.run(new DefaultApplicationArguments());

        verify(service).cleanAuthors();
        verifyNoMoreInteractions(service);
    }

    @Test
    void rejectsSimultaneousImportBeforeCallingService() {
        when(environment.getProperty("shiori.book-import.enabled", Boolean.class, false))
                .thenReturn(true);

        assertThrows(IllegalArgumentException.class,
                () -> runner.run(new DefaultApplicationArguments()));

        verifyNoInteractions(service);
    }
}
