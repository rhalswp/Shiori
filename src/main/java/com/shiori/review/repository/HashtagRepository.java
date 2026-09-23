package com.shiori.review.repository;

import com.shiori.review.entity.Hashtag;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface HashtagRepository
        extends JpaRepository<Hashtag, Long> {

    Optional<Hashtag> findByName(String name);

    List<Hashtag> findAllByNameIn(Set<String> names);

    @Modifying
    @Query(
            value = """
                    INSERT INTO hashtags (
                        name,
                        usage_count,
                        created_at
                    )
                    VALUES (
                        :name,
                        0,
                        now()
                    )
                    ON CONFLICT (name)
                    DO NOTHING
                    """,
            nativeQuery = true
    )
    int insertIfAbsent(
            @Param("name") String name
    );
}