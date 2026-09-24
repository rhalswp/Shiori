package com.shiori.review.service;

import com.shiori.emotion.entity.Emotion;
import com.shiori.emotion.repository.EmotionRepository;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class EmotionService {

    private final EmotionRepository emotionRepository;

    public EmotionService(
            EmotionRepository emotionRepository
    ) {
        this.emotionRepository = emotionRepository;
    }

    @Transactional(readOnly = true)
    public Set<Emotion> resolve(List<Long> emotionIds) {
        if (emotionIds == null || emotionIds.isEmpty()) {
            return Set.of();
        }

        LinkedHashSet<Long> uniqueIds =
                new LinkedHashSet<>(emotionIds);

        List<Emotion> emotions =
                emotionRepository.findAllById(uniqueIds);

        Map<Long, Emotion> emotionsById =
                emotions.stream()
                        .collect(
                                Collectors.toMap(
                                        Emotion::getId,
                                        Function.identity()
                                )
                        );

        if (emotionsById.size() != uniqueIds.size()) {
            throw new BusinessException(
                    ErrorCode.INVALID_INPUT,
                    Map.of(
                            "emotionIds",
                            "존재하지 않는 감정이 포함되어 있습니다."
                    )
            );
        }

        LinkedHashSet<Emotion> result =
                new LinkedHashSet<>();

        uniqueIds.forEach(id ->
                result.add(emotionsById.get(id))
        );

        return result;
    }
}