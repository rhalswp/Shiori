package com.shiori.review.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.entity.Hashtag;
import com.shiori.review.repository.HashtagRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class HashtagService {

    private static final int MAX_HASHTAGS = 10;
    private static final int MAX_NAME_LENGTH = 50;

    private final HashtagRepository hashtagRepository;

    public HashtagService(
            HashtagRepository hashtagRepository
    ) {
        this.hashtagRepository = hashtagRepository;
    }

    @Transactional
    public Set<Hashtag> resolve(List<String> names) {
        if (names == null || names.isEmpty()) {
            return Set.of();
        }

        if (names.size() > MAX_HASHTAGS) {
            throw new BusinessException(
                    ErrorCode.INVALID_INPUT
            );
        }

        LinkedHashSet<String> normalizedNames =
                names.stream()
                        .map(this::normalize)
                        .collect(
                                Collectors.toCollection(
                                        LinkedHashSet::new
                                )
                        );

        normalizedNames.forEach(
                hashtagRepository::insertIfAbsent
        );

        List<Hashtag> hashtags =
                hashtagRepository.findAllByNameIn(
                        normalizedNames
                );

        Map<String, Hashtag> hashtagsByName =
                hashtags.stream()
                        .collect(
                                Collectors.toMap(
                                        Hashtag::getName,
                                        Function.identity()
                                )
                        );

        if (hashtagsByName.size()
                != normalizedNames.size()) {
            throw new IllegalStateException(
                    "해시태그 생성 결과를 조회할 수 없습니다."
            );
        }

        LinkedHashSet<Hashtag> result =
                new LinkedHashSet<>();

        normalizedNames.forEach(name ->
                result.add(hashtagsByName.get(name))
        );

        return result;
    }

    private String normalize(String name) {
        if (name == null) {
            throw new BusinessException(
                    ErrorCode.INVALID_INPUT
            );
        }

        String normalized = name.trim();

        if (normalized.startsWith("#")) {
            normalized =
                    normalized.substring(1).trim();
        }

        if (normalized.isBlank()
                || normalized.length()
                > MAX_NAME_LENGTH
                || normalized.contains("#")) {
            throw new BusinessException(
                    ErrorCode.INVALID_INPUT
            );
        }

        return normalized;
    }
}