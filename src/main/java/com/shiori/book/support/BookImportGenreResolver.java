package com.shiori.book.support;

import com.shiori.genre.entity.Genre;
import com.shiori.genre.repository.GenreRepository;
import org.springframework.stereotype.Component;

@Component
public class BookImportGenreResolver {

    private static final short FALLBACK_CODE = -1;

    private final GenreRepository genreRepository;

    public BookImportGenreResolver(
            GenreRepository genreRepository
    ) {
        this.genreRepository = genreRepository;
    }

    public Genre resolve(String subject) {
        Short code = parseCode(subject);

        if (code != null) {
            return genreRepository.findByCode(code)
                    .orElseGet(this::findFallback);
        }

        return findFallback();
    }

    private Short parseCode(String subject) {
        if (subject == null) {
            return null;
        }

        String value = subject.strip();

        if (!value.matches("[0-9]")) {
            return null;
        }

        return Short.valueOf(value);
    }

    private Genre findFallback() {
        return genreRepository.findByCode(FALLBACK_CODE)
                .orElseThrow(() -> new IllegalStateException(
                        "기본 장르가 없습니다. 초기 장르 데이터를 확인해 주세요."
                ));
    }
}