package com.shiori.review.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.dto.response.HashtagResponse;
import com.shiori.review.dto.response.RelatedHashtagsResponse;
import com.shiori.review.entity.Hashtag;
import com.shiori.review.repository.HashtagRepository;
import com.shiori.review.repository.RelatedHashtagRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RelatedHashtagService {

    private static final int MAX_NAME_LENGTH = 50;

    private final HashtagRepository hashtagRepository;
    private final RelatedHashtagRepository relatedRepository;

    public RelatedHashtagsResponse getRelated(String name) {
        String normalizedName = normalize(name);

        Hashtag mainTag = hashtagRepository
                .findByName(normalizedName)
                .orElse(null);

        if (mainTag == null) {
            return new RelatedHashtagsResponse(null, List.of());
        }

        List<HashtagResponse> relatedTags = relatedRepository
                .findRelated(mainTag.getId())
                .stream()
                .map(tag -> new HashtagResponse(
                        tag.getId(),
                        tag.getName()
                ))
                .toList();

        return new RelatedHashtagsResponse(
                new HashtagResponse(
                        mainTag.getId(),
                        mainTag.getName()
                ),
                relatedTags
        );
    }

    private String normalize(String name) {
        if (name == null) {
            throw invalidName();
        }

        String normalized = name.trim();

        if (normalized.startsWith("#")) {
            normalized = normalized.substring(1).trim();
        }

        if (normalized.isBlank()
                || normalized.length() > MAX_NAME_LENGTH
                || normalized.contains("#")) {
            throw invalidName();
        }

        return normalized;
    }

    private BusinessException invalidName() {
        return new BusinessException(
                ErrorCode.INVALID_INPUT,
                Map.of("name", "해시태그 이름을 1~50자로 입력해 주세요.")
        );
    }
}