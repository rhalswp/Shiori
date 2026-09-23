package com.shiori.book.repository;

import com.shiori.book.entity.Book;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BookRepository
        extends JpaRepository<Book, Long> {

    List<Book> findAllByIsbnIn(
            Collection<String> isbns
    );

    Optional<Book> findByIsbn(String isbn);

    @Modifying
    @Query(
            value = """
                    INSERT INTO books (
                        isbn,
                        title,
                        author,
                        publisher,
                        thumbnail_url,
                        genre_id
                    )
                    VALUES (
                        :isbn,
                        :title,
                        :author,
                        :publisher,
                        :thumbnailUrl,
                        :genreId
                    )
                    ON CONFLICT (isbn) DO NOTHING
                    """,
            nativeQuery = true
    )
    int insertIfAbsent(
            @Param("isbn")
            String isbn,

            @Param("title")
            String title,

            @Param("author")
            String author,

            @Param("publisher")
            String publisher,

            @Param("thumbnailUrl")
            String thumbnailUrl,

            @Param("genreId")
            Long genreId
    );
}