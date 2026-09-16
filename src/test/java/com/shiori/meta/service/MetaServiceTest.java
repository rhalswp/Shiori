package com.shiori.meta.service;

import com.shiori.meta.dto.response.EmotionListResponse;
import com.shiori.meta.dto.response.EmotionResponse;
import com.shiori.meta.dto.response.GenreListResponse;
import com.shiori.meta.dto.response.GenreResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class MetaServiceTest {

    private final MetaService metaService;

    @Autowired
    MetaServiceTest(MetaService metaService) {
        this.metaService = metaService;
    }

    @Test
    void returnsSelectableGenresInDisplayOrder() {
        GenreListResponse response =
                metaService.getGenres();

        List<String> names = response.genres()
                .stream()
                .map(GenreResponse::name)
                .toList();

        List<Integer> displayOrders = response.genres()
                .stream()
                .map(GenreResponse::displayOrder)
                .toList();

        assertEquals(10, response.genres().size());
        assertEquals(
                List.of(
                        "총류",
                        "철학",
                        "종교",
                        "사회과학",
                        "자연과학",
                        "기술과학",
                        "예술",
                        "언어",
                        "문학",
                        "역사"
                ),
                names
        );
        assertEquals(
                List.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10),
                displayOrders
        );
        assertTrue(
                response.genres()
                        .stream()
                        .noneMatch(
                                genre -> "미분류"
                                        .equals(genre.name())
                        )
        );
    }

    @Test
    void returnsEmotionsInDisplayOrder() {
        EmotionListResponse response =
                metaService.getEmotions();

        List<String> names = response.emotions()
                .stream()
                .map(EmotionResponse::name)
                .toList();

        List<Integer> displayOrders = response.emotions()
                .stream()
                .map(EmotionResponse::displayOrder)
                .toList();

        assertEquals(12, response.emotions().size());
        assertEquals(
                List.of(
                        "위로",
                        "공감",
                        "감동",
                        "즐거움",
                        "설렘",
                        "긴장",
                        "슬픔",
                        "두려움",
                        "호기심",
                        "영감",
                        "동기부여",
                        "사색"
                ),
                names
        );
        assertEquals(
                List.of(
                        1, 2, 3, 4, 5, 6,
                        7, 8, 9, 10, 11, 12
                ),
                displayOrders
        );
    }
}