package com.shiori.book.service;

import com.shiori.book.repository.BookStatsRepository;
import com.shiori.book.repository.BookViewDedupRepository;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.search.entity.SearchDocumentType;
import com.shiori.search.service.SearchIndexTaskEnqueueService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class BookViewService {

    private final BookViewDedupRepository dedupRepository;
    private final BookStatsRepository bookStatsRepository;
    private final SearchIndexTaskEnqueueService indexTaskService;

    public BookViewService(
            BookViewDedupRepository dedupRepository,
            BookStatsRepository bookStatsRepository,
            SearchIndexTaskEnqueueService indexTaskService
    ) {
        this.dedupRepository = dedupRepository;
        this.bookStatsRepository = bookStatsRepository;
        this.indexTaskService = indexTaskService;
    }

    @Transactional
    public boolean record(
            Long bookId,
            String viewerKey
    ) {
        Objects.requireNonNull(
                viewerKey,
                "viewerKey"
        );

        boolean acquired = dedupRepository.tryAcquire(
                bookId,
                viewerKey
        );

        if (!acquired) {
            return false;
        }

        AtomicBoolean released = new AtomicBoolean(false);

        Runnable releaseOnce = () -> {
            if (released.compareAndSet(false, true)) {
                dedupRepository.release(
                        bookId,
                        viewerKey
                );
            }
        };

        registerRollbackRelease(releaseOnce);

        try {
            int updated =
                    bookStatsRepository.incrementViewCount(bookId);

            if (updated != 1) {
                throw new BusinessException(
                        ErrorCode.BOOK_NOT_FOUND
                );
            }

            indexTaskService.enqueue(
                    SearchDocumentType.BOOK,
                    bookId
            );

            return true;
        } catch (RuntimeException exception) {
            releaseOnce.run();
            throw exception;
        }
    }

    private void registerRollbackRelease(
            Runnable release
    ) {
        if (!TransactionSynchronizationManager
                .isSynchronizationActive()) {
            return;
        }

        TransactionSynchronizationManager
                .registerSynchronization(
                        new TransactionSynchronization() {

                            @Override
                            public void afterCompletion(
                                    int status
                            ) {
                                if (status != STATUS_COMMITTED) {
                                    release.run();
                                }
                            }
                        }
                );
    }
}