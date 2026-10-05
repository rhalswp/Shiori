package com.shiori.book.config;

import com.shiori.book.support.LibraryNaruBookMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;

import java.sql.ResultSet;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(OutputCaptureExtension.class)
class BookAuthorPreviewRunnerTest {

    @Test
    void printsOnlyChangedAuthorsWithoutWritingToDatabase(CapturedOutput output) throws Exception {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        ResultSet row = mock(ResultSet.class);
        when(row.getLong("id")).thenReturn(514L);
        when(row.getString("isbn")).thenReturn("9788934933878");
        when(row.getString("title")).thenReturn("팩트풀니스");
        when(row.getString("author")).thenReturn(
                "지은이: 한스 로슬링,옮긴이: 이창신", "한스 로슬링", null);
        doAnswer(invocation -> {
            RowCallbackHandler callback = invocation.getArgument(1);
            callback.processRow(row);
            callback.processRow(row);
            callback.processRow(row);
            return null;
        }).when(jdbc).query(anyString(), any(RowCallbackHandler.class));

        new BookAuthorPreviewRunner(jdbc, new LibraryNaruBookMapper())
                .run(new DefaultApplicationArguments());

        assertTrue(output.getOut().contains("기존=지은이: 한스 로슬링,옮긴이: 이창신, 정제=한스 로슬링"));
        assertTrue(output.getOut().contains("전체=3, 변경 대상=1, DB 변경 없음"));
        verify(jdbc).query(eq("SELECT id, isbn, title, author FROM books ORDER BY id"),
                any(RowCallbackHandler.class));
        verifyNoMoreInteractions(jdbc);
    }

    @Test
    void rejectsImportFileBeforeReadingDatabase() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        BookAuthorPreviewRunner runner = new BookAuthorPreviewRunner(jdbc, new LibraryNaruBookMapper());

        assertThrows(IllegalArgumentException.class, () -> runner.run(
                new DefaultApplicationArguments("--book-import-file=books.json")));
        verifyNoInteractions(jdbc);
    }
}
