package com.shiori.sentence.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.sentence.entity.Sentence;
import com.shiori.sentence.repository.SentenceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Service
@RequiredArgsConstructor
public class SentenceDeleteService {

    private final SentenceRepository sentenceRepository;

    @Transactional
    public void delete(
            Long userId,
            Long sentenceId
    ) {
        Sentence sentence = sentenceRepository
                .findForUpdate(sentenceId)
                .orElseThrow(
                        () -> new BusinessException(
                                ErrorCode.SENTENCE_NOT_FOUND
                        )
                );

        if (sentence.getDeletedAt() != null) {
            throw new BusinessException(
                    ErrorCode.RESOURCE_DELETED
            );
        }

        if (!Objects.equals(
                sentence.getUser().getId(),
                userId
        )) {
            throw new BusinessException(
                    ErrorCode.FORBIDDEN
            );
        }

        sentence.delete();
    }
}