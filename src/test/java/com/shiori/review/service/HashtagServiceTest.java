package com.shiori.review.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.review.entity.Hashtag;
import com.shiori.review.repository.HashtagRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class HashtagServiceTest {

    @Mock
    private HashtagRepository hashtagRepository;

    private HashtagService hashtagService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        hashtagService = new HashtagService(hashtagRepository);
    }

    @Test
    void resolvesHashtagsByName() {
        Hashtag novel = Hashtag.create("소설");
        Hashtag growth = Hashtag.create("성장");

        when(hashtagRepository.findAllByNameIn(
                Set.of("소설", "성장")
        )).thenReturn(
                List.of(novel, growth)
        );

        Set<Hashtag> result = hashtagService.resolve(
                List.of("#소설", " 성장 ", "소설")
        );

        assertEquals(2, result.size());

        assertEquals(
                Set.of("소설", "성장"),
                result.stream()
                        .map(Hashtag::getName)
                        .collect(
                                java.util.stream.Collectors.toSet()
                        )
        );

        verify(hashtagRepository)
                .insertIfAbsent("소설");

        verify(hashtagRepository)
                .insertIfAbsent("성장");

        verify(hashtagRepository)
                .findAllByNameIn(
                        Set.of("소설", "성장")
                );
    }
    @Test
    void returnsEmptyForNoNames() {
        Set<Hashtag> result = hashtagService.resolve(List.of());

        assertEquals(Set.of(), result);
        verify(hashtagRepository, never())
                .findAllByNameIn(org.mockito.ArgumentMatchers.anySet());
    }

    @Test
    void rejectsInvalidName() {
        assertThrows(
                BusinessException.class,
                () -> hashtagService.resolve(List.of("독서#기록"))
        );

        verify(hashtagRepository, never())
                .findAllByNameIn(org.mockito.ArgumentMatchers.anySet());
    }

    @Test
    void rejectsTooManyHashtags() {
        List<String> names = java.util.stream.IntStream.rangeClosed(1, 11)
                .mapToObj(number -> "태그" + number)
                .toList();

        assertThrows(
                BusinessException.class,
                () -> hashtagService.resolve(names)
        );

        verify(hashtagRepository, never())
                .findAllByNameIn(org.mockito.ArgumentMatchers.anySet());
    }
}