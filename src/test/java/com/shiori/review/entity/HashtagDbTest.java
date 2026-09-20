package com.shiori.review.entity;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
@Transactional
class HashtagDbTest {

    @Autowired
    private EntityManager entityManager;

    @Test
    void savesUsageCountInFlywayTable() {
        String name = "태그-" + UUID.randomUUID().toString().substring(0, 8);
        Hashtag tag = Hashtag.create(name);
        entityManager.persist(tag);
        tag.increaseUsage();

        // 영속성 캐시를 비워 사용 횟수 변경이 DB에 반영됐는지 확인한다.
        entityManager.flush();
        entityManager.clear();
        Hashtag saved = entityManager.find(Hashtag.class, tag.getId());

        assertEquals(name, saved.getName());
        assertEquals(1, saved.getUsageCount());
        assertNotNull(saved.getCreatedAt());
    }
}
