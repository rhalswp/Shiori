package com.shiori.book.service;

import com.shiori.book.repository.BookStatsRepository;
import com.shiori.book.repository.BookViewDedupRepository;
import com.shiori.global.exception.BusinessException;
import com.shiori.search.entity.SearchDocumentType;
import com.shiori.search.service.SearchIndexTaskEnqueueService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookViewServiceTest {

    private static final Long BOOK_ID = 10L;
    private static final String VIEWER_KEY = "user:20";

    @Mock
    private BookViewDedupRepository dedupRepository;

    @Mock
    private BookStatsRepository bookStatsRepository;

    @Mock
    private SearchIndexTaskEnqueueService indexTaskService;

    private BookViewService bookViewService;

    @BeforeEach
    void setUp() {
        bookViewService = new BookViewService(
                dedupRepository,
                bookStatsRepository,
                indexTaskService
        );
    }

    @Test
    void recordsFirstBookView() {
        when(dedupRepository.tryAcquire(
                BOOK_ID,
                VIEWER_KEY
        )).thenReturn(true);

        when(bookStatsRepository.incrementViewCount(
                BOOK_ID
        )).thenReturn(1);

        boolean recorded = bookViewService.record(
                BOOK_ID,
                VIEWER_KEY
        );

        assertTrue(recorded);

        verify(bookStatsRepository)
                .incrementViewCount(BOOK_ID);

        verify(indexTaskService).enqueue(
                SearchDocumentType.BOOK,
                BOOK_ID
        );

        verify(
                dedupRepository,
                never()
        ).release(
                BOOK_ID,
                VIEWER_KEY
        );
    }

    @Test
    void ignoresDuplicateBookView() {
        when(dedupRepository.tryAcquire(
                BOOK_ID,
                VIEWER_KEY
        )).thenReturn(false);

        boolean recorded = bookViewService.record(
                BOOK_ID,
                VIEWER_KEY
        );

        assertFalse(recorded);

        verifyNoInteractions(
                bookStatsRepository,
                indexTaskService
        );
    }

    @Test
    void releasesViewKeyWhenBookDoesNotExist() {
        when(dedupRepository.tryAcquire(
                BOOK_ID,
                VIEWER_KEY
        )).thenReturn(true);

        when(bookStatsRepository.incrementViewCount(
                BOOK_ID
        )).thenReturn(0);

        assertThrows(
                BusinessException.class,
                () -> bookViewService.record(
                        BOOK_ID,
                        VIEWER_KEY
                )
        );

        verify(dedupRepository).release(
                BOOK_ID,
                VIEWER_KEY
        );

        verifyNoInteractions(indexTaskService);
    }

    @Test
    void releasesViewKeyWhenIndexEnqueueFails() {
        when(dedupRepository.tryAcquire(
                BOOK_ID,
                VIEWER_KEY
        )).thenReturn(true);

        when(bookStatsRepository.incrementViewCount(
                BOOK_ID
        )).thenReturn(1);

        org.mockito.Mockito.doThrow(
                new IllegalStateException(
                        "색인 큐 저장 실패"
                )
        ).when(indexTaskService).enqueue(
                SearchDocumentType.BOOK,
                BOOK_ID
        );

        assertThrows(
                IllegalStateException.class,
                () -> bookViewService.record(
                        BOOK_ID,
                        VIEWER_KEY
                )
        );

        verify(dedupRepository).release(
                BOOK_ID,
                VIEWER_KEY
        );
    }
}