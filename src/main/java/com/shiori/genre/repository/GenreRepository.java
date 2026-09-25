package com.shiori.genre.repository;

import com.shiori.genre.entity.Genre;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GenreRepository extends JpaRepository<Genre, Long> {

    List<Genre> findAllByCodeNotOrderByDisplayOrderAsc(Short excludedCode);
}