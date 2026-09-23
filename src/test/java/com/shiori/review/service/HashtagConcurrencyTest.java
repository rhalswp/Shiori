package com.shiori.review.service;

import com.shiori.review.entity.Hashtag;
import com.shiori.review.repository.HashtagRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class HashtagConcurrencyTest {

    private final HashtagService hashtagService;
    private final HashtagRepository hashtagRepository;

    @Autowired
    HashtagConcurrencyTest(
            HashtagService hashtagService,
            HashtagRepository hashtagRepository
    ) {
        this.hashtagService = hashtagService;
        this.hashtagRepository = hashtagRepository;
    }

    @Test
    void resolvesSameHashtagConcurrently()
            throws Exception {
        String name = "동시생성-"
                + UUID.randomUUID()
                .toString()
                .substring(0, 8);

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        CountDownLatch ready =
                new CountDownLatch(2);

        CountDownLatch start =
                new CountDownLatch(1);

        try {
            Future<Long> first = executor.submit(
                    () -> resolveAfterSignal(
                            name,
                            ready,
                            start
                    )
            );

            Future<Long> second = executor.submit(
                    () -> resolveAfterSignal(
                            name,
                            ready,
                            start
                    )
            );

            assertTrue(
                    ready.await(
                            5,
                            TimeUnit.SECONDS
                    )
            );

            start.countDown();

            Long firstId = first.get(
                    10,
                    TimeUnit.SECONDS
            );

            Long secondId = second.get(
                    10,
                    TimeUnit.SECONDS
            );

            assertNotNull(firstId);
            assertEquals(firstId, secondId);

            List<Hashtag> saved =
                    hashtagRepository.findAllByNameIn(
                            Set.of(name)
                    );

            assertEquals(1, saved.size());
            assertEquals(
                    firstId,
                    saved.getFirst().getId()
            );

            hashtagRepository.deleteById(firstId);
        } finally {
            start.countDown();
            executor.shutdownNow();
        }
    }

    private Long resolveAfterSignal(
            String name,
            CountDownLatch ready,
            CountDownLatch start
    ) throws Exception {
        ready.countDown();

        if (!start.await(
                5,
                TimeUnit.SECONDS
        )) {
            throw new IllegalStateException(
                    "동시 실행 시작을 기다리지 못했습니다."
            );
        }

        return hashtagService.resolve(
                List.of(name)
        ).iterator().next().getId();
    }
}