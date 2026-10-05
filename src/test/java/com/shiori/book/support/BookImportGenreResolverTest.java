package com.shiori.book.support;

import com.shiori.genre.entity.Genre;
import com.shiori.genre.repository.GenreRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class BookImportGenreResolverTest {

    private GenreRepository genreRepository;
    private BookImportGenreResolver resolver;

    @BeforeEach
    void setUp() {
        genreRepository = mock(GenreRepository.class);
        resolver = new BookImportGenreResolver(genreRepository);
    }

    @Test
    void resolvesExistingGenre() {
        Genre genre = mock(Genre.class);

        when(genreRepository.findByCode((short) 8))
                .thenReturn(Optional.of(genre));

        assertSame(genre, resolver.resolve("8"));

        verify(genreRepository).findByCode((short) 8);
        verifyNoMoreInteractions(genreRepository);
    }

    @Test
    void trimsSubjectBeforeResolving() {
        Genre genre = mock(Genre.class);

        when(genreRepository.findByCode((short) 8))
                .thenReturn(Optional.of(genre));

        assertSame(genre, resolver.resolve(" 8 "));

        verify(genreRepository).findByCode((short) 8);
        verifyNoMoreInteractions(genreRepository);
    }

    @Test
    void usesFallbackWhenSubjectIsMissing() {
        Genre fallback = mock(Genre.class);

        when(genreRepository.findByCode((short) -1))
                .thenReturn(Optional.of(fallback));

        assertSame(fallback, resolver.resolve(null));

        verify(genreRepository).findByCode((short) -1);
        verifyNoMoreInteractions(genreRepository);
    }

    @Test
    void usesFallbackWhenSubjectIsInvalid() {
        Genre fallback = mock(Genre.class);

        when(genreRepository.findByCode((short) -1))
                .thenReturn(Optional.of(fallback));

        assertSame(fallback, resolver.resolve("unknown"));

        verify(genreRepository).findByCode((short) -1);
        verifyNoMoreInteractions(genreRepository);
    }

    @Test
    void usesFallbackWhenGenreDoesNotExist() {
        Genre fallback = mock(Genre.class);

        when(genreRepository.findByCode((short) 8))
                .thenReturn(Optional.empty());
        when(genreRepository.findByCode((short) -1))
                .thenReturn(Optional.of(fallback));

        assertSame(fallback, resolver.resolve("8"));

        verify(genreRepository).findByCode((short) 8);
        verify(genreRepository).findByCode((short) -1);
        verifyNoMoreInteractions(genreRepository);
    }

    @Test
    void failsWhenFallbackDoesNotExist() {
        when(genreRepository.findByCode((short) -1))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalStateException.class,
                () -> resolver.resolve(null)
        );
    }
}