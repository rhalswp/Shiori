package com.shiori.search.service;

import com.shiori.search.entity.SearchDocumentType;
import com.shiori.search.repository.SearchIndexTaskRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Objects;

@Service
public class SearchIndexTaskEnqueueService {

    private final SearchIndexTaskRepository taskRepository;

    public SearchIndexTaskEnqueueService(
            SearchIndexTaskRepository taskRepository
    ) {
        this.taskRepository = taskRepository;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void enqueueReviewChange(
            Long reviewId,
            Long bookId,
            Long authorUserId
    ) {
        enqueue(SearchDocumentType.REVIEW, reviewId);
        enqueue(SearchDocumentType.BOOK, bookId);
        enqueue(SearchDocumentType.USER, authorUserId);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void enqueueHashtagChanges(
            Collection<Long> hashtagIds
    ) {
        Objects.requireNonNull(hashtagIds);

        hashtagIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .forEach(hashtagId ->
                        enqueue(
                                SearchDocumentType.HASHTAG,
                                hashtagId
                        )
                );
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void enqueue(
            SearchDocumentType documentType,
            Long documentId
    ) {
        Objects.requireNonNull(documentType);
        Objects.requireNonNull(documentId);

        taskRepository.enqueue(
                documentType.name(),
                documentId
        );
    }
}