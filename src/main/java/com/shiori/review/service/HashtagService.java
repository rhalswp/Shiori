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

    public HashtagService(HashtagRepository hashtagRepository) {
        this.hashtagRepository = hashtagRepository;
    }

    /**
     * 입력된 이름을 정리하고 기존 해시태그는 재사용하며,
     * 존재하지 않는 해시태그만 새로 저장한다.
     */
    @Transactional
    public Set<Hashtag> resolve(List<String> names) {
        if (names == null || names.isEmpty()) {
            return Set.of();
        }
        if (names.size() > MAX_HASHTAGS) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        LinkedHashSet<String> normalizedNames = names.stream()
                .map(this::normalize)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        List<Hashtag> existing =
                hashtagRepository.findAllByNameIn(normalizedNames);

        Map<String, Hashtag> hashtagsByName = existing.stream()
                .collect(Collectors.toMap(
                        Hashtag::getName,
                        Function.identity()
                ));

        List<Hashtag> newHashtags = normalizedNames.stream()
                .filter(name -> !hashtagsByName.containsKey(name))
                .map(Hashtag::create)
                .toList();

        hashtagRepository.saveAll(newHashtags)
                .forEach(hashtag ->
                        hashtagsByName.put(hashtag.getName(), hashtag)
                );

        LinkedHashSet<Hashtag> result = new LinkedHashSet<>();
        normalizedNames.forEach(name ->
                result.add(hashtagsByName.get(name))
        );

        return result;
    }

    private String normalize(String name) {
        if (name == null) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        String normalized = name.trim();

        if (normalized.startsWith("#")) {
            normalized = normalized.substring(1).trim();
        }

        if (normalized.isBlank()
                || normalized.length() > MAX_NAME_LENGTH
                || normalized.contains("#")) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        return normalized;
    }
}