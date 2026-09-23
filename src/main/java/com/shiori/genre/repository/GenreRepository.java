package com.shiori.genre.repository;

import com.shiori.genre.entity.Genre;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GenreRepository
        extends JpaRepository<Genre, Long> {

    List<Genre> findAllByCodeNotOrderByDisplayOrderAsc(
            Short excludedCode
    );

    Optional<Genre> findByCode(Short code);
}