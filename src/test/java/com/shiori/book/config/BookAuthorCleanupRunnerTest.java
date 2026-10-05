package com.shiori.book.config;

import com.shiori.book.service.BookAuthorCleanupService;
import com.shiori.book.support.LibraryNaruBookMapper;
import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class BookAuthorCleanupRunnerTest {

    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final BookAuthorCleanupService service = mock(BookAuthorCleanupService.class);
    private final Environment environment = mock(Environment.class);
    private final BookAuthorCleanupRunner runner = new BookAuthorCleanupRunner(
            jdbc, service, new LibraryNaruBookMapper(), environment);

    @Test
    void processesStoredAuthorsWithoutImportingBooks() {
        when(environment.getProperty("shiori.book-import.enabled", Boolean.class, false)).thenReturn(false);
        when(jdbc.queryForList("SELECT id, isbn, title, author FROM books ORDER BY id"))
                .thenReturn(List.of(Map.of("id", 1L, "isbn", "9788937460449",
                        "title", "도서", "author", "지은이: 한강")));
        when(service.clean(1L, "지은이: 한강")).thenReturn(true);
        runner.run(new DefaultApplicationArguments());
        verify(service).clean(1L, "지은이: 한강");
        verifyNoMoreInteractions(service);
    }

    @Test
    void rejectsSimultaneousImportBeforeReadingDatabase() {
        when(environment.getProperty("shiori.book-import.enabled", Boolean.class, false)).thenReturn(true);
        assertThrows(IllegalArgumentException.class, () -> runner.run(new DefaultApplicationArguments()));
        verifyNoInteractions(jdbc, service);
    }
}
