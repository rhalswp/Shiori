package com.shiori.user.repository;

import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@Transactional
class UserFollowCountRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void updatesFollowCounts() {
        User follower = createUser("count-from");
        User following = createUser("count-to");

        assertEquals(
                1,
                userRepository.incrementFollowingCount(
                        follower.getId()
                )
        );

        assertEquals(
                1,
                userRepository.incrementFollowerCount(
                        following.getId()
                )
        );

        assertEquals(
                1,
                followingCount(follower.getId())
        );

        assertEquals(
                1,
                followerCount(following.getId())
        );

        assertEquals(
                1,
                userRepository.decrementFollowingCount(
                        follower.getId()
                )
        );

        assertEquals(
                1,
                userRepository.decrementFollowerCount(
                        following.getId()
                )
        );

        assertEquals(
                0,
                followingCount(follower.getId())
        );

        assertEquals(
                0,
                followerCount(following.getId())
        );
    }

    @Test
    void doesNotDecreaseBelowZero() {
        User follower = createUser("zero-from");
        User following = createUser("zero-to");

        assertEquals(
                0,
                userRepository.decrementFollowingCount(
                        follower.getId()
                )
        );

        assertEquals(
                0,
                userRepository.decrementFollowerCount(
                        following.getId()
                )
        );

        assertEquals(
                0,
                followingCount(follower.getId())
        );

        assertEquals(
                0,
                followerCount(following.getId())
        );
    }

    private int followerCount(Long userId) {
        return jdbcTemplate.queryForObject(
                """
                SELECT follower_count
                FROM users
                WHERE id = ?
                """,
                Integer.class,
                userId
        );
    }

    private int followingCount(Long userId) {
        return jdbcTemplate.queryForObject(
                """
                SELECT following_count
                FROM users
                WHERE id = ?
                """,
                Integer.class,
                userId
        );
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