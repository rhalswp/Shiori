package com.shiori.book.repository;

import com.shiori.book.entity.Book;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface BookCleanupRepository extends Repository<Book, Long> {

    @Query("""
            select book.id as id,
                   book.isbn as isbn,
                   book.title as title,
                   book.author as author
            from Book book
            order by book.id
            """)
    List<AuthorCandidate> findAuthorCandidates();

    @Query("""
            select book.id as id,
                   book.title as title,
                   book.contents as contents
            from Book book
            order by book.id
            """)
    List<ContentsCandidate> findContentsCandidates();

    // 조회 이후 다른 작업에서 수정한 값은 덮어쓰지 않는다.
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            UPDATE books
            SET author = :after, updated_at = CURRENT_TIMESTAMP
            WHERE id = :bookId
              AND author IS NOT DISTINCT FROM :before
            """, nativeQuery = true)
    int updateAuthorIfUnchanged(
            @Param("bookId") Long bookId,
            @Param("before") String before,
            @Param("after") String after
    );

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            UPDATE books
            SET contents = :after, updated_at = CURRENT_TIMESTAMP
            WHERE id = :bookId
              AND contents IS NOT DISTINCT FROM :before
            """, nativeQuery = true)
    int updateContentsIfUnchanged(
            @Param("bookId") Long bookId,
            @Param("before") String before,
            @Param("after") String after
    );

    interface AuthorCandidate {

        Long getId();

        String getIsbn();

        String getTitle();

        String getAuthor();
    }

    interface ContentsCandidate {

        Long getId();

        String getTitle();

        String getContents();
    }
}
