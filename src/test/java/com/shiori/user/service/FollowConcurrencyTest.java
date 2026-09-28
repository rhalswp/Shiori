package com.shiori.user.service;

import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import com.shiori.user.repository.FollowRepository;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class FollowConcurrencyTest {

    @Autowired
    private FollowService followService;

    @Autowired
    private FollowRepository followRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void followsUserOnce() throws Exception {
        User follower = createUser("from");
        User following = createUser("to");

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        try {
            Future<?> first = executor.submit(
                    () -> follow(
                            follower.getId(),
                            following.getId(),
                            ready,
                            start
                    )
            );

            Future<?> second = executor.submit(
                    () -> follow(
                            follower.getId(),
                            following.getId(),
                            ready,
                            start
                    )
            );

            ready.await();
            start.countDown();

            first.get();
            second.get();

            assertTrue(
                    followRepository
                            .existsByFollowerIdAndFollowingId(
                                    follower.getId(),
                                    following.getId()
                            )
            );

            Integer rowCount = jdbcTemplate.queryForObject(
                    """
                    SELECT COUNT(*)
                    FROM follows
                    WHERE follower_id = ?
                      AND following_id = ?
                    """,
                    Integer.class,
                    follower.getId(),
                    following.getId()
            );

            Integer followingCount = jdbcTemplate.queryForObject(
                    """
                    SELECT following_count
                    FROM users
                    WHERE id = ?
                    """,
                    Integer.class,
                    follower.getId()
            );

            Integer followerCount = jdbcTemplate.queryForObject(
                    """
                    SELECT follower_count
                    FROM users
                    WHERE id = ?
                    """,
                    Integer.class,
                    following.getId()
            );

            Integer notificationCount =
                    jdbcTemplate.queryForObject(
                            """
                            SELECT COUNT(*)
                            FROM notifications
                            WHERE recipient_user_id = ?
                              AND actor_user_id = ?
                              AND type = 'FOLLOW'
                              AND target_type = 'USER'
                              AND target_id = ?
                            """,
                            Integer.class,
                            following.getId(),
                            follower.getId(),
                            follower.getId()
                    );

            assertEquals(1, rowCount);
            assertEquals(1, followingCount);
            assertEquals(1, followerCount);
            assertEquals(1, notificationCount);
        } finally {
            executor.shutdownNow();

            jdbcTemplate.update(
                    """
                    DELETE FROM notifications
                    WHERE recipient_user_id = ?
                       OR actor_user_id = ?
                    """,
                    following.getId(),
                    follower.getId()
            );

            jdbcTemplate.update(
                    """
                    DELETE FROM follows
                    WHERE follower_id = ?
                      AND following_id = ?
                    """,
                    follower.getId(),
                    following.getId()
            );

            jdbcTemplate.update(
                    """
                    DELETE FROM users
                    WHERE id IN (?, ?)
                    """,
                    follower.getId(),
                    following.getId()
            );
        }
    }

    private void follow(
            Long followerId,
            Long followingId,
            CountDownLatch ready,
            CountDownLatch start
    ) {
        try {
            ready.countDown();
            start.await();

            followService.follow(
                    followerId,
                    followingId
            );
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(exception);
        }
    }

    private User createUser(String prefix) {
        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        return userRepository.saveAndFlush(
                User.createLocal(
                        prefix + "-" + suffix + "@example.com",
                        "encoded-password",
                        prefix + "-" + suffix,
                        (short) 2000,
                        Gender.NONE,
                        5
                )
        );
    }
}