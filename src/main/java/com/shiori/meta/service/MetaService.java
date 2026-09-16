package com.shiori.meta.service;

import com.shiori.emotion.repository.EmotionRepository;
import com.shiori.genre.repository.GenreRepository;
import com.shiori.meta.dto.response.EmotionListResponse;
import com.shiori.meta.dto.response.EmotionResponse;
import com.shiori.meta.dto.response.GenreListResponse;
import com.shiori.meta.dto.response.GenreResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MetaService {

    private static final short UNCLASSIFIED_GENRE_CODE = -1;

    private final GenreRepository genreRepository;
    private final EmotionRepository emotionRepository;

    public GenreListResponse getGenres() {
        List<GenreResponse> genres = genreRepository
                .findAllByCodeNotOrderByDisplayOrderAsc(
                        UNCLASSIFIED_GENRE_CODE
                )
                .stream()
                .map(GenreResponse::from)
                .toList();

        return new GenreListResponse(genres);
    }

    public EmotionListResponse getEmotions() {
        List<EmotionResponse> emotions = emotionRepository
                .findAllByOrderByDisplayOrderAsc()
                .stream()
                .map(EmotionResponse::from)
                .toList();

        return new EmotionListResponse(emotions);
    }
}