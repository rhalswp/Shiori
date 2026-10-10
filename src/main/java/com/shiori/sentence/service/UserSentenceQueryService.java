package com.shiori.sentence.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.sentence.dto.response.SentenceResponse;
import com.shiori.sentence.dto.response.SentencesResponse;
import com.shiori.sentence.repository.SentenceRepository;
import com.shiori.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserSentenceQueryService {

    private final UserRepository userRepository;
    private final SentenceRepository sentenceRepository;

    public SentencesResponse getSentences(
            Long userId
    ) {
        validateUser(userId);

        return new SentencesResponse(
                sentenceRepository.findByUserId(userId)
                        .stream()
                        .map(SentenceResponse::from)
                        .toList()
        );
    }

    private void validateUser(Long userId) {
        userRepository
                .findByIdAndDeletedAtIsNull(userId)
                .orElseThrow(
                        () -> new BusinessException(
                                ErrorCode.USER_NOT_FOUND
                        )
                );
    }
}