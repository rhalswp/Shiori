package com.shiori.review.repository;

import com.shiori.review.entity.Hashtag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class HashtagRepositoryTest {

    private final HashtagRepository hashtagRepository;

    @Autowired
    HashtagRepositoryTest(
            HashtagRepository hashtagRepository
    ) {
        this.hashtagRepository = hashtagRepository;
    }

    @Test
    void findsExistingHashtagsByNames() {
        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        String firstName = "소설-" + suffix;
        String secondName = "성장-" + suffix;

        hashtagRepository.saveAllAndFlush(
                List.of(
                        Hashtag.create(firstName),
                        Hashtag.create(secondName)
                )
        );

        List<Hashtag> found =
                hashtagRepository.findAllByNameIn(
                        Set.of(
                                firstName,
                                "없는태그-" + suffix
                        )
                );

        assertEquals(1, found.size());
        assertEquals(firstName, found.getFirst().getName());
        assertTrue(
                hashtagRepository.findByName(secondName)
                        .isPresent()
        );
    }
    @Test
    void insertsHashtagOnce() {
        String name = "동시성-"
                + UUID.randomUUID()
                .toString()
                .substring(0, 8);

        int first =
                hashtagRepository.insertIfAbsent(name);

        int second =
                hashtagRepository.insertIfAbsent(name);

        assertEquals(1, first);
        assertEquals(0, second);

        List<Hashtag> found =
                hashtagRepository.findAllByNameIn(
                        Set.of(name)
                );

        assertEquals(1, found.size());
        assertEquals(name, found.getFirst().getName());
    }
}